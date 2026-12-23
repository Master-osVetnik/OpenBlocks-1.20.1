package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class PaintCanBlock extends OBBlock.Four {
	private static final VoxelShape SHAPE = box(4, 0, 4, 12, 11, 12);

	public PaintCanBlock() {
		super(soft(MapColor.NONE).instabreak().noOcclusion().noLootTable());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}
}
