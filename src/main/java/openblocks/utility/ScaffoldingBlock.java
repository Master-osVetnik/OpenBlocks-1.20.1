package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import openblocks.Config;
import openblocks.core.OBBlock;

/** Andaime que se desfaz sozinho com o tempo. */
public class ScaffoldingBlock extends OBBlock {
	public ScaffoldingBlock() {
		super(soft(MapColor.WOOL).strength(0.1F).randomTicks().noOcclusion().ignitedByLava().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (Config.scaffoldingDespawnRate <= 0 || random.nextInt(Config.scaffoldingDespawnRate) == 0) level.destroyBlock(pos, true);
	}

	@Override
	public boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
		return neighbour.is(this) || super.skipRendering(state, neighbour, side);
	}

	public static class Item extends BlockItem {
		public Item(Block block) {
			super(block, new Properties());
		}

		@Override
		public int getBurnTime(ItemStack stack, RecipeType<?> type) {
			return 100;
		}
	}
}
