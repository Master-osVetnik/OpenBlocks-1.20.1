package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class VacuumHopperBlock extends OBBlock {
	private static final VoxelShape SHAPE = Block.box(4, 4, 4, 12, 12, 12);
	/** Um pouco menor que o bloco, para que as entidades encostadas contem como dentro dele. */
	private static final VoxelShape COLLISION = Shapes.box(0.01, 0.01, 0.01, 0.99, 0.99, 0.99);

	public VacuumHopperBlock() {
		super(rock().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return COLLISION;
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		final VacuumHopperBlockEntity be = getBE(level, pos, VacuumHopperBlockEntity.class);
		if (be != null) be.collect(entity);
	}
}
