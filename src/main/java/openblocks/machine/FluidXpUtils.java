package openblocks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.core.XpUtils;

/** Conversão entre pontos de experiência e líquidos. */
public final class FluidXpUtils {
	private FluidXpUtils() {}

	public static final int XP_PER_BOTTLE = 8;

	/** mB por ponto de experiência. */
	public record Converter(Fluid fluid, int ratio) {
		public int fluidToXp(int amount) {
			return amount / ratio;
		}

		public int xpToFluid(int xp) {
			return xp * ratio;
		}
	}

	private static List<Converter> converters;

	static void reset() {
		converters = null;
	}

	public static Converter xpJuice() {
		return converters().get(0);
	}

	public static FluidStack xpStack(int amount) {
		return new FluidStack(XpJuice.FLUID.get(), amount);
	}

	private static List<Converter> converters() {
		final List<Converter> cached = converters;
		if (cached != null) return cached;
		final List<Converter> result = new ArrayList<>();
		result.add(new Converter(XpJuice.FLUID.get(), Math.max(1, Config.xpToLiquidRatio)));
		for (String entry : Config.additionalXpFluids) {
			final int split = entry.lastIndexOf(':');
			if (split <= 0) {
				OpenBlocks.LOG.warn("Entrada inválida em additionalXpFluids: {}", entry);
				continue;
			}
			final Fluid fluid = findFluid(entry.substring(0, split));
			if (fluid == null) {
				OpenBlocks.LOG.debug("Líquido não encontrado: {}", entry);
				continue;
			}
			try {
				final int ratio = Integer.parseInt(entry.substring(split + 1).trim());
				if (ratio > 0) result.add(new Converter(fluid, ratio));
				else OpenBlocks.LOG.warn("Valor inválido em additionalXpFluids: {}", entry);
			} catch (NumberFormatException e) {
				OpenBlocks.LOG.warn("Valor inválido em additionalXpFluids: {}", entry);
			}
		}
		return converters = result;
	}

	/** Nomes sem mod vêm da época em que líquidos não tinham namespace; "experience" era o do CoFH Core. */
	private static Fluid findFluid(String name) {
		final List<String> candidates = name.indexOf(':') >= 0? List.of(name) : List.of("minecraft:" + name, "cofh_core:" + name);
		for (String c : candidates) {
			final ResourceLocation id = ResourceLocation.tryParse(c);
			if (id == null || !ForgeRegistries.FLUIDS.containsKey(id)) continue;
			final Fluid fluid = ForgeRegistries.FLUIDS.getValue(id);
			if (fluid != null && fluid != Fluids.EMPTY) return fluid;
		}
		return null;
	}

	public static boolean isAccepted(FluidStack stack) {
		return getConverter(stack).isPresent();
	}

	public static Optional<Converter> getConverter(FluidStack stack) {
		if (stack.isEmpty() || stack.hasTag()) return Optional.empty();
		for (Converter c : converters())
			if (c.fluid == stack.getFluid()) return Optional.of(c);
		return Optional.empty();
	}

	public static int getMaxPossibleFluidForLevel(int level) {
		return getMaxPossibleFluidForXp(XpUtils.getExperienceForLevel(level));
	}

	public static int getMaxPossibleFluidForXp(int xp) {
		int result = 0;
		for (Converter c : converters())
			result = Math.max(result, c.xpToFluid(xp));
		return result;
	}

	/** Para as telas que mostram níveis em vez de mB. */
	public static FluidStack fluidToLevels(FluidStack stack) {
		return getConverter(stack).map(c -> new FluidStack(stack, XpUtils.getLevelForExperience(c.fluidToXp(stack.getAmount())))).orElse(FluidStack.EMPTY);
	}
}
