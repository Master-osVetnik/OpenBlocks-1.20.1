package openblocks.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Acesso externo a um tanque conforme os lados liberados. */
public class SidedFluids {
	private final IFluidHandler tank;
	private final SideConfig config;
	private final int channel;
	private final boolean canDrain;
	private final boolean canFill;
	private final List<LazyOptional<IFluidHandler>> handlers = new ArrayList<>();

	public SidedFluids(IFluidHandler tank, SideConfig config, int channel, boolean canDrain, boolean canFill) {
		this.tank = tank;
		this.config = config;
		this.channel = channel;
		this.canDrain = canDrain;
		this.canFill = canFill;
		revive();
	}

	public LazyOptional<IFluidHandler> get(Direction side) {
		if (!config.allows(channel, side)) return LazyOptional.empty();
		return handlers.get(side == null? 6 : side.ordinal());
	}

	public void invalidate() {
		handlers.forEach(LazyOptional::invalidate);
	}

	public final void revive() {
		handlers.clear();
		for (Direction side : Direction.values())
			handlers.add(LazyOptional.of(() -> new View(side)));
		handlers.add(LazyOptional.of(() -> tank));
	}

	private class View implements IFluidHandler {
		private final Direction side;

		View(Direction side) {
			this.side = side;
		}

		private boolean on() {
			return config.allows(channel, side);
		}

		@Override
		public int getTanks() {
			return tank.getTanks();
		}

		@Override
		public FluidStack getFluidInTank(int i) {
			return on()? tank.getFluidInTank(i) : FluidStack.EMPTY;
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
			return canFill && on()? tank.fill(resource, action) : 0;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return canDrain && on()? tank.drain(resource, action) : FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return canDrain && on()? tank.drain(maxDrain, action) : FluidStack.EMPTY;
		}
	}
}
