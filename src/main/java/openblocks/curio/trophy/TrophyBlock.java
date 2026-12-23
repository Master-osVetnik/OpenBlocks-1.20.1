package openblocks.curio.trophy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class TrophyBlock extends OBBlock.Four {
	private static final VoxelShape SHAPE = Block.box(3.2, 0, 3.2, 12.8, 3.2, 12.8);

	public TrophyBlock() {
		super(rock().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}
}
