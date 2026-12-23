package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import openblocks.Config;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlock;

/** Esponja que mantém seca a área em volta; em contato com lava, queima. */
public class SpongeBlock extends OBBlock {
	private static final int TICK_RATE = 20 * 5;
	private static final int EVENT_BURN = 123;

	public SpongeBlock() {
		super(soft(MapColor.COLOR_YELLOW).sound(SoundType.WOOL));
	}

	/** Sem atualização de vizinhos, o líquido da borda fica "congelado" (comportamento padrão do original). */
	static int cleanupFlags(boolean blockUpdate) {
		return blockUpdate? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	}

	enum Soaked {
		NOTHING,
		LIQUID,
		LAVA
	}

	/** Remove o líquido da posição, inclusive o de blocos encharcados (que não existiam na 1.12). */
	static Soaked soak(Level level, BlockPos pos, int flags) {
		final BlockState state = level.getBlockState(pos);
		final FluidState fluid = state.getFluidState();
		if (fluid.isEmpty()) return Soaked.NOTHING;
		final Soaked result = fluid.is(FluidTags.LAVA)? Soaked.LAVA : Soaked.LIQUID;
		if (BlockUtils.isLiquid(state)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
		else if (state.getBlock() instanceof BucketPickup pickup) pickup.pickupBlock(level, pos, state);
		else return Soaked.NOTHING;
		return result;
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		clearLiquid(level, pos);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		clearLiquid(level, pos);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		level.scheduleTick(pos, this, TICK_RATE + level.random.nextInt(5));
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		clearLiquid(level, pos);
		if (level.getBlockState(pos).is(this)) level.scheduleTick(pos, this, TICK_RATE + random.nextInt(5));
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		super.onRemove(state, level, pos, newState, moving);
		if (level.isClientSide || Config.spongeBlockUpdate || newState.is(this)) return;
		// solta os líquidos da borda da área
		final int range = Config.spongeRange + 1;
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
			if (!level.isLoaded(p)) continue;
			final FluidState fluid = level.getFluidState(p);
			if (!fluid.isEmpty()) level.scheduleTick(p.immutable(), fluid.getType(), fluid.getType().getTickDelay(level));
		}
	}

	private void clearLiquid(Level level, BlockPos pos) {
		if (level.isClientSide) return;
		boolean hitLava = false;
		final int range = Config.spongeRange;
		final int flags = cleanupFlags(Config.spongeBlockUpdate);
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range)))
			if (level.isLoaded(p)) hitLava |= soak(level, p.immutable(), flags) == Soaked.LAVA;
		if (hitLava) level.blockEvent(pos, this, EVENT_BURN, 0);
	}

	@Override
	public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
		if (id != EVENT_BURN) return super.triggerEvent(state, level, pos, id, param);
		if (level.isClientSide) {
			for (int i = 0; i < 20; i++)
				level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + level.random.nextDouble() * 0.1, pos.getY() + 1.0 + level.random.nextDouble(), pos.getZ() + level.random.nextDouble(), 0, 0, 0);
		} else level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
		return true;
	}
}
