package openblocks.building;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class GuideItem extends BlockItem {
	public GuideItem(Block block) {
		super(block, new Properties());
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		final CompoundTag tag = stack.getTag();
		if (tag == null) return;
		if (tag.contains("PosX") && tag.contains("NegX")) tooltip.add(Component.translatable("openblocks.misc.box",
				-tag.getInt("NegX"), -tag.getInt("NegY"), -tag.getInt("NegZ"), tag.getInt("PosX"), tag.getInt("PosY"), tag.getInt("PosZ")));
		if (tag.contains(GuideBlockEntity.TAG_COLOR)) tooltip.add(Component.translatable("openblocks.misc.color", String.format("%06X", tag.getInt(GuideBlockEntity.TAG_COLOR))));
		if (tag.contains(GuideBlockEntity.TAG_SHAPE)) {
			final GuideShape shape = GuideShape.byIndex(tag.getInt(GuideBlockEntity.TAG_SHAPE));
			if (shape != null) tooltip.add(Component.translatable("openblocks.misc.shape", shape.displayName()));
		}
	}
}
