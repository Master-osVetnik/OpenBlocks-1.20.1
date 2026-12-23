package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

/** Superfície do líquido no cliente: cada canto usa a média dos tanques que se encontram nele. */
public class TankRenderData {
	/** Deslocamentos dos cantos SE, NE, SO e NO. */
	public static final int[][] CORNERS = { { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };

	private static final float LOWER_CLAMP = 0.05f;
	private static final float UPPER_CLAMP_LIMIT = 0.95f;
	private static final float PHASE_PER_DISTANCE = 0.5f;
	private static final float WAVE_AMPLITUDE = 0.025f;
	private static final float WAVE_FREQUENCY = 0.1f;

	private final float[] cornerLevels = new float[4];
	private int walls;
	private FluidStack fluid = FluidStack.EMPTY;
	private float centerLevel;
	private BlockPos pos = BlockPos.ZERO;

	void update(TankBlockEntity tank) {
		fluid = tank.getTank().getFluid();
		pos = tank.getBlockPos();
		centerLevel = (float)tank.getFluidRatio();
		if (fluid.isEmpty()) return;
		final Level level = tank.getLevel();
		walls = 0;
		for (Direction side : Direction.values())
			if (!isConnected(tank, find(level, pos.relative(side)), side)) walls |= 1 << side.ordinal();
		for (int i = 0; i < 4; i++)
			cornerLevels[i] = cornerLevel(level, CORNERS[i][0], CORNERS[i][1]);
	}

	private static TankBlockEntity find(Level level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TankBlockEntity tank? tank : null;
	}

	private boolean isConnected(TankBlockEntity tank, TankBlockEntity other, Direction side) {
		if (other == null || !fluid.isFluidEqual(other.getTank().getFluid())) return false;
		return switch (side) {
			case UP -> tank.getTank().getSpace() == 0;
			case DOWN -> other.getTank().getSpace() == 0;
			default -> true;
		};
	}

	private float cornerLevel(Level level, int dx, int dz) {
		float sum = 0;
		int count = 0;
		for (int i = 0; i < 4; i++) {
			final TankBlockEntity tank = find(level, pos.offset((i & 1) * dx, 0, (i >> 1) * dz));
			if (tank == null) continue;
			final FluidStack other = tank.getTank().getFluid();
			// um tanque vazio no canto puxa o líquido até o chão
			if (other.isEmpty()) return 0;
			if (!fluid.isFluidEqual(other)) continue;
			sum += other.getAmount();
			count++;
		}
		return count == 0? 0 : clampLevel(sum / count / TankBlockEntity.getTankCapacity());
	}

	public FluidStack getFluid() {
		return fluid;
	}

	public boolean hasWall(Direction side) {
		return (walls & 1 << side.ordinal()) != 0;
	}

	public float getCenter(float time) {
		return renderHeight(time, (pos.getX() + pos.getY() + pos.getZ()) * PHASE_PER_DISTANCE, centerLevel);
	}

	public float getCorner(int corner, float time) {
		final float level = cornerLevels[corner];
		if (level <= 0) return 0;
		final float phase = (pos.getX() + CORNERS[corner][0] / 2f + pos.getY() + pos.getZ() + CORNERS[corner][1] / 2f) * PHASE_PER_DISTANCE;
		return renderHeight(time, phase, level);
	}

	private static float clampLevel(float level) {
		if (level <= LOWER_CLAMP) return LOWER_CLAMP;
		return level >= UPPER_CLAMP_LIMIT? 1 : level;
	}

	private static float renderHeight(float time, float phase, float level) {
		// evita frestas entre tanques cheios no meio de uma coluna
		if (level >= 1) return 1;
		return Mth.clamp(clampLevel(level) + Mth.sin(time * WAVE_FREQUENCY + phase) * WAVE_AMPLITUDE, 0, 1);
	}
}
