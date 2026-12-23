package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import openblocks.core.BlockUtils;

/** Solta um item por pulso de redstone, com velocidade ajustável. */
public class ItemDropperBlockEntity extends InventoryBlockEntity implements MenuProvider {
	private boolean redstoneState;
	private double itemSpeed;
	private boolean useRedstoneStrength;

	public ItemDropperBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.ITEM_DROPPER_BE.get(), pos, state, 9);
	}

	public double getItemSpeed() {
		return itemSpeed;
	}

	public boolean getUseRedstoneStrength() {
		return useRedstoneStrength;
	}

	public void setItemSpeed(double speed) {
		itemSpeed = speed;
		sync();
	}

	public void setUseRedstoneStrength(boolean value) {
		useRedstoneStrength = value;
		sync();
	}

	@Override
	public void onNeighbourChanged(BlockPos from) {
		if (level.isClientSide) return;
		final int signal = level.getBestNeighborSignal(worldPosition);
		if (signal > 0 == redstoneState) return;
		redstoneState = signal > 0;
		setChanged();
		if (redstoneState) dropItem(itemSpeed * (useRedstoneStrength? signal / 15.0 : 1));
	}

	private void dropItem(double speed) {
		for (int i = 0; i < inventory.getSlots(); i++) {
			final ItemStack one = inventory.extractItem(i, 1, true);
			if (one.isEmpty()) continue;
			if (spawn((ServerLevel)level, one, speed)) inventory.extractItem(i, 1, false);
			return;
		}
	}

	private boolean spawn(ServerLevel level, ItemStack stack, double speed) {
		// a saída fica na base do modelo, oposta à direção guardada no estado
		final Direction out = getFront().getOpposite();
		final Vec3 pos = Vec3.atCenterOf(worldPosition.relative(out));
		return BlockUtils.withFakePlayer(level, player -> {
			player.moveTo(pos.x, pos.y - player.getEyeHeight(), pos.z, out.getAxis() == Direction.Axis.Y? 0 : out.toYRot(), -90 * out.getStepY());
			final ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
			item.setPos(pos.x, pos.y - item.getBbHeight(), pos.z);
			item.setPickUpDelay(40);
			final ItemTossEvent evt = new ItemTossEvent(item, player);
			if (MinecraftForge.EVENT_BUS.post(evt)) return false;
			evt.getEntity().setDeltaMovement(out.getStepX() * speed, out.getStepY() * speed, out.getStepZ() * speed);
			return level.addFreshEntity(evt.getEntity());
		});
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		writeSync(tag);
		tag.putBoolean("Powered", redstoneState);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		readSync(tag);
		redstoneState = tag.getBoolean("Powered");
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putDouble("Speed", itemSpeed);
		tag.putBoolean("UseRedstone", useRedstoneStrength);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		itemSpeed = tag.getDouble("Speed");
		useRedstoneStrength = tag.getBoolean("UseRedstone");
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("openblocks.gui.itemdropper");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.ItemDropper(id, inv, this);
	}
}
