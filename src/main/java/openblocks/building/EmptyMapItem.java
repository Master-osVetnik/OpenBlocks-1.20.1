package openblocks.building;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class EmptyMapItem extends Item {
	private static final String TAG_SCALE = "Scale";
	public static final int MAX_SCALE = 4;

	public EmptyMapItem() {
		super(new Properties());
	}

	public static ItemStack create(int scale) {
		final ItemStack result = new ItemStack(BuildingContent.EMPTY_MAP.get());
		result.getOrCreateTag().putInt(TAG_SCALE, scale);
		return result;
	}

	public static int getScale(ItemStack stack) {
		return stack.getTag() == null? 0 : HeightMapData.clampScale(stack.getTag().getInt(TAG_SCALE));
	}

	static void addToTab(CreativeModeTab.Output out) {
		for (int scale = 0; scale < MAX_SCALE; scale++)
			out.accept(create(scale));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.literal("Scale: 1:" + (1 << getScale(stack))));
	}
}
