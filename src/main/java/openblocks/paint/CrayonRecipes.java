package openblocks.paint;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Receitas que dependem dos dados dos lápis e gizes. */
public final class CrayonRecipes {
	private CrayonRecipes() {}

	private static abstract class Base extends CustomRecipe {
		Base(ResourceLocation id, CraftingBookCategory category) {
			super(id, category);
		}

		@Override
		public boolean matches(CraftingContainer inv, Level level) {
			return !assemble(inv, level.registryAccess()).isEmpty();
		}

		@Override
		public boolean canCraftInDimensions(int width, int height) {
			return width * height > 1;
		}
	}

	/** Junta os usos de lápis, ou de gizes da mesma cor. */
	public static class Merge extends Base {
		public Merge(ResourceLocation id, CraftingBookCategory category) {
			super(id, category);
		}

		@Override
		public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
			ItemStack first = ItemStack.EMPTY;
			int count = 0;
			float uses = 0;
			for (ItemStack stack : inv.getItems()) {
				if (stack.isEmpty()) continue;
				if (!(stack.getItem() instanceof ImaginaryItem)) return ItemStack.EMPTY;
				if (first.isEmpty()) first = stack;
				else if (!stack.is(first.getItem()) || !Objects.equals(ImaginaryItem.getColor(stack), ImaginaryItem.getColor(first))) return ItemStack.EMPTY;
				count++;
				uses += ImaginaryItem.getUses(stack);
			}
			return count < 2 || uses <= 0? ItemStack.EMPTY : ImaginaryItem.create(ImaginaryItem.getColor(first), ImaginaryItem.Mode.BLOCK, uses);
		}

		@Override
		public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
			return NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return PaintContent.CRAYON_MERGE.get();
		}
	}

	/** Mistura cores diferentes: um uso de cada giz vira 0,9 do novo. */
	public static class Mix extends Base {
		public Mix(ResourceLocation id, CraftingBookCategory category) {
			super(id, category);
		}

		@Override
		public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
			int count = 0;
			int r = 0;
			int g = 0;
			int b = 0;
			Integer first = null;
			boolean different = false;
			final Map<ImaginaryItem.Mode, Integer> modes = new EnumMap<>(ImaginaryItem.Mode.class);
			for (ItemStack stack : inv.getItems()) {
				if (stack.isEmpty()) continue;
				if (!ImaginaryItem.isCrayon(stack)) return ItemStack.EMPTY;
				final int color = ImaginaryItem.getColor(stack);
				if (first == null) first = color;
				else if (first != color) different = true;
				if (ImaginaryItem.getUses(stack) < ImaginaryItem.CRAFTING_COST) continue;
				count++;
				r += color >> 16 & 0xFF;
				g += color >> 8 & 0xFF;
				b += color & 0xFF;
				modes.merge(ImaginaryItem.getMode(stack), 1, Integer::sum);
			}
			// cores iguais são da receita de juntar, que tinha prioridade no original
			if (count < 2 || !different) return ItemStack.EMPTY;
			final ImaginaryItem.Mode mode = modes.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
			return ImaginaryItem.create(r / count << 16 | g / count << 8 | b / count, mode, count * 0.9F);
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return PaintContent.CRAYON_MIX.get();
		}
	}

	/** Papel e giz: óculos da cor do giz. */
	public static class Glasses extends Base {
		public Glasses(ResourceLocation id, CraftingBookCategory category) {
			super(id, category);
		}

		@Override
		public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
			ItemStack crayon = ItemStack.EMPTY;
			boolean paper = false;
			for (ItemStack stack : inv.getItems()) {
				if (stack.isEmpty()) continue;
				if (ImaginaryItem.isCrayon(stack) && crayon.isEmpty()) crayon = stack;
				else if (stack.is(Items.PAPER) && !paper) paper = true;
				else return ItemStack.EMPTY;
			}
			return crayon.isEmpty() || !paper? ItemStack.EMPTY : CrayonGlassesItem.create(ImaginaryItem.getColor(crayon));
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return PaintContent.CRAYON_GLASSES_RECIPE.get();
		}
	}
}
