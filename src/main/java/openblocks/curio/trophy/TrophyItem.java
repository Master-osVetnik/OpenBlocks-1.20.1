package openblocks.curio.trophy;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class TrophyItem extends BlockItem {
	public TrophyItem(Block block) {
		super(block, new Item.Properties());
	}

	@Override
	public Component getName(ItemStack stack) {
		final Trophy trophy = Trophy.fromStack(stack);
		return trophy == null? super.getName(stack) : Component.translatable(getDescriptionId() + ".entity", trophy.type.getDescription());
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(openblocks.curio.client.TrophyRenderer.ITEM);
	}
}
