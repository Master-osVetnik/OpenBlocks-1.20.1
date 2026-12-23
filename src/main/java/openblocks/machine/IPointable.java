package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** BlockEntity que pode ser mirado com o apontador. */
public interface IPointable {
	void onPointingStart(ItemStack stack, Player player);

	void onPointingEnd(ItemStack stack, Player player, BlockPos pos);
}
