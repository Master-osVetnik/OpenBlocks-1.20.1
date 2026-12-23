package openblocks.curio.flimflam;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;

/** Escreve uma história épica no item; aparece na dica conforme loreDisplay. */
public final class LoreFlimFlam {
	private LoreFlimFlam() {}

	/** Lista de textos dentro de "display", separada da Lore comum. */
	public static final String TAG_NAME = "SillyLore";

	static boolean execute(ServerPlayer target) {
		final List<EquipmentSlot> slots = new ArrayList<>(Arrays.asList(EquipmentSlot.values()));
		Collections.shuffle(slots);
		for (EquipmentSlot slot : slots) {
			final ItemStack stack = target.getItemBySlot(slot);
			if (stack.isEmpty()) continue;
			addLore(stack, LoreGenerator.generateLore(target.getGameProfile().getName(), describe(stack.getItem())));
			return true;
		}
		return false;
	}

	public static void addLore(ItemStack stack, String lore) {
		final CompoundTag display = stack.getOrCreateTagElement(ItemStack.TAG_DISPLAY);
		final ListTag list = new ListTag();
		for (String line : split(lore, 30))
			list.add(StringTag.valueOf(line));
		display.put(TAG_NAME, list);
	}

	private static List<String> split(String text, int max) {
		final List<String> result = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.trim().split(" +")) {
			if (line.length() > 0 && line.length() + word.length() > max) {
				result.add(line.toString().trim());
				line = new StringBuilder();
			}
			line.append(word).append(' ');
		}
		if (line.length() > 0) result.add(line.toString().trim());
		return result;
	}

	private static String describe(Item item) {
		if (item instanceof ArmorItem armor) return switch (armor.getType()) {
			case HELMET -> "helmet";
			case CHESTPLATE -> "chestplate";
			case LEGGINGS -> "leggings";
			case BOOTS -> "boots";
		};
		if (item instanceof PickaxeItem) return "pickaxe";
		if (item instanceof ShearsItem) return "shears";
		if (item instanceof AxeItem) return "axe";
		if (item instanceof ShovelItem) return "shovel";
		if (item instanceof BlockItem) return "block";
		if (item instanceof BucketItem) return "bucket";
		return "gizmo";
	}
}
