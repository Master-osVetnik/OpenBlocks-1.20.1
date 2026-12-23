package openblocks.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import openblocks.Config;
import openblocks.core.BlockUtils;
import openblocks.core.ItemMover;

/** Quebra o bloco da frente e guarda os drops no inventário de trás; sem espaço, eles ficam no chão. */
public class BlockBreakerBlockEntity extends BlockManipulatorBlockEntity {
	/** Ferramentas testadas, na ordem do OpenModsLib. */
	private static final List<Item> TOOLS = List.of(Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE, Items.DIAMOND_SWORD, Items.SHEARS);

	public BlockBreakerBlockEntity(BlockPos pos, BlockState state) {
		// o slot nunca recebe nada: existe para que canos de outros mods se liguem ao bloco
		super(MachineContent.BLOCK_BREAKER_BE.get(), pos, state, 1);
		inventory.valid((slot, stack) -> false);
	}

	@Override
	protected int getActionLimit() {
		return Config.blockBreakerActionLimit;
	}

	@Override
	protected boolean canWork(BlockState targetState, BlockPos target, Direction direction) {
		return !targetState.isAir() && !targetState.is(Blocks.BEDROCK) && targetState.getDestroySpeed(level, target) > -1;
	}

	@Override
	protected void doWork(ServerLevel level, BlockState targetState, BlockPos target, Direction direction) {
		final List<ItemEntity> drops = BlockUtils.withFakePlayer(level, player -> breakBlock(level, targetState, target, player));
		if (drops.isEmpty()) return;
		final IItemHandler inventory = ItemMover.handlerAt(level, worldPosition.relative(direction.getOpposite()), direction);
		if (inventory == null) return;
		for (ItemEntity drop : drops) {
			if (drop.isRemoved()) continue;
			final ItemStack leftover = ItemHandlerHelper.insertItem(inventory, drop.getItem().copy(), false);
			if (leftover.isEmpty()) drop.discard();
			else drop.setItem(leftover);
		}
	}

	private static ItemStack findTool(ServerLevel level, BlockState state, BlockPos pos, FakePlayer player) {
		for (Item tool : TOOLS) {
			final ItemStack stack = new ItemStack(tool);
			player.getInventory().setItem(0, stack);
			if (state.canHarvestBlock(level, pos, player)) return stack;
		}
		final ItemStack fallback = new ItemStack(Items.DIAMOND_PICKAXE);
		player.getInventory().setItem(0, fallback);
		return fallback;
	}

	/** Mesma sequência de ServerPlayerGameMode.destroyBlock. */
	private static List<ItemEntity> breakBlock(ServerLevel level, BlockState state, BlockPos pos, FakePlayer player) {
		if (!level.mayInteract(player, pos)) return List.of();
		player.getInventory().selected = 0;
		player.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		final ItemStack tool = findTool(level, state, pos, player);
		try (DropCapture capture = new DropCapture(level, pos)) {
			if (ForgeHooks.onBlockBreakEvent(level, net.minecraft.world.level.GameType.SURVIVAL, player, pos) == -1) return List.of();
			final BlockEntity be = level.getBlockEntity(pos);
			final Block block = state.getBlock();
			final boolean canHarvest = state.canHarvestBlock(level, pos, player);
			if (state.onDestroyedByPlayer(level, pos, player, canHarvest, level.getFluidState(pos))) {
				block.destroy(level, pos, state);
				if (canHarvest) block.playerDestroy(level, player, pos, state, be, tool.copy());
			}
			return capture.drops;
		}
	}
}
