package openblocks.utility;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.ChatFormatting;
import openblocks.core.ColorMeta;

/** Item de bloco colorido: nome comum a todas as cores, com a cor na dica. */
public class ColoredBlockItem extends BlockItem {
	public final DyeColor color;
	private final String nameKey;

	public ColoredBlockItem(Block block, DyeColor color, String nameKey) {
		super(block, new Properties());
		this.color = color;
		this.nameKey = nameKey;
	}

	@Override
	public String getDescriptionId() {
		return nameKey;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(ColorMeta.of(color).unlocalizedName).withStyle(ChatFormatting.GRAY));
	}
}
