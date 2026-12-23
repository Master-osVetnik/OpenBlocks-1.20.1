package openblocks.building;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Assistente que flutua perto do dono e desenha mapas de relevo (EntityAssistant + EntityCartographer). */
public class CartographerEntity extends SmoothMoveEntity {
	private static final int MAP_JOB_DELAY = 5;
	private static final int MOVE_DELAY = 35;
	private static final String TAG_MAP_ITEM = "MapItem";
	private static final String TAG_DIMENSION = "MapDimension";

	private static final EntityDataAccessor<Boolean> MAPPING = SynchedEntityData.defineId(CartographerEntity.class, EntityDataSerializers.BOOLEAN);
	/** Progresso para o cliente: lado do mapa em chunks e um bit por chunk pronto. */
	private static final EntityDataAccessor<CompoundTag> PROGRESS = SynchedEntityData.defineId(CartographerEntity.class, EntityDataSerializers.COMPOUND_TAG);

	private UUID ownerId;
	private ItemStack mapItem = ItemStack.EMPTY;
	private ResourceLocation mappingDimension;

	private BitSet finished = new BitSet();
	private int size;
	/** null: ainda precisa ser retomado a partir do mapa salvo. */
	private List<MapDataBuilder.ChunkJob> jobs;

	private int countdownToAction = MAP_JOB_DELAY;
	private int countdownToMove = MOVE_DELAY;
	private float randomYaw;

	/** Animação do olho; só o renderizador mexe. */
	public float eyeYaw, eyePitch, targetYaw, targetPitch;

	public CartographerEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	public CartographerEntity(Player owner, ItemStack stack) {
		this(BuildingContent.CARTOGRAPHER_ENTITY.get(), owner.level());
		ownerId = owner.getUUID();
		setPos(owner.getX() + 1, owner.getEyeY(), owner.getZ());
		setOldPosAndRot();
		if (stack.getTag() != null) readOwnData(stack.getTag());
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(MAPPING, false);
		entityData.define(PROGRESS, new CompoundTag());
	}

	// ---- estado visível

	public boolean isMapping() {
		return entityData.get(MAPPING);
	}

	public ItemStack getMapItem() {
		return mapItem;
	}

	/** Chunks por lado do mapa em andamento. */
	public int getProgressSize() {
		return entityData.get(PROGRESS).getInt("Size");
	}

	public BitSet getProgress() {
		return BitSet.valueOf(entityData.get(PROGRESS).getLongArray("Bits"));
	}

	private void syncProgress() {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("Size", size);
		tag.putLongArray("Bits", finished.toLongArray());
		entityData.set(PROGRESS, tag);
	}

	public int getNewMapCenterX() {
		return (int)getX() & ~0x0F;
	}

	public int getNewMapCenterZ() {
		return (int)getZ() & ~0x0F;
	}

	// ---- mapeamento

	private void begin(MapDataBuilder builder) {
		size = builder.size();
		jobs = new ArrayList<>(builder.createJobs(finished));
		syncProgress();
	}

	private void stopMapping() {
		entityData.set(MAPPING, false);
		finished = new BitSet();
		size = 0;
		jobs = null;
		syncProgress();
	}

	private void runJob(ServerLevel level) {
		if (jobs == null) {
			final MapDataBuilder builder = MapDataBuilder.resume(level, HeightMapItem.getMapId(mapItem));
			if (builder == null) {
				// o arquivo do mapa sumiu: melhor parar do que desenhar em lugar nenhum
				stopMapping();
				return;
			}
			begin(builder);
		}
		final MapDataBuilder.ChunkJob job = MapDataBuilder.doNextChunk(level, (int)getX(), (int)getZ(), jobs);
		if (job == null) return;
		jobs.remove(job);
		finished.set(job.bit);
		syncProgress();
	}

	// ---- vida

	@Override
	public void tick() {
		firstTick = false;
		if (level() instanceof ServerLevel server) {
			final Player owner = ownerId == null? null : server.getPlayerByUUID(ownerId);
			float yaw = 0;
			if (isMapping()) {
				if (countdownToMove-- <= 0) {
					countdownToMove = MOVE_DELAY;
					randomYaw = 2 * Mth.PI * random.nextFloat();
				}
				yaw = randomYaw;
			} else if (owner != null) yaw = owner.getYRot() * Mth.DEG_TO_RAD;
			if (owner != null) setTarget(new Vec3(owner.getX() + Mth.sin(-yaw), owner.getEyeY(), owner.getZ() + Mth.cos(-yaw)));
		}
		moveToTarget();
		if (level() instanceof ServerLevel server && isMapping() && server.dimension().location().equals(mappingDimension) && countdownToAction-- <= 0) {
			countdownToAction = MAP_JOB_DELAY;
			runJob(server);
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || distanceTo(player) >= 3) return InteractionResult.PASS;
		if (!(player instanceof ServerPlayer) || !(level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
		final ItemStack held = player.getMainHandItem();
		if (held.isEmpty() && !mapItem.isEmpty()) {
			player.setItemInHand(hand, mapItem);
			mapItem = ItemStack.EMPTY;
			stopMapping();
		} else if (mapItem.isEmpty() && (held.getItem() instanceof HeightMapItem || held.getItem() instanceof EmptyMapItem)) {
			final ItemStack map = MapDataBuilder.upgradeToMap(server, held.copyWithCount(1));
			final MapDataBuilder builder = MapDataBuilder.start(server, HeightMapItem.getMapId(map), getNewMapCenterX(), getNewMapCenterZ());
			// mapa sem dados (id apagado): não aceita, o item fica com o jogador
			if (builder == null) return InteractionResult.CONSUME;
			held.shrink(1);
			mapItem = map;
			mappingDimension = server.dimension().location();
			finished = new BitSet();
			entityData.set(MAPPING, true);
			begin(builder);
		}
		return InteractionResult.SUCCESS;
	}

	/** Qualquer pancada o devolve como item, com o mapa e o progresso dentro. */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.is(DamageTypeTags.IS_FIRE)) return false;
		if (!isRemoved() && !level().isClientSide) {
			spawnAtLocation(toItemStack(), 0.5F);
			discard();
		}
		return true;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(BuildingContent.CARTOGRAPHER.get());
	}

	// ---- dados

	public ItemStack toItemStack() {
		final ItemStack result = new ItemStack(BuildingContent.CARTOGRAPHER.get());
		if (!mapItem.isEmpty()) writeOwnData(result.getOrCreateTag());
		return result;
	}

	private void writeOwnData(CompoundTag tag) {
		tag.putBoolean("Mapping", isMapping());
		if (mapItem.isEmpty()) return;
		tag.put(TAG_MAP_ITEM, mapItem.save(new CompoundTag()));
		tag.putLongArray("Finished", finished.toLongArray());
		if (mappingDimension != null) tag.putString(TAG_DIMENSION, mappingDimension.toString());
	}

	private void readOwnData(CompoundTag tag) {
		if (!tag.contains(TAG_MAP_ITEM, Tag.TAG_COMPOUND)) return;
		mapItem = ItemStack.of(tag.getCompound(TAG_MAP_ITEM));
		mappingDimension = ResourceLocation.tryParse(tag.getString(TAG_DIMENSION));
		finished = BitSet.valueOf(tag.getLongArray("Finished"));
		jobs = null;
		entityData.set(MAPPING, tag.getBoolean("Mapping") && HeightMapItem.getMapId(mapItem) >= 0);
		if (level() instanceof ServerLevel server) {
			final MapDataBuilder builder = MapDataBuilder.resume(server, HeightMapItem.getMapId(mapItem));
			size = builder == null? 0 : builder.size();
		}
		syncProgress();
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		if (tag.hasUUID("OwnerId")) ownerId = tag.getUUID("OwnerId");
		readOwnData(tag);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		if (ownerId != null) tag.putUUID("OwnerId", ownerId);
		writeOwnData(tag);
	}
}
