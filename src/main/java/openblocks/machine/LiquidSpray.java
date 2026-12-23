package openblocks.machine;

import java.util.function.IntSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/** Ponte para as gotas de líquido, preenchida pelo lado cliente. */
public final class LiquidSpray {
	private LiquidSpray() {}

	@FunctionalInterface
	public interface Spawner {
		void spawn(Level level, FluidStack fluid, double x, double y, double z, float scale, float gravity, Vec3 velocity);
	}

	/** 0 = todas, 1 = reduzidas, 2 = mínimas. */
	public static IntSupplier particleSetting = () -> 2;
	public static Spawner spawner = (level, fluid, x, y, z, scale, gravity, velocity) -> {};

	static void spawn(Level level, FluidStack fluid, double x, double y, double z, float scale, float gravity, Vec3 velocity) {
		spawner.spawn(level, fluid, x, y, z, scale, gravity, velocity);
	}
}
