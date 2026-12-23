package openblocks.machine;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;
import openblocks.core.OBTank;
import openblocks.core.SideConfig;
import openblocks.core.SidedFluids;
import openblocks.core.SidedItems;

/** Máquina com inventário, tanque de experiência e abas que liberam cada lado. */
public abstract class SidedMachineBlockEntity extends OBBlockEntity implements SideConfig.Holder, MenuProvider {
	public final OBInventory inventory;
	protected final OBTank tank;
	protected final SideConfig sides;
	protected final SidedItems sidedItems;
	private final SidedFluids sidedFluids;
	private final String titleKey;
	/** Há algo a enviar aos clientes no fim do tick. */
	protected boolean dirty;

	protected SidedMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String titleKey, int slots, int tankCapacity, Predicate<FluidStack> filter, int channels, int fluidChannel, boolean fluidOutput) {
		super(type, pos, state);
		this.titleKey = titleKey;
		inventory = new OBInventory(this, slots);
		tank = new OBTank(tankCapacity, filter, this::markDirty);
		sides = new SideConfig(channels);
		sidedItems = new SidedItems(inventory, sides);
		sidedFluids = new SidedFluids(tank, sides, fluidChannel, fluidOutput, !fluidOutput);
	}

	protected void markDirty() {
		setChanged();
		dirty = true;
	}

	/** Chamar no fim do tick do servidor. */
	protected void syncIfDirty() {
		if (!dirty) return;
		dirty = false;
		sync();
	}

	public OBTank getTank() {
		return tank;
	}

	@Override
	public SideConfig getSideConfig() {
		return sides;
	}

	@Override
	public void onSideConfigChanged() {
		markDirty();
		// canos vizinhos precisam consultar os lados de novo
		level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
	}

	@Override
	protected IItemHandler droppedInventory() {
		return inventory;
	}

	/** Estado que também vai para o cliente. */
	protected void saveState(CompoundTag tag) {
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.put("Config", sides.save());
	}

	protected void loadState(CompoundTag tag) {
		tank.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompound("Tank")));
		sides.load(tag.getCompound("Config"));
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		saveState(tag);
		tag.put("Inventory", inventory.serializeNBT());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		loadState(tag);
		inventory.deserializeNBT(tag.getCompound("Inventory"));
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		saveState(tag);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		loadState(tag);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) return sidedItems.get(side).cast();
		if (cap == ForgeCapabilities.FLUID_HANDLER) return sidedFluids.get(side).cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		sidedItems.invalidate();
		sidedFluids.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		sidedItems.revive();
		sidedFluids.revive();
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(titleKey);
	}
}
