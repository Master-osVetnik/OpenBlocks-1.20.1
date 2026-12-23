package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class SprinklerBlock extends OBBlock.Two {
	private static final VoxelShape ALONG_Z = Shapes.box(0.3, 0, 0, 0.7, 0.3, 1);
	private static final VoxelShape ALONG_X = Shapes.box(0, 0, 0.3, 1, 0.3, 0.7);

	public SprinklerBlock() {
		super(soft(MapColor.WATER).noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(AXIS) == Direction.Axis.X? ALONG_Z : ALONG_X;
	}

	/** Bloco fino: nada se apoia nele. */
	@Override
	public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return FloorBlock.canPlace(ctx)? super.getStateForPlacement(ctx) : null;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return FloorBlock.isSupported(level, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		FloorBlock.check(level, pos);
	}
}
