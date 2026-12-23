package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class FanBlock extends OBBlock {
	private static final VoxelShape SHAPE = Shapes.box(0.2, 0, 0.2, 0.8, 1, 0.8);

	public FanBlock() {
		super(soft(MapColor.NONE).noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return FloorBlock.canPlace(ctx)? defaultBlockState() : null;
	}

	/** Só na colocação: o ventilador original não caía quando o apoio sumia. */
	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return FloorBlock.isSupported(level, pos);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		final FanBlockEntity be = getBE(level, pos, FanBlockEntity.class);
		if (be != null) be.onNeighbourChanged(pos);
	}
}
