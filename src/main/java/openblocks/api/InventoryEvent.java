package openblocks.api;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Permite que outros mods incluam inventários extras nas cópias de segurança do OpenBlocks. */
public abstract class InventoryEvent extends PlayerEvent {
	protected final Map<String, SubInventory> subInventories;

	protected InventoryEvent(Player player, Map<String, SubInventory> subInventories) {
		super(player);
		this.subInventories = subInventories;
	}

	public Map<String, SubInventory> getSubInventories() {
		return Map.copyOf(subInventories);
	}

	public static class SubInventory {
		private final Map<Integer, ItemStack> slots = new HashMap<>();

		public SubInventory addItemStack(int slot, ItemStack stack) {
			slots.put(slot, stack);
			return this;
		}

		public ItemStack getItemStack(int slot) {
			return slots.getOrDefault(slot, ItemStack.EMPTY);
		}

		public Map<Integer, ItemStack> asMap() {
			return Map.copyOf(slots);
		}
	}

	public static class Store extends InventoryEvent {
		public Store(Player player) {
			super(player, new HashMap<>());
		}

		public SubInventory createSubInventory(String id) {
			if (subInventories.containsKey(id)) throw new IllegalStateException("Já existe um inventário com id " + id);
			final SubInventory result = new SubInventory();
			subInventories.put(id, result);
			return result;
		}
	}

	public static class Load extends InventoryEvent {
		public Load(Player player, Map<String, SubInventory> subInventories) {
			super(player, subInventories);
		}

		public SubInventory getSubInventory(String id) {
			return subInventories.get(id);
		}
	}
}
