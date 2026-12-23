package openblocks.paint;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import openblocks.core.OBMenu;

public class DrawingTableMenu extends OBMenu<DrawingTableBlockEntity> {
	public static final int ACTION_UP = 0;
	public static final int ACTION_DOWN = 1;
	public static final int ACTION_MODE = 2;
	private static final int ACTION_PRINT = 3;
	public static final int MAX_TEXT = 256;

	public DrawingTableMenu(int id, Inventory playerInventory, DrawingTableBlockEntity owner) {
		super(PaintContent.DRAWING_TABLE_MENU.get(), id, playerInventory, owner, slotsFor(owner));
		addSlot(createSlot(DrawingTableBlockEntity.SLOT_INPUT, 63, 34));
		addSlot(createSlot(DrawingTableBlockEntity.SLOT_OUTPUT, 97, 34));
		addPlayerInventorySlots(122);
	}

	/** O cliente só mostra o que o servidor manda; os slots espelhados de lá brigariam com a ordem dos pacotes. */
	private static IItemHandler slotsFor(DrawingTableBlockEntity owner) {
		if (!owner.getLevel().isClientSide) return owner.slots;
		return new ItemStackHandler(2) {
			@Override
			public boolean isItemValid(int slot, ItemStack stack) {
				return slot == DrawingTableBlockEntity.SLOT_INPUT && owner.input.isItemValid(0, stack);
			}
		};
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotId) {
		if (slotId != DrawingTableBlockEntity.SLOT_OUTPUT) return super.quickMoveStack(player, slotId);
		// a saída é calculada na hora: o que sair dela tem de ser descontado da entrada
		final Slot slot = slots.get(slotId);
		final ItemStack before = slot.getItem().copy();
		if (before.isEmpty()) return ItemStack.EMPTY;
		final ItemStack rest = before.copy();
		moveItemStackTo(rest, inventorySize, slots.size(), true);
		final int moved = before.getCount() - rest.getCount();
		if (moved > 0) slot.remove(moved);
		// tudo que cabia já foi; repetir só moveria itens que chegassem no meio do clique
		return ItemStack.EMPTY;
	}

	public void send(int action) {
		sendAction(action, new CompoundTag());
	}

	public void print(String text) {
		final CompoundTag tag = new CompoundTag();
		tag.putString("text", text);
		sendAction(ACTION_PRINT, tag);
	}

	@Override
	protected void handleAction(ServerPlayer player, int action, CompoundTag data) {
		switch (action) {
			case ACTION_UP -> owner.select(1);
			case ACTION_DOWN -> owner.select(-1);
			case ACTION_MODE -> owner.cycleMode();
			case ACTION_PRINT -> {
				final String text = data.getString("text");
				if (owner.isGlyphMode()) owner.printGlyphs(text.substring(0, Math.min(MAX_TEXT, text.length())));
			}
			default -> {}
		}
	}
}
