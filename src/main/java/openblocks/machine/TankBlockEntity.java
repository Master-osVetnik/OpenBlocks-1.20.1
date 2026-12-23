package openblocks.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import openblocks.Config;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBTank;
import openblocks.core.XpUtils;

/** Tanque que escorre para o de baixo, equilibra com os lados e age como coluna para quem enche ou esvazia. */
public class TankBlockEntity extends OBBlockEntity {
	private static final int SYNC_THRESHOLD = 8;
	private static final int UPDATE_THRESHOLD = 20;

	private final OBTank tank = new OBTank(getTankCapacity(), f -> true, this::onTankChanged);
	private final IFluidHandler column = new Column();
	private LazyOptional<IFluidHandler> cap = LazyOptional.of(() -> column);

	/** Níveis e paredes do líquido, usados só no cliente. */
	public final TankRenderData renderData = new TankRenderData();

	private boolean forceUpdate = true;
	private boolean needsSync;
	private boolean needsUpdate;
	// espalha o trabalho dos tanques vizinhos em ticks diferentes
	private int ticksSinceLastSync = hashCode() & 7;
	private int ticksSinceLastUpdate = hashCode() & 15;

	public TankBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.TANK_BE.get(), pos, state);
	}

	public static int getTankCapacity() {
		return (int)Mth.clamp((long)FluidType.BUCKET_VOLUME * Config.bucketsPerTank, 1, Integer.MAX_VALUE);
	}

	public OBTank getTank() {
		return tank;
	}

	/** Acesso à coluna de tanques a partir deste. */
	public IFluidHandler getColumn() {
		return column;
	}

	public double getFluidRatio() {
		return (double)tank.getFluidAmount() / tank.getCapacity();
	}

	private void onTankChanged() {
		setChanged();
		needsSync = true;
	}

	/** Um tanque pode se ligar a este: vazio ou com o mesmo líquido. */
	public boolean accepts(FluidStack fluid) {
		return fluid.isEmpty() || tank.isEmpty() || tank.getFluid().isFluidEqual(fluid);
	}

	// ---- item

	public ItemStack toItem() {
		final ItemStack result = new ItemStack(getBlockState().getBlock());
		TankBlockItem.saveTank(result, tank.getFluid());
		return result;
	}

	@Override
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		return new ArrayList<>(List.of(toItem()));
	}

	@Override
	public ItemStack getPickItem(Player player) {
		final ItemStack result = new ItemStack(getBlockState().getBlock());
		if (!tank.isEmpty()) TankBlockItem.saveTank(result, new FluidStack(tank.getFluid(), tank.getCapacity()));
		return result;
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		if (level.isClientSide) return;
		final FluidStack fluid = TankBlockItem.readTank(stack);
		if (!fluid.isEmpty()) tank.setFluid(fluid);
	}

	// ---- interação

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		final ItemStack held = player.getMainHandItem();
		final boolean done = held.isEmpty()? tryDrainXp(player) : tryEmptyItem(player, held);
		return done? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
	}

	private boolean tryDrainXp(Player player) {
		final FluidXpUtils.Converter converter = FluidXpUtils.getConverter(tank.getFluid()).orElse(null);
		if (converter == null) return false;
		final int requiredXp = Mth.ceil(player.getXpNeededForNextLevel() * (1 - player.experienceProgress));
		final FluidStack drained = column.drain(converter.xpToFluid(requiredXp), FluidAction.SIMULATE);
		final int xp = converter.fluidToXp(drained.getAmount());
		if (xp <= 0) return false;
		if (!level.isClientSide) {
			final FluidStack taken = column.drain(converter.xpToFluid(xp), FluidAction.EXECUTE);
			XpUtils.addPlayerXP(player, converter.fluidToXp(taken.getAmount()));
		}
		return true;
	}

	private boolean tryEmptyItem(Player player, ItemStack held) {
		// não usa FluidUtil.tryEmptyContainer porque ele limita a pilha a um item
		final IFluidHandlerItem container = FluidUtil.getFluidHandler(held.copy()).orElse(null);
		if (container == null) return false;
		final FluidStack moved = FluidUtil.tryFluidTransfer(column, container, FluidType.BUCKET_VOLUME, !level.isClientSide);
		if (moved.isEmpty()) return false;
		final SoundEvent sound = moved.getFluid().getFluidType().getSound(moved, SoundActions.BUCKET_EMPTY);
		player.playSound(sound != null? sound : SoundEvents.BUCKET_EMPTY, 1, 1);
		if (!level.isClientSide && !player.getAbilities().instabuild) player.setItemInHand(InteractionHand.MAIN_HAND, container.getContainer());
		return true;
	}

	// ---- fluxo entre tanques

	@Override
	public void onNeighbourChanged(BlockPos from) {
		forceUpdate = true;
	}

	@Override
	public void tick() {
		if (level.isClientSide) {
			renderData.update(this);
			return;
		}
		ticksSinceLastSync++;
		ticksSinceLastUpdate++;
		if (Config.shouldTanksUpdate && forceUpdate) {
			forceUpdate = false;
			if (!tank.isEmpty()) tryFillBottomTank();
			if (!tank.isEmpty()) tryBalanceNeighbours();
		}
		updateLight();
		if (needsSync && ticksSinceLastSync > SYNC_THRESHOLD) {
			needsSync = false;
			ticksSinceLastSync = 0;
			sync();
		}
		if (needsUpdate && ticksSinceLastUpdate > UPDATE_THRESHOLD) {
			needsUpdate = false;
			ticksSinceLastUpdate = 0;
			level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
		}
	}

	private void updateLight() {
		final BlockState state = getBlockState();
		final int light = Config.tanksEmitLight && !tank.isEmpty()? Mth.clamp(tank.getFluid().getFluid().getFluidType().getLightLevel(tank.getFluid()), 0, 15) : 0;
		if (state.getValue(TankBlock.LIGHT) != light) level.setBlock(worldPosition, state.setValue(TankBlock.LIGHT, light), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private TankBlockEntity getTank(Direction side) {
		final BlockPos pos = worldPosition.relative(side);
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TankBlockEntity other && !other.isRemoved()? other : null;
	}

	private void tryFillBottomTank() {
		final TankBlockEntity below = getTank(Direction.DOWN);
		if (below == null) return;
		final int moved = below.internalFill(tank.getFluid().copy(), FluidAction.EXECUTE);
		if (moved > 0) internalDrain(moved, FluidAction.EXECUTE);
	}

	private void tryBalanceNeighbours() {
		final FluidStack contents = tank.getFluid().copy();
		final List<TankBlockEntity> neighbours = new ArrayList<>(4);
		int sum = contents.getAmount();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			final TankBlockEntity n = getTank(side);
			if (n == null || !n.accepts(contents)) continue;
			neighbours.add(n);
			sum += n.tank.getFluidAmount();
		}
		if (neighbours.isEmpty()) return;
		final int suggested = sum / (neighbours.size() + 1);
		if (Math.abs(suggested - contents.getAmount()) < Config.tankFluidUpdateThreshold) return;
		for (TankBlockEntity n : neighbours) {
			final int amount = n.tank.getFluidAmount();
			if (Math.abs(amount - suggested) > 1) {
				n.setAmount(contents, suggested);
				n.forceUpdate = true;
				sum -= suggested;
			} else sum -= amount;
		}
		// o resto da divisão fica aqui, a não ser que passe da capacidade
		for (TankBlockEntity n : neighbours) {
			final int excess = Math.min(sum - tank.getCapacity(), n.tank.getSpace());
			if (excess <= 0) continue;
			n.setAmount(contents, n.tank.getFluidAmount() + excess);
			sum -= excess;
		}
		if (sum != tank.getFluidAmount()) setAmount(contents, sum);
	}

	private void setAmount(FluidStack type, int amount) {
		tank.setFluid(amount > 0? new FluidStack(type, amount) : FluidStack.EMPTY);
		onTankChanged();
		needsUpdate = true;
	}

	private void markContentsUpdated() {
		needsUpdate = true;
		forceUpdate = true;
	}

	private int internalFill(FluidStack resource, FluidAction action) {
		final int amount = tank.fill(resource, action);
		if (amount > 0 && action.execute()) markContentsUpdated();
		return amount;
	}

	private FluidStack internalDrain(int amount, FluidAction action) {
		final FluidStack drained = tank.drain(amount, action);
		if (!drained.isEmpty() && action.execute()) markContentsUpdated();
		return drained;
	}

	private class Column implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int i) {
			return tank.getFluid();
		}

		@Override
		public int getTankCapacity(int i) {
			return tank.getCapacity();
		}

		@Override
		public boolean isFluidValid(int i, FluidStack stack) {
			return true;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty()) return 0;
			int filled = 0;
			TankBlockEntity current = TankBlockEntity.this;
			while (current != null && filled < resource.getAmount() && current.accepts(resource)) {
				filled += current.internalFill(new FluidStack(resource, resource.getAmount() - filled), action);
				current = current.getTank(Direction.UP);
			}
			return filled;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty() || tank.isEmpty() || !tank.getFluid().isFluidEqual(resource)) return FluidStack.EMPTY;
			// esvazia de cima para baixo
			final List<TankBlockEntity> tanks = new ArrayList<>();
			TankBlockEntity current = TankBlockEntity.this;
			while (current != null && !current.tank.isEmpty() && current.tank.getFluid().isFluidEqual(resource)) {
				tanks.add(current);
				current = current.getTank(Direction.UP);
			}
			int drained = 0;
			for (int i = tanks.size() - 1; i >= 0 && drained < resource.getAmount(); i--)
				drained += tanks.get(i).internalDrain(resource.getAmount() - drained, action).getAmount();
			return drained > 0? new FluidStack(resource, drained) : FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			if (maxDrain <= 0 || tank.isEmpty()) return FluidStack.EMPTY;
			return drain(new FluidStack(tank.getFluid(), maxDrain), action);
		}
	}

	// ---- dados

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		tank.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompound("Tank")));
	}

	@Override
	protected void readSync(CompoundTag tag) {
		final FluidStack before = tank.getFluid();
		super.readSync(tag);
		if (!before.isFluidEqual(tank.getFluid())) refreshModel();
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
		return capability == ForgeCapabilities.FLUID_HANDLER? cap.cast() : super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		cap.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		cap = LazyOptional.of(() -> column);
	}
}
