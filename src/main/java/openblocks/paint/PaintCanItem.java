package openblocks.paint;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import openblocks.core.ColorMeta;

public class PaintCanItem extends BlockItem {
	private static final String TAG_AMOUNT = "amount";
	private static final String TAG_COLOR = "color";
	public static final int FULL_CAN_SIZE = 30;

	public PaintCanItem(Block block) {
		super(block, new Item.Properties().stacksTo(1));
	}

	public static int getColor(ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		return tag != null? tag.getInt(TAG_COLOR) : 0xFFFFFF;
	}

	public static int getAmount(ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		return tag != null? tag.getInt(TAG_AMOUNT) : 0;
	}

	public static ItemStack create(int color, int amount) {
		final ItemStack stack = new ItemStack(PaintContent.PAINT_CAN.get());
		stack.getOrCreateTag().putInt(TAG_COLOR, color);
		stack.getOrCreateTag().putInt(TAG_AMOUNT, amount);
		return stack;
	}

	static void addToTab(CreativeModeTab.Output out) {
		for (ColorMeta c : ColorMeta.values())
			out.accept(create(c.rgb, FULL_CAN_SIZE));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.literal(String.format("#%06X", getColor(stack))));
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return stack.hasTag() && getAmount(stack) < FULL_CAN_SIZE;
	}

	private static float fill(ItemStack stack) {
		return Mth.clamp((float)getAmount(stack) / FULL_CAN_SIZE, 0, 1);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13 * fill(stack));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(fill(stack) / 3, 1, 1);
	}
}
