package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.core.BlockUtils;
import openblocks.core.ItemMover;
import openblocks.core.XpUtils;

/** Bigorna que conserta e combina sozinha, pagando com XP líquido. */
public class AutoAnvilBlockEntity extends SidedMachineBlockEntity {
	public static final int SLOT_TOOL = 0;
	public static final int SLOT_MODIFIER = 1;
	public static final int SLOT_OUTPUT = 2;
	public static final int CHANNEL_TOOL = 0;
	public static final int CHANNEL_MODIFIER = 1;
	public static final int CHANNEL_XP = 2;
	public static final int CHANNEL_OUTPUT = 3;
	public static final int MAX_STORED_LEVELS = 45;
	private static final int TOTAL_COOLDOWN = 40;

	private int cooldown;

	public AutoAnvilBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.AUTO_ANVIL_BE.get(), pos, state, "openblocks.gui.autoanvil", 3, FluidXpUtils.getMaxPossibleFluidForLevel(MAX_STORED_LEVELS), FluidXpUtils::isAccepted, 4, CHANNEL_XP, false);
		inventory.valid((slot, stack) -> slot != SLOT_OUTPUT);
		sidedItems.slot(SLOT_TOOL, CHANNEL_TOOL, true, false).slot(SLOT_MODIFIER, CHANNEL_MODIFIER, true, false).slot(SLOT_OUTPUT, CHANNEL_OUTPUT, false, true);
	}

	private boolean isEmpty(int slot) {
		return inventory.getStackInSlot(slot).isEmpty();
	}

	@Override
	public void tick() {
		if (level.isClientSide) return;
		if (sides.auto(CHANNEL_XP)) tank.fillFromSides(100, level, worldPosition, sides.sides(CHANNEL_XP));
		final ItemMover mover = new ItemMover(level, worldPosition).breakAfterFirstTry().randomizeSides().setMaxSize(1);
		if (sides.auto(CHANNEL_OUTPUT) && !isEmpty(SLOT_OUTPUT)) mover.setSides(sides.sides(CHANNEL_OUTPUT)).pushFromSlot(inventory, SLOT_OUTPUT);
		if (sides.auto(CHANNEL_TOOL) && isEmpty(SLOT_TOOL)) mover.setSides(sides.sides(CHANNEL_TOOL)).pullToSlot(inventory, SLOT_TOOL);
		if (sides.auto(CHANNEL_MODIFIER)) mover.setSides(sides.sides(CHANNEL_MODIFIER)).pullToSlot(inventory, SLOT_MODIFIER);
		if (cooldown-- < 0 && isEmpty(SLOT_OUTPUT)) {
			if (!isEmpty(SLOT_TOOL)) repairItem();
			cooldown = TOTAL_COOLDOWN;
		}
		syncIfDirty();
	}

	private void repairItem() {
		// cópias: ouvintes do evento da bigorna não podem mexer no inventário
		final ItemStack modifier = inventory.getStackInSlot(SLOT_MODIFIER).copy();
		final AnvilLogic logic = new AnvilLogic(inventory.getStackInSlot(SLOT_TOOL).copy(), modifier, BlockUtils.fakePlayer((ServerLevel)level));
		if (logic.output.isEmpty()) return;
		final FluidXpUtils.Converter converter = FluidXpUtils.getConverter(tank.getFluid()).orElse(null);
		if (converter == null) return;
		final int cost = converter.xpToFluid(XpUtils.getExperienceForLevel(logic.levelCost));
		if (tank.getFluidAmount() < cost) return;
		tank.drain(cost, FluidAction.EXECUTE);
		if (logic.modifierCost > 0) modifier.shrink(logic.modifierCost);
		inventory.setStackInSlot(SLOT_MODIFIER, logic.modifierCost > 0? modifier : ItemStack.EMPTY);
		inventory.setStackInSlot(SLOT_TOOL, ItemStack.EMPTY);
		inventory.setStackInSlot(SLOT_OUTPUT, logic.output.copy());
		level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.3f, 1);
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.AutoAnvil(id, inv, this);
	}
}
