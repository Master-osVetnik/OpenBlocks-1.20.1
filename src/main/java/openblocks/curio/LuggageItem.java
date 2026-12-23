package openblocks.curio;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemExpireEvent;

public class LuggageItem extends Item {
	public LuggageItem() {
		super(new Properties().stacksTo(1));
	}

	public static int getInventorySize(ItemStack stack) {
		return stack.getTag() == null? 0 : stack.getTag().getInt(LuggageEntity.TAG_SIZE);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return getInventorySize(stack) > LuggageEntity.SIZE_NORMAL;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (!level.isClientSide) {
			final Vec3 pos = player.position().add(player.getViewVector(1).scale(2));
			final LuggageEntity luggage = new LuggageEntity(CurioContent.LUGGAGE_ENTITY.get(), level);
			luggage.moveTo(0.5 + pos.x, player.getY(), 0.5 + pos.z, 0, 0);
			luggage.setOwnerUUID(player.getUUID());
			luggage.restoreFromStack(stack);
			// se outro mod recusar a entidade, a bagagem continua na mão
			if (!level.addFreshEntity(luggage)) return InteractionResultHolder.fail(stack);
			stack.shrink(1);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	// ---- bagagem com conteúdo não some do chão

	private static boolean isPrecious(ItemEntity entity) {
		return entity.getItem().getItem() instanceof LuggageItem && entity.getItem().hasTag();
	}

	static void onJoin(EntityJoinLevelEvent evt) {
		if (evt.getEntity() instanceof ItemEntity item && isPrecious(item)) item.setInvulnerable(true);
	}

	static void onExpire(ItemExpireEvent evt) {
		if (!isPrecious(evt.getEntity())) return;
		evt.setExtraLife(evt.getExtraLife() + 0x12F58BF);
		evt.setCanceled(true);
	}
}
