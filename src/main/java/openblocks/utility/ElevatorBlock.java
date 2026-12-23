package openblocks.utility;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import openblocks.api.IElevatorBlock;
import openblocks.core.ColorMeta;
import openblocks.core.OBBlock;

public class ElevatorBlock extends OBBlock implements IElevatorBlock {
	private final DyeColor color;

	public ElevatorBlock(DyeColor color) {
		super(rock().mapColor(color));
		this.color = color;
	}

	/** Clicar com corante troca o bloco pelo da nova cor, preservando a direção. */
	static InteractionResult recolor(Map<DyeColor, ? extends Supplier<? extends Block>> variants, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		final Set<ColorMeta> colors = ColorMeta.fromStack(player.getMainHandItem());
		if (colors.isEmpty()) return InteractionResult.PASS;
		if (!level.isClientSide) {
			final RandomSource random = level.random;
			final DyeColor next = List.copyOf(colors).get(random.nextInt(colors.size())).dye;
			level.setBlockAndUpdate(pos, variants.get(next).get().withPropertiesOf(state));
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return recolor(UtilityContent.ELEVATORS, state, level, pos, player, hand);
	}

	@Override
	public DyeColor getColor(Level level, BlockPos pos, BlockState state) {
		return color;
	}

	@Override
	public PlayerRotation getRotation(Level level, BlockPos pos, BlockState state) {
		return PlayerRotation.NONE;
	}

	public static class Rotating extends OBBlock.Four implements IElevatorBlock {
		private final DyeColor color;

		public Rotating(DyeColor color) {
			super(rock().mapColor(color));
			this.color = color;
		}

		@Override
		public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
			return recolor(UtilityContent.ROTATING_ELEVATORS, state, level, pos, player, hand);
		}

		@Override
		public DyeColor getColor(Level level, BlockPos pos, BlockState state) {
			return color;
		}

		@Override
		public PlayerRotation getRotation(Level level, BlockPos pos, BlockState state) {
			final Direction front = state.getValue(FACING);
			return PlayerRotation.valueOf(front.name());
		}
	}
}
