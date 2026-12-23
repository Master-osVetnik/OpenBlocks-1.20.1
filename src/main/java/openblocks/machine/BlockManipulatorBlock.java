package openblocks.machine;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import openblocks.core.OBBlock;

/** Quebrador e colocador de blocos. */
public class BlockManipulatorBlock extends OBBlock.Six {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public BlockManipulatorBlock() {
		super(rock());
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}
}
