package openblocks.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

/** Acesso externo ao inventário conforme os lados liberados em {@link SideConfig}. */
public class SidedItems {
	private record Entry(int slot, int channel, boolean insert, boolean extract) {}

	private final OBInventory inventory;
	private final SideConfig config;
	private final List<Entry> entries = new ArrayList<>();
	private final List<LazyOptional<IItemHandler>> handlers = new ArrayList<>();

	public SidedItems(OBInventory inventory, SideConfig config) {
		this.inventory = inventory;
		this.config = config;
		create();
	}

	private void create() {
		handlers.clear();
		for (Direction side : Direction.values())
			handlers.add(LazyOptional.of(() -> new View(side)));
		handlers.add(LazyOptional.of(() -> new View(null)));
	}

	public SidedItems slot(int slot, int channel, boolean insert, boolean extract) {
		entries.add(new Entry(slot, channel, insert, extract));
		return this;
	}

	/** Vazio enquanto nenhum slot estiver liberado naquele lado. */
	public LazyOptional<IItemHandler> get(Direction side) {
		if (side != null && entries.stream().noneMatch(e -> config.allows(e.channel, side))) return LazyOptional.empty();
		return handlers.get(side == null? 6 : side.ordinal());
	}

	/** Chamar em invalidateCaps. */
	public void invalidate() {
		handlers.forEach(LazyOptional::invalidate);
	}

	/** Chamar em reviveCaps. */
	public void revive() {
		create();
	}

	private class View implements IItemHandler {
		private final Direction side;

		View(Direction side) {
			this.side = side;
		}

		@Override
		public int getSlots() {
			return entries.size();
		}

		private boolean allowed(Entry e) {
			return config.allows(e.channel, side);
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			final Entry e = entries.get(slot);
			return allowed(e)? inventory.getStackInSlot(e.slot) : ItemStack.EMPTY;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			final Entry e = entries.get(slot);
			return e.insert && allowed(e)? inventory.insertItem(e.slot, stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			final Entry e = entries.get(slot);
			return e.extract && allowed(e)? inventory.extractItem(e.slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return inventory.getSlotLimit(entries.get(slot).slot);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			final Entry e = entries.get(slot);
			return e.insert && allowed(e) && inventory.isItemValid(e.slot, stack);
		}
	}
}
