package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlock;

public class PathBlock extends OBBlock {
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1.6, 16);

	public PathBlock() {
		super(soft(MapColor.DIRT).noCollission().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return BlockUtils.isNeighborSolid(level, pos, Direction.DOWN);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos from) {
		return side == Direction.DOWN && !canSurvive(state, level, pos)? Blocks.AIR.defaultBlockState() : state;
	}
}
