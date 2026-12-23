package openblocks.curio;

import java.util.Objects;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** O slot 0 lê e grava direto no NBT do item aberto, que fica travado no inventário do jogador. */
public class DevNullMenu extends AbstractContainerMenu {
	private final Inventory playerInventory;
	private final int protectedIndex;
	private final int protectedSlot;

	public DevNullMenu(int id, Inventory inv, FriendlyByteBuf buf) {
		this(id, inv, buf.readVarInt());
	}

	public DevNullMenu(int id, Inventory inv, int selected) {
		super(CurioContent.DEV_NULL_MENU.get(), id);
		this.playerInventory = inv;
		this.protectedIndex = selected;
		addSlot(new Slot(new Contents(), 0, 80, 22) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return DevNullItem.canContain(stack);
			}
		});
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(new Slot(inv, column + row * 9 + 9, 8 + column * 18, 55 + row * 18));
		int locked = -1;
		for (int slot = 0; slot < 9; slot++) {
			final boolean isLocked = slot == selected;
			final Slot added = addSlot(new Slot(inv, slot, 8 + slot * 18, 113) {
				@Override
				public boolean mayPickup(Player player) {
					return !isLocked;
				}

				@Override
				public boolean mayPlace(ItemStack stack) {
					return !isLocked;
				}

				@Override
				public boolean isActive() {
					return !isLocked;
				}
			});
			if (isLocked) locked = added.index;
		}
		this.protectedSlot = locked;
	}

	private ItemStack container() {
		return playerInventory.getItem(protectedIndex);
	}

	private final class Contents extends SimpleContainer {
		private CompoundTag last;

		Contents() {
			super(1);
		}

		/** O conteúdo pode mudar por fora (coleta de itens com a tela aberta). */
		private void refresh() {
			final CompoundTag now = container().getItem() instanceof DevNullItem? container().getTagElement(DevNullItem.TAG_INVENTORY) : null;
			if (Objects.equals(now, last)) return;
			last = now == null? null : now.copy();
			super.setItem(0, now == null? ItemStack.EMPTY : ItemStack.of(now));
		}

		private void store() {
			final ItemStack container = container();
			if (!(container.getItem() instanceof DevNullItem)) return;
			DevNullItem.setContained(container, super.getItem(0));
			final CompoundTag now = container.getTagElement(DevNullItem.TAG_INVENTORY);
			last = now == null? null : now.copy();
			if (playerInventory.player instanceof ServerPlayer sp) Triggers.DEV_NULL_STACKED.trigger(sp, DevNullItem.getContents(container).depth());
		}

		@Override
		public ItemStack getItem(int slot) {
			refresh();
			return super.getItem(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			refresh();
			final ItemStack result = super.removeItem(slot, count);
			store();
			return result;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			refresh();
			final ItemStack result = super.removeItemNoUpdate(slot);
			store();
			return result;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			super.setItem(slot, stack);
			store();
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (last != null || !super.getItem(0).isEmpty()) store();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return container().getItem() instanceof DevNullItem;
	}

	@Override
	public void clicked(int slotId, int button, ClickType type, Player player) {
		if (slotId == protectedSlot && slotId >= 0) return;
		if (type == ClickType.SWAP && button == protectedIndex) return;
		super.clicked(slotId, button, type, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotId) {
		final Slot slot = slots.get(slotId);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		final ItemStack stack = slot.getItem();
		final ItemStack before = stack.copy();
		if (slotId == 0) {
			if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
		} else if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return before;
	}
}
