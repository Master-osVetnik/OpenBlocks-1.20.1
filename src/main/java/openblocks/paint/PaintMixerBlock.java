package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class PaintMixerBlock extends OBBlock.Four {
	private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

	public PaintMixerBlock() {
		super(rock().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}
}
