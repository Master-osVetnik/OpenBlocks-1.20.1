package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.FarmlandWaterManager;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.ticket.AABBTicket;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import openblocks.Config;
import openblocks.core.BlockUtils;
import openblocks.core.OBTank;

/** Irriga a plantação em volta e aduba aos poucos, gastando água do bloco de baixo e, se houver, farinha de osso. */
public class SprinklerBlockEntity extends InventoryBlockEntity implements MenuProvider {
	private static final double[] SPRAY_DELTA = { 0.2, 0.25, 0.5 };
	private static final int[] SPRAY_INTERVAL = { 1, 5, 20 };
	private static final double SPRAY_SIDE_SCATTER = Math.toRadians(25);

	private final OBTank tank = new OBTank(Math.max(1, Config.sprinklerInternalTank), f -> f.isFluidEqual(new FluidStack(Fluids.WATER, 1)), this::setChanged);
	private final IFluidHandler drainOnly = new DrainOnly();
	private LazyOptional<IFluidHandler> fluidCap = LazyOptional.of(() -> drainOnly);
	private AABBTicket waterTicket;
	private boolean hasBonemeal;
	private boolean enabled;
	private int ticks;

	public SprinklerBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.SPRINKLER_BE.get(), pos, state, 9);
		inventory.valid((slot, stack) -> stack.is(Items.BONE_MEAL));
	}

	public boolean isEnabled() {
		return enabled;
	}

	public OBTank getTank() {
		return tank;
	}

	// ---- terra arada: o bloco original contava como água

	@Override
	public void onLoad() {
		super.onLoad();
		if (!level.isClientSide && waterTicket == null) waterTicket = FarmlandWaterManager.addAABBTicket(level, new AABB(worldPosition).inflate(4, 0, 4).expandTowards(0, -1, 0));
	}

	private void releaseWater() {
		if (waterTicket != null) waterTicket.invalidate();
		waterTicket = null;
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		releaseWater();
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		releaseWater();
	}

	// ---- trabalho

	@Override
	public void tick() {
		if (!level.isClientSide) {
			if (tank.isEmpty()) tank.fillFromSide(tank.getCapacity(), level, worldPosition, Direction.DOWN);
			if (ticks % Math.max(1, Config.sprinklerBonemealConsumeRate) == 0) hasBonemeal = consumeBonemeal();
			if (ticks % Math.max(1, Config.sprinklerWaterConsumeRate) == 0) setEnabled(!tank.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty());
		}
		ticks++;
		if (!enabled) return;
		if (level.isClientSide) sprayParticles();
		else attemptFertilize();
	}

	private void setEnabled(boolean value) {
		if (enabled == value) return;
		enabled = value;
		sync();
	}

	private boolean consumeBonemeal() {
		for (int i = 0; i < inventory.getSlots(); i++)
			if (inventory.getStackInSlot(i).is(Items.BONE_MEAL)) return !inventory.extractItem(i, 1, false).isEmpty();
		return false;
	}

	private void attemptFertilize() {
		final int chance = hasBonemeal? Config.sprinklerBonemealFertizizeChance : Config.sprinklerFertilizeChance;
		if (chance <= 0 || level.random.nextDouble() >= 1.0 / chance) return;
		final int range = Math.max(0, Config.sprinklerEffectiveRange);
		final RandomSource random = level.random;
		final int x = random.nextInt(2 * range + 1) - range;
		final int z = random.nextInt(2 * range + 1) - range;
		BlockUtils.withFakePlayer((ServerLevel)level, player -> {
			for (int y = -1; y <= 1; y++)
				if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, worldPosition.offset(x, y, z), player)) return true;
			return false;
		});
	}

	/** Posição do bico, de -1 a 1. */
	public float getSprayDirection(float partial) {
		return enabled? Mth.sin((ticks + partial) * 0.02f) : 0;
	}

	private void sprayParticles() {
		final int setting = Mth.clamp(LiquidSpray.particleSetting.getAsInt(), 0, 2);
		if (ticks % SPRAY_INTERVAL[setting] != 0) return;
		final Direction front = getFront();
		final int ox = front.getStepX();
		final int oz = front.getStepZ();
		final double forward = Math.sin(Math.toRadians(getSprayDirection(0) * 25));
		for (double outlet = -0.5; outlet <= 0.5; outlet += SPRAY_DELTA[setting]) {
			final double side = Math.sin(SPRAY_SIDE_SCATTER * (level.random.nextDouble() - 0.5));
			LiquidSpray.spawn(level, new FluidStack(Fluids.WATER, 1), worldPosition.getX() + 0.5 + outlet * 0.6 * ox, worldPosition.getY() + 0.2, worldPosition.getZ() + 0.5 + outlet * 0.6 * oz, 0.3f, 0.7f,
					new Vec3(forward * oz / -2 + side * ox, 0.35, forward * ox / 2 + side * oz));
		}
	}

	// ---- dados

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.putBoolean("Enabled", enabled);
		tag.putBoolean("Bonemeal", hasBonemeal);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		tank.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompound("Tank")));
		enabled = tag.getBoolean("Enabled");
		hasBonemeal = tag.getBoolean("Bonemeal");
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putBoolean("Enabled", enabled);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		enabled = tag.getBoolean("Enabled");
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		return cap == ForgeCapabilities.FLUID_HANDLER? fluidCap.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		fluidCap.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		fluidCap = LazyOptional.of(() -> drainOnly);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("openblocks.gui.sprinkler");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.Sprinkler(id, inv, this);
	}

	/** Os vizinhos só podem retirar água; quem enche é o próprio irrigador. */
	private class DrainOnly implements IFluidHandler {
		@Override
		public int getTanks() {
			return tank.getTanks();
		}

		@Override
		public FluidStack getFluidInTank(int i) {
			return tank.getFluidInTank(i);
		}

		@Override
		public int getTankCapacity(int i) {
			return tank.getTankCapacity(i);
		}

		@Override
		public boolean isFluidValid(int i, FluidStack stack) {
			return tank.isFluidValid(i, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return 0;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return tank.drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return tank.drain(maxDrain, action);
		}
	}
}
