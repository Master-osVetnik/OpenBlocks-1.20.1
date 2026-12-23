package openblocks.curio;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** Cada pérola do ender devolve 10 usos ao olho dourado. */
public class GoldenEyeRechargeRecipe extends ShapelessRecipe {
	private static final int PEARL_RECHARGE = 10;

	private static ItemStack eye(int damage) {
		final ItemStack stack = new ItemStack(CurioContent.GOLDEN_EYE.get());
		stack.setDamageValue(damage);
		return stack;
	}

	public GoldenEyeRechargeRecipe(ResourceLocation id, CraftingBookCategory category) {
		super(id, "openblocks:golden_eye", category, eye(GoldenEyeItem.MAX_DAMAGE - PEARL_RECHARGE),
				NonNullList.of(Ingredient.EMPTY, Ingredient.of(eye(GoldenEyeItem.MAX_DAMAGE)), Ingredient.of(Items.ENDER_PEARL)));
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	/** O olho recarregado, ou vazio se a combinação não valer. */
	private static ItemStack recharge(CraftingContainer inv) {
		ItemStack golden = ItemStack.EMPTY;
		int pearls = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			final ItemStack stack = inv.getItem(i);
			if (stack.isEmpty()) continue;
			if (stack.getItem() instanceof GoldenEyeItem) {
				if (!golden.isEmpty()) return ItemStack.EMPTY;
				golden = stack;
			} else if (stack.is(Items.ENDER_PEARL)) pearls++;
			else return ItemStack.EMPTY;
		}
		final int damage = golden.isEmpty()? -1 : golden.getDamageValue() - pearls * PEARL_RECHARGE;
		if (pearls == 0 || damage < 0) return ItemStack.EMPTY;
		final ItemStack result = golden.copyWithCount(1);
		result.setDamageValue(damage);
		return result;
	}

	@Override
	public boolean matches(CraftingContainer inv, Level level) {
		return !recharge(inv).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
		return recharge(inv);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return CurioContent.EYE_RECHARGE_RECIPE.get();
	}
}
