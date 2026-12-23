package openblocks.building;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Mapa de relevo; o id, que era o dano do item, fica no NBT. */
public class HeightMapItem extends Item {
	private static final String TAG_MAP = "Map";

	public HeightMapItem() {
		super(new Properties());
	}

	public static ItemStack create(int mapId) {
		final ItemStack result = new ItemStack(BuildingContent.HEIGHT_MAP.get());
		result.getOrCreateTag().putInt(TAG_MAP, mapId);
		return result;
	}

	/** Id do mapa, ou -1 se o item não é um mapa de relevo com id. */
	public static int getMapId(ItemStack stack) {
		return stack.getItem() instanceof HeightMapItem && stack.getTag() != null && stack.getTag().contains(TAG_MAP)? stack.getTag().getInt(TAG_MAP) : -1;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		final HeightMapData data = HeightMaps.get(level, getMapId(stack));
		if (data == null) return;
		tooltip.add(Component.literal("Center X: " + data.centerX));
		tooltip.add(Component.literal("Center Z: " + data.centerZ));
		tooltip.add(Component.literal("Scale: 1:" + (1 << data.scale)));
	}
}
