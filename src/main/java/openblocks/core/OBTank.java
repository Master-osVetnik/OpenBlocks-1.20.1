package openblocks.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/** Tanque que troca líquido com os vizinhos (GenericTank do OpenModsLib). */
public class OBTank extends FluidTank {
	private final Runnable onChange;

	public OBTank(int capacity, Predicate<FluidStack> filter, Runnable onChange) {
		super(capacity, filter);
		this.onChange = onChange;
	}

	@Override
	protected void onContentsChanged() {
		if (onChange != null) onChange.run();
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		// acima da capacidade (configuração reduzida), a conta do FluidTank daria negativa e perderia líquido
		return isEmpty() || getSpace() > 0? super.fill(resource, action) : 0;
	}

	public static IFluidHandler handlerAt(Level level, BlockPos pos, Direction side) {
		if (!level.isLoaded(pos)) return null;
		final BlockEntity be = level.getBlockEntity(pos);
		return be == null? null : be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
	}

	private static List<Direction> shuffled(Collection<Direction> sides) {
		final List<Direction> result = new ArrayList<>(sides);
		Collections.shuffle(result);
		return result;
	}

	public void distributeToSides(int amount, Level level, BlockPos pos, Collection<Direction> sides) {
		for (Direction side : shuffled(sides)) {
			if (amount <= 0 || isEmpty()) return;
			final IFluidHandler target = handlerAt(level, pos.relative(side), side.getOpposite());
			if (target == null) continue;
			final FluidStack offer = drain(amount, FluidAction.SIMULATE);
			if (offer.isEmpty()) return;
			final int filled = target.fill(offer.copy(), FluidAction.EXECUTE);
			if (filled > 0) {
				drain(filled, FluidAction.EXECUTE);
				amount -= filled;
			}
		}
	}

	public void fillFromSides(int maxAmount, Level level, BlockPos pos, Collection<Direction> sides) {
		int toDrain = Math.min(maxAmount, getSpace());
		for (Direction side : shuffled(sides)) {
			if (toDrain <= 0) return;
			toDrain -= fillFromSide(toDrain, level, pos, side);
		}
	}

	public int fillFromSide(int maxAmount, Level level, BlockPos pos, Direction side) {
		final int max = Math.min(maxAmount, getSpace());
		if (max <= 0) return 0;
		final IFluidHandler source = handlerAt(level, pos.relative(side), side.getOpposite());
		if (source == null) return 0;
		// com líquido no tanque, pede exatamente aquele tipo
		final FluidStack offer = isEmpty()? source.drain(max, FluidAction.SIMULATE) : source.drain(new FluidStack(fluid, max), FluidAction.SIMULATE);
		if (offer.isEmpty() || !isFluidValid(offer)) return 0;
		final int accepted = fill(offer, FluidAction.SIMULATE);
		if (accepted <= 0) return 0;
		final FluidStack drained = source.drain(new FluidStack(offer, accepted), FluidAction.EXECUTE);
		return drained.isEmpty()? 0 : fill(drained, FluidAction.EXECUTE);
	}
}
