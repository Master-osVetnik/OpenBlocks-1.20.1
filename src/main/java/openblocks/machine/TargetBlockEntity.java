package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.core.OBBlockEntity;

public class TargetBlockEntity extends OBBlockEntity {
	private static final int PULSE_TICKS = 10;

	private int strength;
	private int ticksLeft;

	public TargetBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.TARGET_BE.get(), pos, state);
	}

	public int getRedstoneStrength() {
		return strength;
	}

	void setRedstoneStrength(int strength) {
		this.strength = strength;
		ticksLeft = PULSE_TICKS;
		level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
	}

	@Override
	public void tick() {
		if (level.isClientSide || ticksLeft <= 0 || --ticksLeft > 0) return;
		strength = 0;
		level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
	}
}
