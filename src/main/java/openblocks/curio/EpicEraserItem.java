package openblocks.curio;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import openblocks.curio.flimflam.LoreFlimFlam;

/** Na bancada, apaga a descrição (Lore) de outro item. */
public class EpicEraserItem extends Item {
	private static final int MAX_DAMAGE = 15;

	public EpicEraserItem() {
		super(new Properties().durability(MAX_DAMAGE));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public boolean hasCraftingRemainingItem(ItemStack stack) {
		return stack.getDamageValue() < MAX_DAMAGE - 1;
	}

	@Override
	public ItemStack getCraftingRemainingItem(ItemStack stack) {
		if (!hasCraftingRemainingItem(stack)) return ItemStack.EMPTY;
		final ItemStack result = stack.copy();
		result.setDamageValue(result.getDamageValue() + 1);
		return result;
	}

	public static class Recipe extends CustomRecipe {
		public Recipe(ResourceLocation id, CraftingBookCategory category) {
			super(id, category);
		}

		private static boolean hasLore(ItemStack stack) {
			final CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
			return display != null && (display.contains(LoreFlimFlam.TAG_NAME, Tag.TAG_LIST) || display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST));
		}

		/** O item com descrição, ou vazio se a grade não for uma borracha mais um item desses. */
		private static ItemStack findTarget(CraftingContainer inv) {
			ItemStack target = ItemStack.EMPTY;
			boolean eraser = false;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				final ItemStack stack = inv.getItem(i);
				if (stack.isEmpty()) continue;
				if (stack.getItem() instanceof EpicEraserItem) {
					if (eraser) return ItemStack.EMPTY;
					eraser = true;
				} else {
					if (!target.isEmpty() || !hasLore(stack)) return ItemStack.EMPTY;
					target = stack;
				}
			}
			return eraser? target : ItemStack.EMPTY;
		}

		@Override
		public boolean matches(CraftingContainer inv, Level level) {
			return !findTarget(inv).isEmpty();
		}

		@Override
		public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
			final ItemStack target = findTarget(inv);
			if (target.isEmpty()) return ItemStack.EMPTY;
			final ItemStack result = target.copyWithCount(1);
			final CompoundTag display = result.getTagElement(ItemStack.TAG_DISPLAY);
			display.remove(ItemStack.TAG_LORE);
			display.remove(LoreFlimFlam.TAG_NAME);
			if (display.isEmpty()) result.removeTagKey(ItemStack.TAG_DISPLAY);
			return result;
		}

		@Override
		public boolean canCraftInDimensions(int width, int height) {
			return width * height > 1;
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return CurioContent.ERASER_RECIPE.get();
		}
	}
}
