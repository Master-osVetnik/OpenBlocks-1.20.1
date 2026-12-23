package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class XpDrainBlock extends OBBlock.Four {
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

	public XpDrainBlock() {
		super(soft(MapColor.NONE).noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}
}
