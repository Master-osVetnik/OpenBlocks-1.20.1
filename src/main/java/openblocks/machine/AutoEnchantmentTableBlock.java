package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class AutoEnchantmentTableBlock extends OBBlock {
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

	public AutoEnchantmentTableBlock() {
		super(rock().noOcclusion());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		for (BlockPos shelf : EnchantmentTableBlock.BOOKSHELF_OFFSETS)
			if (random.nextInt(16) == 0 && EnchantmentTableBlock.isValidBookShelf(level, pos, shelf))
				level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5,
						shelf.getX() + random.nextFloat() - 0.5, shelf.getY() - random.nextFloat() - 1, shelf.getZ() + random.nextFloat() - 0.5);
	}
}
