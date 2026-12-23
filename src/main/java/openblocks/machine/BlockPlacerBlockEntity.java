package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.ItemHandlerHelper;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.core.BlockUtils;

/** Usa o primeiro item do inventário no espaço da frente, como um jogador faria. */
public class BlockPlacerBlockEntity extends BlockManipulatorBlockEntity implements MenuProvider {
	private boolean skipActionOnInventoryUpdate;

	public BlockPlacerBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.BLOCK_PLACER_BE.get(), pos, state, 9);
	}

	@Override
	protected int getActionLimit() {
		return Config.blockPlacerActionLimit;
	}

	@Override
	protected void onInventoryChanged(int slot) {
		super.onInventoryChanged(slot);
		if (skipActionOnInventoryUpdate || level == null || level.isClientSide || inventory.getStackInSlot(slot).isEmpty()) return;
		if (level.getBlockEntity(worldPosition) == this && isPowered()) triggerBlockAction();
	}

	@Override
	protected boolean canWork(BlockState targetState, BlockPos target, Direction direction) {
		return !inventory.isEmpty() && (targetState.isAir() || targetState.canBeReplaced());
	}

	@Override
	protected void doWork(ServerLevel level, BlockState targetState, BlockPos target, Direction direction) {
		int slot = 0;
		while (inventory.getStackInSlot(slot).isEmpty())
			if (++slot >= inventory.getSlots()) return;
		final int used = slot;
		final ItemStack stack = inventory.getStackInSlot(used);
		BlockUtils.withFakePlayer(level, player -> {
			player.getInventory().selected = 0;
			player.getInventory().setItem(0, stack.copy());
			use(level, player, target, direction);
			skipActionOnInventoryUpdate = true;
			try {
				final ItemStack result = player.getInventory().removeItemNoUpdate(0);
				if (!ItemStack.matches(result, stack)) inventory.setStackInSlot(used, result);
				// o que o uso tiver criado além do item (recipientes vazios etc.) volta ao inventário ou cai no chão
				for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
					final ItemStack extra = player.getInventory().removeItemNoUpdate(i);
					if (extra.isEmpty()) continue;
					final ItemStack leftover = ItemHandlerHelper.insertItem(inventory, extra, false);
					if (!leftover.isEmpty()) BlockUtils.dropItem(level, worldPosition, leftover);
				}
			} finally {
				skipActionOnInventoryUpdate = false;
			}
			return null;
		});
	}

	/** O jogador fica além do alvo, olhando para o colocador, para que pistões e afins apontem na mesma direção dele. */
	private static void use(ServerLevel level, FakePlayer player, BlockPos target, Direction direction) {
		final Vec3 center = Vec3.atCenterOf(target);
		final float pitch = direction == Direction.UP? 90 : direction == Direction.DOWN? -90 : 0;
		final float yaw = direction.getAxis() == Direction.Axis.Y? 0 : direction.getOpposite().toYRot();
		player.moveTo(center.x + direction.getStepX() * 2, target.getY() + direction.getStepY() * 2, center.z + direction.getStepZ() * 2, yaw, pitch);
		player.setYHeadRot(yaw);
		player.setShiftKeyDown(false);
		final BlockHitResult hit = new BlockHitResult(center, direction.getOpposite(), target, false);
		final InteractionHand hand = InteractionHand.MAIN_HAND;
		final ItemStack stack = player.getMainHandItem();
		try {
			final PlayerInteractEvent.RightClickBlock evt = ForgeHooks.onRightClickBlock(player, hand, target, hit);
			if (evt.isCanceled()) return;
			final UseOnContext ctx = new UseOnContext(player, hand, hit);
			if (evt.getUseItem() != Event.Result.DENY && stack.onItemUseFirst(ctx) != InteractionResult.PASS) return;
			InteractionResult result = InteractionResult.PASS;
			if (evt.getUseBlock() != Event.Result.DENY) result = level.getBlockState(target).use(level, player, hand, hit);
			if (result.consumesAction()? evt.getUseItem() == Event.Result.ALLOW : evt.getUseItem() != Event.Result.DENY) stack.useOn(ctx);
		} catch (RuntimeException e) {
			OpenBlocks.LOG.warn("Falha ao usar {} com o jogador falso em {}", stack, target, e);
		}
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("openblocks.gui.blockplacer");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.BlockPlacer(id, inv, this);
	}
}
