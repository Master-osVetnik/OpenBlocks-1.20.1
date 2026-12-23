package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.OBSounds;
import openblocks.core.ItemMover;

public class XpBottlerBlockEntity extends SidedMachineBlockEntity {
	public static final int SLOT_INPUT = 0;
	public static final int SLOT_OUTPUT = 1;
	public static final int CHANNEL_INPUT = 0;
	public static final int CHANNEL_XP = 1;
	public static final int CHANNEL_OUTPUT = 2;
	public static final int PROGRESS_TICKS = 40;

	private int progress;

	public XpBottlerBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.XP_BOTTLER_BE.get(), pos, state, "openblocks.gui.xpbottler", 2, FluidXpUtils.getMaxPossibleFluidForXp(FluidXpUtils.XP_PER_BOTTLE), FluidXpUtils::isAccepted, 3, CHANNEL_XP, false);
		inventory.valid((slot, stack) -> slot == SLOT_INPUT && stack.is(Items.GLASS_BOTTLE));
		sidedItems.slot(SLOT_INPUT, CHANNEL_INPUT, true, false).slot(SLOT_OUTPUT, CHANNEL_OUTPUT, false, true);
	}

	public int getProgress() {
		return progress;
	}

	@Override
	public void tick() {
		if (level.isClientSide) return;
		if (sides.auto(CHANNEL_XP)) tank.fillFromSides(10, level, worldPosition, sides.sides(CHANNEL_XP));
		final ItemMover mover = new ItemMover(level, worldPosition).breakAfterFirstTry().randomizeSides().setMaxSize(1);
		if (sides.auto(CHANNEL_OUTPUT) && !inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) mover.setSides(sides.sides(CHANNEL_OUTPUT)).pushFromSlot(inventory, SLOT_OUTPUT);
		if (sides.auto(CHANNEL_INPUT) && inventory.getStackInSlot(SLOT_INPUT).isEmpty()) mover.setSides(sides.sides(CHANNEL_INPUT)).pullToSlot(inventory, SLOT_INPUT);
		work();
		syncIfDirty();
	}

	private boolean canWork() {
		if (!inventory.getStackInSlot(SLOT_INPUT).is(Items.GLASS_BOTTLE)) return false;
		final ItemStack output = inventory.getStackInSlot(SLOT_OUTPUT);
		if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, new ItemStack(Items.EXPERIENCE_BOTTLE)) || output.getCount() >= output.getMaxStackSize())) return false;
		return FluidXpUtils.getConverter(tank.getFluid()).filter(c -> c.fluidToXp(tank.getFluidAmount()) >= FluidXpUtils.XP_PER_BOTTLE).isPresent();
	}

	private void work() {
		if (!canWork()) {
			if (progress != 0) setProgress(0);
			return;
		}
		if (progress < PROGRESS_TICKS) {
			setProgress(progress + 1);
			return;
		}
		setProgress(0);
		level.playSound(null, worldPosition, OBSounds.BLOCK_XPBOTTLER_DONE.get(), SoundSource.BLOCKS, 0.5f, 0.8f);
		final FluidXpUtils.Converter converter = FluidXpUtils.getConverter(tank.getFluid()).orElseThrow();
		tank.drain(converter.xpToFluid(FluidXpUtils.XP_PER_BOTTLE), FluidAction.EXECUTE);
		inventory.extractItem(SLOT_INPUT, 1, false);
		inventory.setStackInSlot(SLOT_OUTPUT, new ItemStack(Items.EXPERIENCE_BOTTLE, inventory.getStackInSlot(SLOT_OUTPUT).getCount() + 1));
	}

	private void setProgress(int value) {
		progress = value;
		markDirty();
	}

	@Override
	protected void saveState(CompoundTag tag) {
		super.saveState(tag);
		tag.putInt("Progress", progress);
	}

	@Override
	protected void loadState(CompoundTag tag) {
		super.loadState(tag);
		progress = tag.getInt("Progress");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.XpBottler(id, inv, this);
	}
}
