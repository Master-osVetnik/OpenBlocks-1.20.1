package openblocks.utility;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Usar no ar (ou agachado) troca a cor de toda a pilha. */
public class FlagItem extends ColoredBlockItem {
	public FlagItem(Block block, DyeColor color) {
		super(block, color, "block.openblocks.flag");
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
		return super.useOn(ctx);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		final DyeColor next = DyeColor.byId((color.getId() + 1) % 16);
		final ItemStack result = new ItemStack(UtilityContent.FLAGS.get(next).get(), stack.getCount());
		result.setTag(stack.getTag());
		return InteractionResultHolder.success(result);
	}
}
