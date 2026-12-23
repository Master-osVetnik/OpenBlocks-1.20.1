package openblocks.building;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Memórias em volta de um mapa vazio aumentam a escala dele. O original mostra a cruz com quatro memórias, mas aceita uma
 * linha memória-mapa-memória; as duas formas valem. Outros itens na grade não são mais engolidos.
 */
public class MapResizeRecipe extends CustomRecipe {
	public MapResizeRecipe(ResourceLocation id, CraftingBookCategory category) {
		super(id, category);
	}

	private static boolean isMemory(ItemStack stack) {
		return stack.is(BuildingContent.MAP_MEMORY.get());
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level) {
		if (grid.getWidth() < 3) return false;
		int map = -1;
		int memories = 0;
		for (int i = 0; i < grid.getContainerSize(); i++) {
			final ItemStack stack = grid.getItem(i);
			if (stack.isEmpty()) continue;
			if (isMemory(stack)) memories++;
			else if (stack.getItem() instanceof EmptyMapItem && map < 0) map = i;
			else return false;
		}
		if (map < 0 || EmptyMapItem.getScale(grid.getItem(map)) >= EmptyMapItem.MAX_SCALE) return false;
		final int width = grid.getWidth();
		if (map % width != 1 || !isMemory(grid.getItem(map - 1)) || !isMemory(grid.getItem(map + 1))) return false;
		if (memories == 2) return true;
		return memories == 4 && map >= width && map + width < grid.getContainerSize() && isMemory(grid.getItem(map - width)) && isMemory(grid.getItem(map + width));
	}

	@Override
	public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
		for (int i = 0; i < grid.getContainerSize(); i++)
			if (grid.getItem(i).getItem() instanceof EmptyMapItem) {
				final ItemStack result = EmptyMapItem.create(EmptyMapItem.getScale(grid.getItem(i)) + 1);
				if (grid.getItem(i).hasCustomHoverName()) result.setHoverName(grid.getItem(i).getHoverName());
				return result;
			}
		return ItemStack.EMPTY;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access) {
		return EmptyMapItem.create(1);
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width >= 3;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return BuildingContent.MAP_RESIZE.get();
	}
}
