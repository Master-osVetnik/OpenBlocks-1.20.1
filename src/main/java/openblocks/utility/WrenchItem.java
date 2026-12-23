package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;
import openblocks.core.OBBlock;

/** Gira blocos do mod e blocos comuns com propriedade de direção. */
public class WrenchItem extends Item {
	public WrenchItem() {
		super(new Properties().stacksTo(1));
	}

	@Override
	public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
		return true;
	}

	private static boolean requiresSneaking(Block block) {
		return block instanceof LeverBlock || block instanceof ButtonBlock || block instanceof ChestBlock;
	}

	/** Estado girado, ou null se o bloco não puder ser girado. */
	static BlockState rotated(BlockState state, Level level, BlockPos pos, Direction side) {
		final Block block = state.getBlock();
		if (block instanceof OBBlock ob) {
			final BlockState result = ob.canRotateWithTool()? ob.rotateWithTool(state, side) : null;
			return result != null && result.canSurvive(level, pos)? result : null;
		}
		if (block instanceof BedBlock || block instanceof DoorBlock || block instanceof PistonHeadBlock) return null;
		if (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED)) return null;
		if (state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) return null;
		for (Property<?> property : new Property<?>[] { BlockStateProperties.FACING, BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.FACING_HOPPER, BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS, BlockStateProperties.ROTATION_16 }) {
			if (!state.hasProperty(property)) continue;
			BlockState next = state.cycle(property);
			while (next != state && !next.canSurvive(level, pos))
				next = next.cycle(property);
			return next == state? null : next;
		}
		return null;
	}

	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
		final Level level = ctx.getLevel();
		final BlockPos pos = ctx.getClickedPos();
		final Player player = ctx.getPlayer();
		if (player == null || !player.mayUseItemAt(pos, ctx.getClickedFace(), stack) || !level.mayInteract(player, pos)) return InteractionResult.PASS;
		final BlockState state = level.getBlockState(pos);
		if (requiresSneaking(state.getBlock()) && !player.isShiftKeyDown()) return InteractionResult.PASS;
		final BlockState next = rotated(state, level, pos, ctx.getClickedFace());
		if (next == null) return InteractionResult.PASS;
		if (!level.isClientSide) level.setBlockAndUpdate(pos, next);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
