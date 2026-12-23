package openblocks.core;

import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gira formas do mesmo jeito que os blockstates giram os modelos. */
public final class ShapeUtils {
	private ShapeUtils() {}

	private static VoxelShape map(VoxelShape shape, UnaryOperator<AABB> op) {
		VoxelShape result = Shapes.empty();
		for (AABB box : shape.toAabbs())
			result = Shapes.joinUnoptimized(result, Shapes.create(op.apply(box)), BooleanOp.OR);
		return result.optimize();
	}

	/** Leva o topo do modelo para o norte. */
	private static AABB topToNorth(AABB b) {
		return new AABB(b.minX, b.minZ, 1 - b.maxY, b.maxX, b.maxZ, 1 - b.minY);
	}

	/** Norte vira leste. */
	private static AABB clockwise(AABB b) {
		return new AABB(1 - b.maxZ, b.minY, b.minX, 1 - b.minZ, b.maxY, b.maxX);
	}

	/** Forma definida com a frente para o norte. */
	public static VoxelShape horizontal(VoxelShape shape, Direction front) {
		final int turns = (front.get2DDataValue() + 2) % 4;
		for (int i = 0; i < turns; i++)
			shape = map(shape, ShapeUtils::clockwise);
		return shape;
	}

	/** Forma definida com o topo para cima. */
	public static VoxelShape sixWay(VoxelShape shape, Direction top) {
		if (top == Direction.UP) return shape;
		if (top == Direction.DOWN) return map(shape, b -> new AABB(b.minX, 1 - b.maxY, 1 - b.maxZ, b.maxX, 1 - b.minY, 1 - b.minZ));
		return horizontal(map(shape, ShapeUtils::topToNorth), top);
	}

	/** Uma forma por direção, no índice de {@link Direction#ordinal()}. */
	public static VoxelShape[] sixWay(VoxelShape shape) {
		final VoxelShape[] result = new VoxelShape[6];
		for (Direction d : Direction.values())
			result[d.ordinal()] = sixWay(shape, d);
		return result;
	}

	public static VoxelShape[] horizontal(VoxelShape shape) {
		final VoxelShape[] result = new VoxelShape[6];
		for (Direction d : Direction.values())
			result[d.ordinal()] = d.getAxis() == Direction.Axis.Y? shape : horizontal(shape, d);
		return result;
	}
}
