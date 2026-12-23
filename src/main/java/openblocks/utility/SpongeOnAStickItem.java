package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import openblocks.Config;

public class SpongeOnAStickItem extends Item {
	public SpongeOnAStickItem() {
		super(new Properties().durability(256));
	}

	/** O config só é lido depois do registro dos itens. */
	@Override
	public int getMaxDamage(ItemStack stack) {
		return Config.spongeMaxDamage;
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		if (ctx.getPlayer() == null) return InteractionResult.PASS;
		return soakUp(ctx.getLevel(), ctx.getClickedPos(), ctx.getPlayer(), ctx.getItemInHand(), ctx.getHand())? InteractionResult.sidedSuccess(ctx.getLevel().isClientSide) : InteractionResult.FAIL;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		final BlockPos pos = BlockPos.containing(player.getX(), player.getY() + 0.5, player.getZ());
		return soakUp(level, pos, player, stack, hand)? InteractionResultHolder.sidedSuccess(stack, level.isClientSide) : InteractionResultHolder.fail(stack);
	}

	private static boolean soakUp(Level level, BlockPos center, Player player, ItemStack stack, InteractionHand hand) {
		boolean absorbed = false;
		boolean hitLava = false;
		int damage = stack.getDamageValue();
		final int flags = SpongeBlock.cleanupFlags(Config.spongeStickBlockUpdate);
		final int range = Config.spongeStickRange;
		for (int x = -range; x <= range; x++)
			for (int y = -range; y <= range; y++)
				for (int z = -range; z <= range; z++) {
					final BlockPos pos = center.offset(x, y, z);
					if (!level.mayInteract(player, pos)) continue;
					final SpongeBlock.Soaked soaked = SpongeBlock.soak(level, pos, flags);
					if (soaked == SpongeBlock.Soaked.NOTHING) continue;
					absorbed = true;
					hitLava |= soaked == SpongeBlock.Soaked.LAVA;
					if (++damage >= Config.spongeMaxDamage) break;
				}
		if (level.isClientSide) return absorbed;
		if (hitLava) {
			stack.setCount(0);
			player.setSecondsOnFire(6);
		}
		if (absorbed && !stack.isEmpty()) stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
		return absorbed;
	}
}
