package openblocks.machine;

import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;

/** Resultado e custo da bigorna comum, sem renomear (VanillaAnvilLogic do OpenModsLib). */
final class AnvilLogic {
	private static final int MAX_COST = 40;

	/** Itens do segundo slot consumidos; 0 consome tudo. */
	int modifierCost;
	int levelCost;
	ItemStack output = ItemStack.EMPTY;

	AnvilLogic(ItemStack input, ItemStack modifier, Player player) {
		if (input.isEmpty()) return;
		final int baseCost = input.getBaseRepairCost() + (modifier.isEmpty()? 0 : modifier.getBaseRepairCost());
		if (!modifier.isEmpty()) {
			final AnvilUpdateEvent evt = new AnvilUpdateEvent(input, modifier, null, baseCost, player);
			if (MinecraftForge.EVENT_BUS.post(evt)) return;
			if (!evt.getOutput().isEmpty()) {
				output = evt.getOutput();
				levelCost = evt.getCost();
				modifierCost = evt.getMaterialCost();
				return;
			}
		}

		ItemStack result = input.copy();
		final Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(result);
		int cost = 0;
		boolean isBook = false;
		if (!modifier.isEmpty()) {
			isBook = modifier.is(Items.ENCHANTED_BOOK) && !EnchantedBookItem.getEnchantments(modifier).isEmpty();
			if (result.isDamageableItem() && result.getItem().isValidRepairItem(input, modifier)) {
				int repair = Math.min(result.getDamageValue(), result.getMaxDamage() / 4);
				if (repair <= 0) return;
				int used;
				for (used = 0; repair > 0 && used < modifier.getCount(); used++) {
					result.setDamageValue(result.getDamageValue() - repair);
					cost++;
					repair = Math.min(result.getDamageValue(), result.getMaxDamage() / 4);
				}
				modifierCost = used;
			} else {
				if (!isBook && (!result.is(modifier.getItem()) || !result.isDamageableItem())) return;
				if (result.isDamageableItem() && !isBook) {
					final int left = input.getMaxDamage() - input.getDamageValue();
					final int added = modifier.getMaxDamage() - modifier.getDamageValue() + result.getMaxDamage() * 12 / 100;
					final int damage = Math.max(0, result.getMaxDamage() - left - added);
					if (damage < result.getDamageValue()) {
						result.setDamageValue(damage);
						cost += 2;
					}
				}
				boolean anyApplied = false;
				boolean anyRejected = false;
				for (Map.Entry<Enchantment, Integer> e : EnchantmentHelper.getEnchantments(modifier).entrySet()) {
					final Enchantment enchantment = e.getKey();
					if (enchantment == null) continue;
					final int current = enchantments.getOrDefault(enchantment, 0);
					final int added = current == e.getValue()? current + 1 : Math.max(e.getValue(), current);
					boolean applies = input.is(Items.ENCHANTED_BOOK) || enchantment.canEnchant(input);
					for (Enchantment other : enchantments.keySet())
						if (other != enchantment && !enchantment.isCompatibleWith(other)) {
							applies = false;
							cost++;
						}
					if (!applies) {
						anyRejected = true;
						continue;
					}
					anyApplied = true;
					final int level = Math.min(added, enchantment.getMaxLevel());
					enchantments.put(enchantment, level);
					final int rarity = switch (enchantment.getRarity()) {
						case COMMON -> 1;
						case UNCOMMON -> 2;
						case RARE -> 4;
						case VERY_RARE -> 8;
					};
					cost += (isBook? Math.max(1, rarity / 2) : rarity) * level;
					if (input.getCount() > 1) cost = MAX_COST;
				}
				if (anyRejected && !anyApplied) return;
			}
		}

		int renameCost = 0;
		if (input.hasCustomHoverName()) {
			// sem nome digitado, a bigorna original devolvia o item sem o nome personalizado
			renameCost = 1;
			cost++;
			result.resetHoverName();
		}
		if (isBook && !result.isBookEnchantable(modifier)) return;
		if (cost <= 0) return;
		levelCost = baseCost + cost;
		if (renameCost == cost && levelCost >= MAX_COST) levelCost = MAX_COST - 1;
		if (levelCost >= MAX_COST) return;
		int repairCost = result.getBaseRepairCost();
		if (!modifier.isEmpty()) repairCost = Math.max(repairCost, modifier.getBaseRepairCost());
		if (renameCost != cost) repairCost = AnvilMenu.calculateIncreasedRepairCost(repairCost);
		result.setRepairCost(repairCost);
		EnchantmentHelper.setEnchantments(enchantments, result);
		output = result;
	}
}
