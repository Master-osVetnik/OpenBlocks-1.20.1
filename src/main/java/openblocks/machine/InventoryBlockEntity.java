package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

/** BlockEntity com um inventário aberto para todos os lados. */
public abstract class InventoryBlockEntity extends OBBlockEntity {
	public final OBInventory inventory;
	private LazyOptional<IItemHandler> itemCap;

	protected InventoryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
		super(type, pos, state);
		inventory = new OBInventory(this, slots);
		itemCap = LazyOptional.of(() -> inventory);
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
}
