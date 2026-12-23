package openblocks.curio.flimflam;

import java.util.function.BooleanSupplier;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import openblocks.Config;

/** Encantamentos; os desligados na configuração continuam registrados, mas não aparecem nem agem. */
public final class OBEnchantments {
	private OBEnchantments() {}

	private static final EquipmentSlot[] ARMOR = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD };
	private static final EquipmentSlot[] ARMOR_AND_HAND = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.MAINHAND };

	private abstract static class Base extends Enchantment {
		private final BooleanSupplier enabled;

		Base(Rarity rarity, EnchantmentCategory category, EquipmentSlot[] slots, BooleanSupplier enabled) {
			super(rarity, category, slots);
			this.enabled = enabled;
		}

		@Override
		public int getMaxCost(int level) {
			return getMinCost(level) + 10;
		}

		@Override
		public boolean canEnchant(ItemStack stack) {
			return enabled.getAsBoolean() && super.canEnchant(stack);
		}

		@Override
		public boolean canApplyAtEnchantingTable(ItemStack stack) {
			return enabled.getAsBoolean() && super.canApplyAtEnchantingTable(stack);
		}

		@Override
		public boolean isTradeable() {
			return enabled.getAsBoolean();
		}

		@Override
		public boolean isDiscoverable() {
			return enabled.getAsBoolean();
		}

		@Override
		public boolean isAllowedOnBooks() {
			return enabled.getAsBoolean();
		}
	}

	public static class Explosive extends Base {
		public Explosive() {
			super(Rarity.RARE, EnchantmentCategory.ARMOR, ARMOR, () -> Config.explosiveEnchantmentEnabled);
		}

		@Override
		public int getMaxLevel() {
			return 3;
		}

		@Override
		public int getMinCost(int level) {
			// o nível 3 não sai na mesa de encantamento
			return level == 1? 15 : level == 2? 25 : 100;
		}
	}

	public static class LastStand extends Base {
		public LastStand() {
			super(Rarity.UNCOMMON, EnchantmentCategory.ARMOR, ARMOR, () -> Config.lastStandEnchantmentEnabled);
		}

		@Override
		public int getMaxLevel() {
			return 2;
		}

		@Override
		public int getMinCost(int level) {
			return level == 1? 15 : 25;
		}
	}

	public static class FlimFlam extends Base {
		public FlimFlam() {
			super(Rarity.RARE, EnchantmentCategory.VANISHABLE, ARMOR_AND_HAND, () -> Config.flimFlamEnchantmentEnabled);
		}

		@Override
		public int getMaxLevel() {
			return 4;
		}

		@Override
		public int getMinCost(int level) {
			return 31 + level * 10;
		}

		/** Qualquer coisa encantável, na bigorna. */
		@Override
		public boolean canEnchant(ItemStack stack) {
			if (!Config.flimFlamEnchantmentEnabled) return false;
			for (EnchantmentCategory category : EnchantmentCategory.values())
				if (category.canEnchant(stack.getItem())) return true;
			return false;
		}

		@Override
		public boolean canApplyAtEnchantingTable(ItemStack stack) {
			return Config.flimFlamEnchantmentEnabled && (stack.getItem() instanceof ArmorItem || stack.getItem() instanceof SwordItem || stack.is(net.minecraft.world.item.Items.BOOK));
		}
	}
}
