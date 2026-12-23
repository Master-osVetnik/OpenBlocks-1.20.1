package openblocks.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

/** Porquinho que mostra de que mod é um item e quem o fez. */
public class DonationStationBlockEntity extends OBBlockEntity implements MenuProvider {
	public final OBInventory inventory = new OBInventory(this, 1);
	private final LazyOptional<IItemHandler> capability = LazyOptional.of(() -> inventory);

	public DonationStationBlockEntity(BlockPos pos, BlockState state) {
		super(BuildingContent.DONATION_STATION_BE.get(), pos, state);
	}

	@Override
	protected IItemHandler droppedInventory() {
		return inventory;
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Items", inventory.serializeNBT());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("Items"));
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		return cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved()? capability.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		capability.invalidate();
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("openblocks.gui.donationstation");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
		return new DonationStationMenu(id, playerInventory, this);
	}
}
