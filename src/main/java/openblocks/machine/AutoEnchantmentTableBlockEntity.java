package openblocks.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.core.ItemMover;
import openblocks.core.XpUtils;

/** Mesa que encanta sozinha com lápis-lazúli e XP líquido. */
public class AutoEnchantmentTableBlockEntity extends SidedMachineBlockEntity {
	public static final int SLOT_TOOL = 0;
	public static final int SLOT_OUTPUT = 1;
	public static final int SLOT_LAPIS = 2;
	public static final int CHANNEL_TOOL = 0;
	public static final int CHANNEL_LAPIS = 1;
	public static final int CHANNEL_XP = 2;
	public static final int CHANNEL_OUTPUT = 3;
	public static final int MAX_STORED_LEVELS = 30;
	public static final int MAX_POWER = 30;
	private static final int POWER_CHECK_PERIOD = 20;

	private int powerLimit = 1;
	private int availablePower;
	/** 0 a 2: qual das três opções da mesa comum é usada. */
	private int selectedLevel;
	private long seed;
	private int powerCheckCountdown;

	/** Animação do livro, só no cliente. */
	public final BookState book = new BookState();

	public AutoEnchantmentTableBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.AUTO_ENCHANTMENT_TABLE_BE.get(), pos, state, "openblocks.gui.autoenchantmenttable", 3, FluidXpUtils.getMaxPossibleFluidForLevel(MAX_STORED_LEVELS), FluidXpUtils::isAccepted, 4, CHANNEL_XP, false);
		inventory.valid(AutoEnchantmentTableBlockEntity::isValid);
		// uma pilha não é encantável e travaria a mesa
		inventory.limit(slot -> slot == SLOT_TOOL? 1 : 64);
		sidedItems.slot(SLOT_TOOL, CHANNEL_TOOL, true, false).slot(SLOT_LAPIS, CHANNEL_LAPIS, true, false).slot(SLOT_OUTPUT, CHANNEL_OUTPUT, false, true);
		seed = RandomSource.create().nextLong();
	}

	private static boolean isValid(int slot, ItemStack stack) {
		return switch (slot) {
			case SLOT_TOOL -> stack.copyWithCount(1).isEnchantable();
			case SLOT_LAPIS -> stack.is(Tags.Items.GEMS_LAPIS);
			default -> false;
		};
	}

	public int getPowerLimit() {
		return powerLimit;
	}

	public int getAvailablePower() {
		return availablePower;
	}

	public int getSelectedLevel() {
		return selectedLevel;
	}

	public void setPowerLimit(int value) {
		powerLimit = Mth.clamp(value, 1, MAX_POWER);
		markDirty();
	}

	public void setSelectedLevel(int value) {
		selectedLevel = Mth.clamp(value, 0, 2);
		markDirty();
	}

	@Override
	public void tick() {
		if (level.isClientSide) {
			book.tick(this);
			return;
		}
		if (sides.auto(CHANNEL_XP)) tank.fillFromSides(80, level, worldPosition, sides.sides(CHANNEL_XP));
		if (powerCheckCountdown-- <= 0) {
			powerCheckCountdown = POWER_CHECK_PERIOD;
			final int power = (int)findPower();
			if (power != availablePower) {
				availablePower = power;
				markDirty();
			}
		}
		final ItemMover mover = new ItemMover(level, worldPosition).breakAfterFirstTry().randomizeSides().setMaxSize(1);
		if (sides.auto(CHANNEL_OUTPUT) && !inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) mover.setSides(sides.sides(CHANNEL_OUTPUT)).pushFromSlot(inventory, SLOT_OUTPUT);
		if (sides.auto(CHANNEL_TOOL) && inventory.getStackInSlot(SLOT_TOOL).isEmpty()) mover.setSides(sides.sides(CHANNEL_TOOL)).pullToSlot(inventory, SLOT_TOOL);
		if (sides.auto(CHANNEL_LAPIS)) mover.setSides(sides.sides(CHANNEL_LAPIS)).pullToSlot(inventory, SLOT_LAPIS);
		tryEnchantItem();
		syncIfDirty();
	}

	private float findPower() {
		float power = 0;
		for (BlockPos shelf : EnchantmentTableBlock.BOOKSHELF_OFFSETS)
			if (EnchantmentTableBlock.isValidBookShelf(level, worldPosition, shelf)) {
				final BlockPos pos = worldPosition.offset(shelf);
				power += level.getBlockState(pos).getEnchantPowerBonus(level, pos);
			}
		return power;
	}

	private void tryEnchantItem() {
		final ItemStack tool = inventory.getStackInSlot(SLOT_TOOL);
		if (tool.isEmpty() || !tool.isEnchantable() || !inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) return;
		final int cost = selectedLevel + 1;
		if (inventory.getStackInSlot(SLOT_LAPIS).getCount() < cost) return;
		final int power = Math.min(availablePower, powerLimit);
		if (power <= 0) return;

		final RandomSource random = RandomSource.create(seed);
		final int required = EnchantmentHelper.getEnchantmentCost(random, selectedLevel, power, tool);
		if (required <= cost) return;
		final FluidXpUtils.Converter converter = FluidXpUtils.getConverter(tank.getFluid()).orElse(null);
		if (converter == null) return;
		if (XpUtils.getLevelForExperience(converter.fluidToXp(tank.getFluidAmount())) < required) return;
		final int fluidCost = converter.xpToFluid(XpUtils.getExperienceForLevel(required) - XpUtils.getExperienceForLevel(required - cost));
		if (tank.getFluidAmount() < fluidCost) return;

		final ItemStack result = enchant(random, tool, required);
		seed = RandomSource.create().nextLong();
		setChanged();
		// nada aplicável: tenta de novo com outra semente em vez de cobrar por um item sem encantamento
		if (result.isEmpty()) return;
		inventory.setStackInSlot(SLOT_TOOL, ItemStack.EMPTY);
		inventory.setStackInSlot(SLOT_OUTPUT, result);
		inventory.extractItem(SLOT_LAPIS, cost, false);
		tank.drain(fluidCost, FluidAction.EXECUTE);
	}

	private ItemStack enchant(RandomSource random, ItemStack tool, int levels) {
		random.setSeed(seed + selectedLevel);
		final List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(random, tool, levels, false);
		final boolean isBook = tool.is(Items.BOOK);
		if (isBook && list.size() > 1) list.remove(random.nextInt(list.size()));
		if (list.isEmpty()) return ItemStack.EMPTY;
		final ItemStack result = isBook? new ItemStack(Items.ENCHANTED_BOOK) : tool.copy();
		if (isBook && tool.hasTag()) result.setTag(tool.getTag().copy());
		for (EnchantmentInstance e : list)
			if (isBook) EnchantedBookItem.addEnchantment(result, e);
			else result.enchant(e.enchantment, e.level);
		return result;
	}

	@Override
	protected void saveState(CompoundTag tag) {
		super.saveState(tag);
		tag.putInt("PowerLimit", powerLimit);
		tag.putInt("AvailablePower", availablePower);
		tag.putInt("Level", selectedLevel);
	}

	@Override
	protected void loadState(CompoundTag tag) {
		super.loadState(tag);
		powerLimit = Mth.clamp(tag.getInt("PowerLimit"), 1, MAX_POWER);
		availablePower = tag.getInt("AvailablePower");
		selectedLevel = Mth.clamp(tag.getInt("Level"), 0, 2);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putLong("Seed", seed);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		if (tag.contains("Seed")) seed = tag.getLong("Seed");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.AutoEnchantmentTable(id, inv, this);
	}

	/** Mesma animação do livro da mesa de encantamentos. */
	public static class BookState {
		private static final RandomSource RANDOM = RandomSource.create();

		public int time;
		public float flip;
		public float flipO;
		private float flipT;
		private float flipA;
		public float open;
		public float openO;
		public float rot;
		public float rotO;
		private float targetRot;

		void tick(AutoEnchantmentTableBlockEntity table) {
			openO = open;
			rotO = rot;
			final BlockPos pos = table.worldPosition;
			final Player player = table.level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, false);
			if (player != null) {
				targetRot = (float)Mth.atan2(player.getZ() - (pos.getZ() + 0.5), player.getX() - (pos.getX() + 0.5));
				open += 0.1f;
				if (open < 0.5f || RANDOM.nextInt(40) == 0) {
					final float before = flipT;
					do flipT += RANDOM.nextInt(4) - RANDOM.nextInt(4);
					while (before == flipT);
				}
			} else {
				targetRot += 0.02f;
				open -= 0.1f;
			}
			rot = wrap(rot);
			targetRot = wrap(targetRot);
			rot += wrap(targetRot - rot) * 0.4f;
			open = Mth.clamp(open, 0, 1);
			time++;
			flipO = flip;
			flipA += (Mth.clamp((flipT - flip) * 0.4f, -0.2f, 0.2f) - flipA) * 0.9f;
			flip += flipA;
		}

		public static float wrap(float angle) {
			while (angle >= Mth.PI)
				angle -= Mth.TWO_PI;
			while (angle < -Mth.PI)
				angle += Mth.TWO_PI;
			return angle;
		}
	}
}
