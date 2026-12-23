package openblocks.building;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.network.NetworkHooks;
import openblocks.OpenBlocks;
import openblocks.api.IMagnetAware;
import openblocks.core.BlockUtils;

/**
 * Bloco carregado pelo imã, com os dados do BlockEntity (EntityBlock do OpenModsLib + EntityMountedBlock). Solto, volta a
 * ser bloco. No original o conteúdo de um baú se perdia quando não havia onde colocá-lo; aqui um bloco com dados nunca
 * vira item: a entidade procura um lugar livre por perto e, se não houver, espera.
 */
public class MountedBlockEntity extends Entity implements IMagnetAware {
	private static final EntityDataAccessor<BlockState> STATE = SynchedEntityData.defineId(MountedBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final Direction[] PLACE_DIRECTIONS = { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP };
	private static final int SEARCH_RADIUS = 8;
	private static final int RETRY_DELAY = 20;

	private CompoundTag blockEntityData;
	private UUID carrier;
	private int retryDelay;

	public MountedBlockEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	/** Tira o bloco do mundo e devolve a entidade que o carrega, já no mundo; null se não for permitido. */
	static MountedBlockEntity pickUp(Player player, BlockPos pos, Vec3 at) {
		if (!(player.level() instanceof ServerLevel level) || !level.mayInteract(player, pos)) return null;
		final BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) return null;
		final BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
		event.setExpToDrop(0);
		if (MinecraftForge.EVENT_BUS.post(event)) return null;
		// o evento pode ter mexido no bloco
		if (level.getBlockState(pos) != state) return null;

		final MountedBlockEntity entity = new MountedBlockEntity(BuildingContent.MOUNTED_BLOCK.get(), level);
		final BlockEntity be = level.getBlockEntity(pos);
		if (be != null) entity.blockEntityData = be.saveWithFullMetadata();
		entity.entityData.set(STATE, state);
		entity.carrier = player.getUUID();
		entity.setPos(at);
		entity.setOldPosAndRot();

		// sem BlockEntity o bloco não derruba o conteúdo ao sair
		if (be != null) level.removeBlockEntity(pos);
		if (!level.removeBlock(pos, false) || !level.addFreshEntity(entity)) {
			entity.placeAt(level, pos, state);
			return null;
		}
		return entity;
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(STATE, Blocks.AIR.defaultBlockState());
	}

	public BlockState getBlockState() {
		return entityData.get(STATE);
	}

	/** Dados do BlockEntity carregado, ou null. */
	public CompoundTag getBlockEntityData() {
		return blockEntityData;
	}

	@Override
	public boolean canRelease() {
		return level().isEmptyBlock(dropPos());
	}

	private BlockPos dropPos() {
		return BlockPos.containing(getBoundingBox().getCenter());
	}

	@Override
	public void tick() {
		firstTick = false;
		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().scale(0.98));
		if (!(level() instanceof ServerLevel server) || isPassenger()) return;
		if (getBlockState().isAir() && blockEntityData == null) {
			discard();
			return;
		}
		if (retryDelay-- > 0) return;
		if (settle(server)) discard();
		else retryDelay = RETRY_DELAY;
	}

	/** Recoloca o bloco (ou, sem dados, solta-o como item). Falso: precisa continuar existindo. */
	private boolean settle(ServerLevel level) {
		final BlockPos center = dropPos();
		if (tryPlace(level, center)) return true;
		for (Direction dir : PLACE_DIRECTIONS)
			if (tryPlace(level, center.relative(dir))) return true;
		if (blockEntityData == null) {
			dropAsItem(level);
			return true;
		}
		final int y = Math.max(level.getMinBuildHeight(), Math.min(level.getMaxBuildHeight() - 1, center.getY()));
		for (BlockPos pos : BlockPos.withinManhattan(center.atY(y), SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))
			if (tryPlace(level, pos.immutable())) return true;
		return false;
	}

	private void dropAsItem(ServerLevel level) {
		final List<ItemStack> drops = Block.getDrops(getBlockState(), level, dropPos(), null);
		if (drops.isEmpty()) {
			// vidro e afins não soltam nada quando quebram, mas aqui ninguém quebrou o bloco
			final ItemStack stack = new ItemStack(getBlockState().getBlock());
			if (!stack.isEmpty()) spawnAtLocation(stack, 0.1F);
		} else for (ItemStack stack : drops)
			spawnAtLocation(stack, 0.1F);
	}

	private boolean tryPlace(ServerLevel level, BlockPos pos) {
		if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !level.isEmptyBlock(pos)) return false;
		// metade de baú duplo, cerca etc: adapta-se aos vizinhos, a não ser que isso destrua o bloco
		final BlockState adapted = Block.updateFromNeighbourShapes(getBlockState(), level, pos);
		BlockState state = adapted.isAir()? getBlockState() : adapted;
		// o destino é sempre ar: não leva água junto
		if (state.hasProperty(BlockStateProperties.WATERLOGGED)) state = state.setValue(BlockStateProperties.WATERLOGGED, false);
		final Player owner = carrier == null? null : level.getPlayerByUUID(carrier);
		final Player player = owner != null? owner : BlockUtils.fakePlayer(level);
		if (!level.mayInteract(player, pos)) return false;
		final BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
		if (!placeAt(level, pos, state)) return false;
		if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
			level.removeBlockEntity(pos);
			level.restoringBlockSnapshots = true;
			snapshot.restore(true, false);
			level.restoringBlockSnapshots = false;
			return false;
		}
		return true;
	}

	/** Coloca o bloco e devolve os dados ao BlockEntity. */
	private boolean placeAt(ServerLevel level, BlockPos pos, BlockState state) {
		if (!level.setBlock(pos, state, Block.UPDATE_ALL) && level.getBlockState(pos) != state) return false;
		if (blockEntityData == null) return true;
		final BlockEntity be = level.getBlockEntity(pos);
		if (be == null) {
			level.removeBlock(pos, false);
			return false;
		}
		try {
			be.load(blockEntityData);
		} catch (RuntimeException e) {
			OpenBlocks.LOG.error("Não foi possível recolocar os dados de {} em {}", state, pos, e);
			level.removeBlockEntity(pos);
			level.removeBlock(pos, false);
			return false;
		}
		be.setChanged();
		level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
		return true;
	}

	// ---- interação

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return !isRemoved();
	}

	@Override
	public boolean displayFireAnimation() {
		return false;
	}

	/** Bater solta o bloco como item; com dados dentro, só o solta do imã para que se recoloque. */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.is(DamageTypeTags.IS_FIRE) || !(level() instanceof ServerLevel server) || isRemoved()) return false;
		if (blockEntityData != null) {
			stopRiding();
			return false;
		}
		dropAsItem(server);
		discard();
		return true;
	}

	/** Um "/kill @e" para limpar o mundo não apaga um baú cheio. */
	@Override
	public void kill() {
		if (blockEntityData == null) super.kill();
		else stopRiding();
	}

	/** O vazio não pode levar o conteúdo embora. */
	@Override
	protected void onBelowWorld() {}

	// ---- dados

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		entityData.set(STATE, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("BlockState")));
		blockEntityData = tag.contains("TileEntity", Tag.TAG_COMPOUND)? tag.getCompound("TileEntity") : null;
		carrier = tag.hasUUID("Carrier")? tag.getUUID("Carrier") : null;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put("BlockState", NbtUtils.writeBlockState(getBlockState()));
		if (blockEntityData != null) tag.put("TileEntity", blockEntityData.copy());
		if (carrier != null) tag.putUUID("Carrier", carrier);
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}
}
