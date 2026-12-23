package openblocks.curio;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.network.NetworkHooks;
import openblocks.Config;

/** Guarda uma pilha de um item, repõe-na ao coletar e some com o excesso. */
public class DevNullItem extends Item {
	public static final int STACK_LIMIT = 5;
	static final String TAG_INVENTORY = "inventory";

	/** Item no fundo dos /dev/null aninhados e quantos deles há em volta. */
	public record Contents(ItemStack stack, int depth) {}

	public DevNullItem() {
		super(new Properties().stacksTo(1));
	}

	public static ItemStack getContained(ItemStack container) {
		final CompoundTag tag = container.getTagElement(TAG_INVENTORY);
		return tag == null? ItemStack.EMPTY : ItemStack.of(tag);
	}

	public static void setContained(ItemStack container, ItemStack contained) {
		if (contained.isEmpty()) container.removeTagKey(TAG_INVENTORY);
		else container.addTagElement(TAG_INVENTORY, contained.save(new CompoundTag()));
	}

	public static Contents getContents(ItemStack container) {
		ItemStack stack = container;
		for (int depth = 0; depth < STACK_LIMIT; depth++) {
			if (stack.isEmpty() || !(stack.getItem() instanceof DevNullItem)) return new Contents(stack, depth);
			stack = getContained(stack);
		}
		return new Contents(ItemStack.EMPTY, STACK_LIMIT);
	}

	public static boolean canContain(ItemStack stack) {
		return getContents(stack).depth < STACK_LIMIT;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (player instanceof ServerPlayer sp && (!Config.devNullSneakGui || player.isShiftKeyDown())) {
			final int slot = player.getInventory().selected;
			NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new DevNullMenu(id, inv, slot), getName(stack)), buf -> buf.writeVarInt(slot));
		}
		return InteractionResultHolder.success(stack);
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		final Player player = ctx.getPlayer();
		final ItemStack container = ctx.getItemInHand();
		final ItemStack contained = getContained(container);
		if (player == null || !(contained.getItem() instanceof BlockItem)) return InteractionResult.PASS;
		final InteractionHand hand = ctx.getHand();
		player.setItemInHand(hand, contained);
		try {
			final InteractionResult result = contained.useOn(new UseOnContext(ctx.getLevel(), player, hand, contained,
					new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), ctx.getClickedPos(), ctx.isInside())));
			return result == InteractionResult.FAIL? InteractionResult.PASS : result;
		} finally {
			setContained(container, player.getItemInHand(hand));
			player.setItemInHand(hand, container);
		}
	}

	static void onPickup(EntityItemPickupEvent evt) {
		final Player player = evt.getEntity();
		final ItemStack picked = evt.getItem().getItem();
		if (picked.isEmpty() || player.level().isClientSide) return;
		final Inventory inv = player.getInventory();
		boolean found = false;
		for (int i = 0; i < inv.getContainerSize() && !picked.isEmpty(); i++) {
			final ItemStack container = inv.getItem(i);
			if (!(container.getItem() instanceof DevNullItem)) continue;
			final ItemStack contained = getContained(container);
			if (contained.isEmpty() || !ItemStack.isSameItemSameTags(contained, picked)) continue;
			if (!found && isReservedForOther(evt.getItem(), player)) return;
			found = true;
			final int moved = Math.min(picked.getCount(), Math.min(64, contained.getMaxStackSize()) - contained.getCount());
			if (moved <= 0) continue;
			contained.grow(moved);
			picked.shrink(moved);
			setContained(container, contained);
		}
		if (!found) return;
		// o que sobra vai para o /dev/null
		picked.setCount(0);
		evt.setResult(Event.Result.ALLOW);
	}

	/** Item jogado para outra pessoa: o evento dispara antes de o jogo conferir isso. */
	private static boolean isReservedForOther(ItemEntity item, Player player) {
		final CompoundTag tag = new CompoundTag();
		item.addAdditionalSaveData(tag);
		return tag.hasUUID("Owner") && !tag.getUUID("Owner").equals(player.getUUID());
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		final Contents contents = getContents(stack);
		if (!contents.stack.isEmpty()) {
			final List<Component> inner = contents.stack.getTooltipLines(null, flag);
			tooltip.add(Component.literal("\u2554"));
			for (int i = 0; i < inner.size(); i++) {
				final var line = Component.literal("\u2551");
				if (i == 0) line.append(contents.stack.getCount() + " * ");
				tooltip.add(line.append(inner.get(i)));
			}
			tooltip.add(Component.literal("\u255A"));
		} else if (contents.depth >= STACK_LIMIT) {
			tooltip.add(Component.literal("\u2554"));
			tooltip.add(Component.literal("\u2551").append(Component.literal("WHOOPS").withStyle(ChatFormatting.OBFUSCATED)));
			tooltip.add(Component.literal("\u255A"));
		}
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(openblocks.curio.client.DevNullRenderer.ITEM);
	}
}
