package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;
import openblocks.core.ShapeUtils;

public class XpShowerBlock extends OBBlock.Four {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final VoxelShape[] SHAPES = ShapeUtils.horizontal(Block.box(7, 7, 7, 9, 9, 16));

	public XpShowerBlock() {
		super(rock().noOcclusion());
		placeOnSurface = true;
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPES[state.getValue(FACING).ordinal()];
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		updateRedstone(state, level, pos);
		super.neighborChanged(state, level, pos, block, from, moving);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!old.is(this)) updateRedstone(state, level, pos);
	}

	private static void updateRedstone(BlockState state, Level level, BlockPos pos) {
		final boolean powered = level.hasNeighborSignal(pos);
		if (!level.isClientSide && powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
	}

}
