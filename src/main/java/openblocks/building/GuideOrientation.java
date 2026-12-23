package openblocks.building;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As 12 orientações dos guias (THREE_FOUR_DIRECTIONS do OpenModsLib): para onde apontam o +X e o +Y locais. */
public enum GuideOrientation implements StringRepresentable {
	XP_YP(Direction.EAST, Direction.UP),
	XN_YP(Direction.WEST, Direction.UP),
	ZP_YP(Direction.SOUTH, Direction.UP),
	ZN_YP(Direction.NORTH, Direction.UP),

	YP_XN(Direction.UP, Direction.WEST),
	YN_XN(Direction.DOWN, Direction.WEST),
	ZP_XN(Direction.SOUTH, Direction.WEST),
	ZN_XN(Direction.NORTH, Direction.WEST),

	XP_ZN(Direction.EAST, Direction.NORTH),
	XN_ZN(Direction.WEST, Direction.NORTH),
	YP_ZN(Direction.UP, Direction.NORTH),
	YN_ZN(Direction.DOWN, Direction.NORTH);

	public final Direction x;
	public final Direction y;
	public final Direction z;

	GuideOrientation(Direction x, Direction y) {
		this.x = x;
		this.y = y;
		final int ax = x.getStepX(), ay = x.getStepY(), az = x.getStepZ();
		final int bx = y.getStepX(), by = y.getStepY(), bz = y.getStepZ();
		this.z = Direction.fromDelta(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
	}

	private static GuideOrientation lookup(Direction x, Direction y) {
		for (GuideOrientation o : values())
			if (o.x == x && o.y == y) return o;
		throw new IllegalStateException(x + ":" + y);
	}

	/** Gira em torno do eixo Y local (positivo ou negativo). */
	public GuideOrientation rotateY(boolean positive) {
		return lookup(positive? z : z.getOpposite(), y);
	}

	public static GuideOrientation facing(Direction side) {
		return switch (side.getAxis()) {
			case X -> ZN_XN;
			case Z -> XP_ZN;
			case Y -> XP_YP;
		};
	}

	/** Regra da chave: clicar no topo ou na base gira; clicar em outra face muda o eixo. */
	public GuideOrientation rotateWithTool(Direction axis) {
		if (axis == y) return rotateY(true);
		if (axis == y.getOpposite()) return rotateY(false);
		return facing(axis);
	}

	public BlockPos toWorld(BlockPos p) {
		return new BlockPos(
				x.getStepX() * p.getX() + y.getStepX() * p.getY() + z.getStepX() * p.getZ(),
				x.getStepY() * p.getX() + y.getStepY() * p.getY() + z.getStepY() * p.getZ(),
				x.getStepZ() * p.getX() + y.getStepZ() * p.getY() + z.getStepZ() * p.getZ());
	}

	/** Posição dentro do bloco (0..1), do mundo para o espaço local. */
	public Vec3 toLocal(Vec3 hit) {
		final Vec3 v = hit.subtract(0.5, 0.5, 0.5);
		return new Vec3(dot(v, x) + 0.5, dot(v, y) + 0.5, dot(v, z) + 0.5);
	}

	/** Posição dentro do bloco (0..1), do espaço local para o mundo. */
	public Vec3 toWorld(Vec3 local) {
		final Vec3 v = local.subtract(0.5, 0.5, 0.5);
		return new Vec3(
				x.getStepX() * v.x + y.getStepX() * v.y + z.getStepX() * v.z + 0.5,
				x.getStepY() * v.x + y.getStepY() * v.y + z.getStepY() * v.z + 0.5,
				x.getStepZ() * v.x + y.getStepZ() * v.y + z.getStepZ() * v.z + 0.5);
	}

	public AABB toWorld(AABB box) {
		return new AABB(toWorld(new Vec3(box.minX, box.minY, box.minZ)), toWorld(new Vec3(box.maxX, box.maxY, box.maxZ)));
	}

	private static double dot(Vec3 v, Direction d) {
		return v.x * d.getStepX() + v.y * d.getStepY() + v.z * d.getStepZ();
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
