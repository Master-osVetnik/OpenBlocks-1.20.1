package openblocks.machine;

import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class CannonBlockItem extends BlockItem {
	public CannonBlockItem(Block block) {
		super(block, new Properties());
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		openblocks.machine.client.MachineItemRenderer.register(consumer);
	}
}
