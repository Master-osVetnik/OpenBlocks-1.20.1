package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Age no bloco da frente enquanto houver sinal de redstone e trabalho a fazer. */
public abstract class BlockManipulatorBlockEntity extends InventoryBlockEntity {
	private static final int EVENT_ACTIVATE = 3;

	private int actionCount;

	protected BlockManipulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
		super(type, pos, state, slots);
	}

	protected abstract int getActionLimit();

	protected abstract boolean canWork(BlockState targetState, BlockPos target, Direction direction);

	protected abstract void doWork(ServerLevel level, BlockState targetState, BlockPos target, Direction direction);

	protected final boolean isPowered() {
		return getBlockState().getValue(BlockManipulatorBlock.POWERED);
	}

	@Override
	public void tick() {
		if (level.isClientSide) return;
		final boolean checkForWork = actionCount > 0;
		actionCount = 0;
		if (checkForWork && isPowered()) triggerBlockAction();
	}

	@Override
	public void onNeighbourChanged(BlockPos from) {
		if (level.isClientSide || actionCount > getActionLimit()) return;
		final boolean powered = level.hasNeighborSignal(worldPosition);
		if (powered != isPowered()) {
			level.setBlock(worldPosition, getBlockState().setValue(BlockManipulatorBlock.POWERED, powered), Block.UPDATE_CLIENTS);
			level.playSound(null, worldPosition, powered? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5f, level.random.nextFloat() * 0.15f + 0.6f);
		}
		if (powered) triggerBlockAction();
	}

	protected final void triggerBlockAction() {
		final Direction direction = getFront();
		final BlockPos target = worldPosition.relative(direction);
		if (!level.isLoaded(target) || !canWork(level.getBlockState(target), target, direction)) return;
		// o trabalho acontece no evento de bloco, fora da atualização de vizinhos
		level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_ACTIVATE, 0);
		actionCount++;
	}

	@Override
	public boolean triggerEvent(int id, int param) {
		if (id != EVENT_ACTIVATE) return false;
		if (level instanceof ServerLevel server) {
			final Direction direction = getFront();
			final BlockPos target = worldPosition.relative(direction);
			if (level.isLoaded(target)) {
				final BlockState state = level.getBlockState(target);
				if (canWork(state, target, direction)) doWork(server, state, target, direction);
			}
		}
		return true;
	}
}
