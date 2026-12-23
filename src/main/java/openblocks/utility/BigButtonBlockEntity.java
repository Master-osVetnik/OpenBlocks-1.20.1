package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

public class BigButtonBlockEntity extends OBBlockEntity implements MenuProvider {
	public final OBInventory inventory = new OBInventory(this, 8);
	private LazyOptional<IItemHandler> itemCap = LazyOptional.of(() -> inventory);

	public BigButtonBlockEntity(BlockPos pos, BlockState state) {
		super(UtilityContent.BIG_BUTTON_BE.get(), pos, state);
	}

	/** Duração do pulso em ticks. */
	public int getTickTime() {
		int result = 0;
		for (ItemStack stack : inventory.stacks())
			result += stack.getCount();
		return Math.max(result, 1);
	}

	@Override
	protected IItemHandler droppedInventory() {
		return inventory;
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Inventory", inventory.serializeNBT());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("Inventory"));
	}

	@Override
	protected void writeSync(CompoundTag tag) {}

	@Override
	protected void readSync(CompoundTag tag) {}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		return cap == ForgeCapabilities.ITEM_HANDLER? itemCap.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		itemCap.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		itemCap = LazyOptional.of(() -> inventory);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("openblocks.gui.bigbutton");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new BigButtonMenu(id, inv, this);
	}
}
