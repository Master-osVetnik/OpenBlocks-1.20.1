package openblocks.building;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Mapa de relevo + mapa vazio da mesma escala = duas cópias. */
public class MapCloneRecipe extends CustomRecipe {
	public MapCloneRecipe(ResourceLocation id, CraftingBookCategory category) {
		super(id, category);
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level) {
		int emptyScale = -1;
		int mapScale = -1;
		for (int i = 0; i < grid.getContainerSize(); i++) {
			final ItemStack stack = grid.getItem(i);
			if (stack.isEmpty()) continue;
			if (stack.getItem() instanceof EmptyMapItem) {
				if (emptyScale >= 0) return false;
				emptyScale = EmptyMapItem.getScale(stack);
			} else if (stack.getItem() instanceof HeightMapItem) {
				if (mapScale >= 0) return false;
				final HeightMapData data = HeightMaps.get(level, HeightMapItem.getMapId(stack));
				if (data == null) return false;
				mapScale = data.scale;
			} else return false;
		}
		return mapScale >= 0 && emptyScale == mapScale;
	}

	@Override
	public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
		for (int i = 0; i < grid.getContainerSize(); i++)
			if (grid.getItem(i).getItem() instanceof HeightMapItem) return grid.getItem(i).copyWithCount(2);
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 2;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return BuildingContent.MAP_CLONE.get();
	}
}
