package openblocks.machine;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import openblocks.OBSounds;
import openblocks.core.OBBlockEntity;

/** Armadilha que prende criaturas até ser aberta à mão ou por redstone. */
public class BearTrapBlockEntity extends OBBlockEntity {
	public static final int OPENING_ANIMATION_TIME = 15;

	private boolean shut = true;
	private boolean locked;
	private UUID trappedEntity;
	private int tickSinceOpened;

	public BearTrapBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.BEAR_TRAP_BE.get(), pos, state);
	}

	public boolean isShut() {
		return shut;
	}

	/** 1 = fechada, 0 = totalmente aberta. */
	public float getClosedAmount(float partial) {
		return shut? 1 : Math.max(0, 1 - (tickSinceOpened + partial) / OPENING_ANIMATION_TIME);
	}

	private Entity getEntity() {
		return trappedEntity != null && level instanceof ServerLevel server? server.getEntity(trappedEntity) : null;
	}

	@Override
	public void tick() {
		tickSinceOpened++;
		if (level instanceof ServerLevel server && shut) immobilizeEntity(server);
	}

	private void immobilizeEntity(ServerLevel server) {
		final Entity entity = getEntity();
		if (entity == null || !entity.isAlive()) {
			// ao recarregar o mundo, as entidades chegam depois dos blocos
			if (trappedEntity == null || entity != null || server.areEntitiesLoaded(ChunkPos.asLong(worldPosition))) open();
			return;
		}
		final double x = worldPosition.getX() + 0.5;
		final double y = worldPosition.getY();
		final double z = worldPosition.getZ() + 0.5;
		entity.setPos(x, y, z);
		entity.xo = entity.xOld = x;
		entity.yo = entity.yOld = y;
		entity.zo = entity.zOld = z;
		entity.setDeltaMovement(Vec3.ZERO);
	}

	void onEntityCollided(Entity entity) {
		if (!level.isClientSide && !shut && !locked && entity instanceof PathfinderMob && entity.isAlive() && tickSinceOpened > OPENING_ANIMATION_TIME) close(entity);
	}

	public int getComparatorLevel() {
		final Entity entity = getEntity();
		return entity != null? Mth.ceil(entity.getBoundingBox().getSize() / 16) : 0;
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (!level.isClientSide) open();
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private void close(Entity entity) {
		shut = true;
		trappedEntity = entity.getUUID();
		level.playSound(null, worldPosition, OBSounds.BLOCK_BEARTRAP_CLOSE.get(), SoundSource.BLOCKS, 0.5f, 1);
		stateChanged();
	}

	private void open() {
		if (!shut) return;
		shut = false;
		trappedEntity = null;
		tickSinceOpened = 0;
		level.playSound(null, worldPosition, OBSounds.BLOCK_BEARTRAP_OPEN.get(), SoundSource.BLOCKS, 0.5f, 1);
		stateChanged();
	}

	private void stateChanged() {
		sync();
		level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
	}

	@Override
	public void onNeighbourChanged(BlockPos from) {
		if (level.isClientSide) return;
		final boolean powered = level.hasNeighborSignal(worldPosition);
		if (powered != locked) {
			locked = powered;
			setChanged();
		}
		if (locked) open();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putBoolean("Shut", shut);
		tag.putBoolean("Locked", locked);
		if (trappedEntity != null) tag.putUUID("Trapped", trappedEntity);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		shut = !tag.contains("Shut") || tag.getBoolean("Shut");
		locked = tag.getBoolean("Locked");
		trappedEntity = tag.hasUUID("Trapped")? tag.getUUID("Trapped") : null;
		// carregada já aberta: sem repetir a animação
		tickSinceOpened = OPENING_ANIMATION_TIME;
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putBoolean("Shut", shut);
		tag.putInt("Opened", tickSinceOpened);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		shut = tag.getBoolean("Shut");
		tickSinceOpened = tag.getInt("Opened");
	}
}
