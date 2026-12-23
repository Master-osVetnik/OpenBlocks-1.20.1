package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class BearTrapBlock extends OBBlock.Two {
	private static final VoxelShape SHAPE = Shapes.box(0.1, 0, 0.1, 0.9, 0.4, 0.9);

	public BearTrapBlock() {
		super(rock().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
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

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		final BearTrapBlockEntity be = getBE(level, pos, BearTrapBlockEntity.class);
		if (be != null) be.onNeighbourChanged(pos);
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		final BearTrapBlockEntity be = getBE(level, pos, BearTrapBlockEntity.class);
		if (be != null) be.onEntityCollided(entity);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		final BearTrapBlockEntity be = getBE(level, pos, BearTrapBlockEntity.class);
		return be != null? be.getComparatorLevel() : 0;
	}
}
