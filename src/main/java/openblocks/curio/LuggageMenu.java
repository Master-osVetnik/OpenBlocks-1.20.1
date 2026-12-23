package openblocks.curio;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class LuggageMenu extends AbstractContainerMenu {
	private final LuggageEntity owner;
	public final int size;

	public LuggageMenu(int id, Inventory inv, FriendlyByteBuf buf) {
		this(id, inv, null, new ItemStackHandler(Math.min(buf.readVarInt(), LuggageEntity.SIZE_SPECIAL)));
	}

	public LuggageMenu(int id, Inventory inv, LuggageEntity owner, IItemHandler handler) {
		super(CurioContent.LUGGAGE_MENU.get(), id);
		this.owner = owner;
		this.size = handler.getSlots();
		for (int i = 0; i < size; i++)
			addSlot(new SlotItemHandler(handler, i, 8 + i % 9 * 18, 18 + i / 9 * 18));
		final int y = size > LuggageEntity.SIZE_NORMAL? 139 : 85;
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(new Slot(inv, column + row * 9 + 9, 8 + column * 18, y + row * 18));
		for (int slot = 0; slot < 9; slot++)
			addSlot(new Slot(inv, slot, 8 + slot * 18, y + 58));
	}

	@Override
	public boolean stillValid(Player player) {
		return owner == null || owner.isUsableBy(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotId) {
		final Slot slot = slots.get(slotId);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		final ItemStack stack = slot.getItem();
		final ItemStack before = stack.copy();
		if (!(slotId < size? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false))) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return before;
	}
}
