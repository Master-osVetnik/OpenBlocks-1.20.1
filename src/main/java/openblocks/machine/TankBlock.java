package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import openblocks.core.OBBlock;

public class TankBlock extends OBBlock {
	/** Luz do líquido guardado (tanks.emitLight), mantida pelo BlockEntity. */
	public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

	public TankBlock() {
		super(rock().noOcclusion().lightLevel(s -> s.getValue(LIGHT)));
		registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIGHT);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		final TankBlockEntity tank = getBE(level, pos, TankBlockEntity.class);
		if (tank == null || tank.getTank().isEmpty()) return 0;
		return Math.min(15, Math.max(1, (int)(tank.getFluidRatio() * 15)));
	}
}
