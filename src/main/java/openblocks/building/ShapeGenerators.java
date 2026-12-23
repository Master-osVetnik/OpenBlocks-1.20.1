package openblocks.building;

import java.util.ArrayList;
import java.util.List;

/** Geradores de formas do OpenModsLib (pacote openmods.shapes e GeometryUtils), sem mudanças de algoritmo. */
public final class ShapeGenerators {
	private ShapeGenerators() {}

	@FunctionalInterface
	public interface Output {
		void setBlock(int x, int y, int z);
	}

	@FunctionalInterface
	public interface Generator {
		void generate(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Output out);
	}

	static void axes(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Output out) {
		for (int x = minX; x <= maxX; x++)
			out.setBlock(x, 0, 0);
		for (int y = minY; y <= maxY; y++)
			out.setBlock(0, y, 0);
		for (int z = minZ; z <= maxZ; z++)
			out.setBlock(0, 0, z);
	}

	static void planes(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Output out) {
		for (int y = minY; y <= maxY; y++) {
			for (int z = minZ; z <= maxZ; z++)
				out.setBlock(0, y, z);
			for (int x = minX; x <= maxX; x++)
				out.setBlock(x, y, 0);
		}
		for (int x = minX; x <= maxX; x++)
			for (int z = minZ; z <= maxZ; z++)
				out.setBlock(x, 0, z);
	}

	/** Só arestas, ou também as paredes. */
	static Generator cuboid(boolean walls) {
		return (minX, minY, minZ, maxX, maxY, maxZ, out) -> {
			for (int x = minX; x <= maxX; x++)
				for (int y = minY; y <= maxY; y++)
					for (int z = minZ; z <= maxZ; z++) {
						int borders = 0;
						if (x == minX || x == maxX) borders++;
						if (y == minY || y == maxY) borders++;
						if (z == minZ || z == maxZ) borders++;
						if (borders >= (walls? 1 : 2)) out.setBlock(x, y, z);
						else if (borders == 0 && z < maxZ - 1) z = maxZ - 1;
					}
		};
	}

	static void cylinder(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Output out) {
		final Output column = (x, ignored, z) -> {
			for (int y = minY; y <= maxY; y++)
				out.setBlock(x, y, z);
		};
		ellipse(minX, minZ, maxX, maxZ, column);
	}

	/** Esfera inteira ou só a metade sul (a "cúpula" do original). */
	static Generator sphere(boolean southOnly) {
		return (minX, minY, minZ, maxX, maxY, maxZ, out) -> {
			final Output centered = centered((minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2, out);
			final int dx = maxX - minX, dy = maxY - minY, dz = maxZ - minZ;
			final Output skipping = skipMiddle((dx & 1) != 0, (dy & 1) != 0, (dz & 1) != 0, centered);
			ellipsoid(dx / 2 + (dx & 1), dy / 2 + (dy & 1), dz / 2 + (dz & 1), southOnly, skipping);
		};
	}

	private static Output centered(int cx, int cy, int cz, Output out) {
		return (x, y, z) -> out.setBlock(cx + x, cy + y, cz + z);
	}

	/** Eixos de tamanho par não têm bloco central: corta-se o meio da forma. */
	private static Output skipMiddle(boolean sx, boolean sy, boolean sz, Output out) {
		return (x, y, z) -> {
			if (sx && x == 0 || sy && y == 0 || sz && z == 0) return;
			out.setBlock(sx && x < 0? x + 1 : x, sy && y < 0? y + 1 : y, sz && z < 0? z + 1 : z);
		};
	}

	private static double sq(double a, double b, double c) {
		return a * a + b * b + c * c;
	}

	private static void ellipsoid(int radiusX, int radiusY, int radiusZ, boolean southOnly, Output out) {
		final double invX = 1.0 / (radiusX + 0.5);
		final double invY = 1.0 / (radiusY + 0.5);
		final double invZ = 1.0 / (radiusZ + 0.5);
		double nextXn = 0;
		forX: for (int x = 0; x <= radiusX; ++x) {
			final double xn = nextXn;
			nextXn += invX;
			double nextYn = 0;
			forY: for (int y = 0; y <= radiusY; ++y) {
				final double yn = nextYn;
				nextYn += invY;
				double nextZn = 0;
				for (int z = 0; z <= radiusZ; ++z) {
					final double zn = nextZn;
					nextZn += invZ;
					if (sq(xn, yn, zn) > 1) {
						if (z == 0) {
							if (y == 0) break forX;
							break forY;
						}
						break;
					}
					if (sq(nextXn, yn, zn) <= 1 && sq(xn, nextYn, zn) <= 1 && sq(xn, yn, nextZn) <= 1) continue;
					for (int sx = -1; sx <= 1; sx += 2)
						for (int sy = -1; sy <= 1; sy += 2)
							for (int sz = southOnly? 1 : -1; sz <= 1; sz += 2)
								out.setBlock(x * sx, y * sy, z * sz);
				}
			}
		}
	}

	private static void ellipse(int minX, int minZ, int maxX, int maxZ, Output out) {
		final int dx = maxX - minX, dz = maxZ - minZ;
		final Output target = skipMiddle((dx & 1) != 0, false, (dz & 1) != 0, centered((minX + maxX) / 2, 0, (minZ + maxZ) / 2, out));
		final int radiusX = dx / 2 + (dx & 1);
		final int radiusZ = dz / 2 + (dz & 1);
		final double invX = 1.0 / (radiusX + 0.5);
		final double invZ = 1.0 / (radiusZ + 0.5);
		double nextXn = 0;
		forX: for (int x = 0; x <= radiusX; ++x) {
			final double xn = nextXn;
			nextXn += invX;
			double nextZn = 0;
			for (int z = 0; z <= radiusZ; ++z) {
				final double zn = nextZn;
				nextZn += invZ;
				if (sq(xn, 0, zn) > 1) {
					if (z == 0) break forX;
					break;
				}
				if (sq(nextXn, 0, zn) <= 1 && sq(xn, 0, nextZn) <= 1) continue;
				for (int sx = -1; sx <= 1; sx += 2)
					for (int sz = -1; sz <= 1; sz += 2)
						target.setBlock(x * sx, 0, z * sz);
			}
		}
	}

	/** Prisma de base regular, com a mesma simetria forçada do original. */
	static Generator equilateral(int sides) {
		final int fold = sides % 4 == 0? 8 : sides % 2 == 0? 4 : 2;
		final double limit = 2 * Math.PI / fold;
		final List<double[]> angles = new ArrayList<>();
		for (int i = 0; i < sides; i++) {
			final double d = 2 * Math.PI * i / sides;
			if (d > limit) break;
			angles.add(new double[] { Math.cos(d), Math.sin(d) });
		}
		return (minX, minY, minZ, maxX, maxY, maxZ, out) -> {
			final Output column = (x, ignored, z) -> {
				for (int y = minY; y <= maxY; y++)
					out.setBlock(x, y, z);
			};
			final Output mirrored = mirrored(fold, column);
			final double middleX = (maxX + minX) / 2.0;
			final double radiusX = (maxX - minX) / 2.0;
			final double middleZ = (maxZ + minZ) / 2.0;
			final double radiusZ = (maxZ - minZ) / 2.0;
			int prevX = 0, prevZ = 0;
			for (int i = 0; i < angles.size(); i++) {
				final int x = (int)Math.round(middleX + radiusX * angles.get(i)[0]);
				final int z = (int)Math.round(middleZ + radiusZ * angles.get(i)[1]);
				if (i > 0) line2D(prevX, prevZ, x, z, mirrored);
				prevX = x;
				prevZ = z;
			}
			switch (fold) {
				case 8 -> line2D(prevX, prevZ, prevZ, prevX, mirrored);
				case 4 -> line2D(prevX, prevZ, -prevX, prevZ, mirrored);
				default -> line2D(prevX, prevZ, prevX, -prevZ, mirrored);
			}
		};
	}

	private static Output mirrored(int fold, Output out) {
		return switch (fold) {
			case 8 -> (x, y, z) -> {
				if (x < z) return;
				for (int s = -1; s <= 1; s += 2)
					for (int t = -1; t <= 1; t += 2) {
						out.setBlock(s * x, y, t * z);
						out.setBlock(s * z, y, t * x);
					}
			};
			case 4 -> (x, y, z) -> {
				if (x < 0 || z < 0) return;
				for (int s = -1; s <= 1; s += 2)
					for (int t = -1; t <= 1; t += 2)
						out.setBlock(s * x, y, t * z);
			};
			default -> (x, y, z) -> {
				if (z < 0) return;
				out.setBlock(x, y, z);
				out.setBlock(x, y, -z);
			};
		};
	}

	private static void line2D(int x0, int z0, int x1, int z1, Output out) {
		final int dx = Math.abs(x1 - x0);
		final int sx = x0 < x1? 1 : -1;
		final int dy = -Math.abs(z1 - z0);
		final int sy = z0 < z1? 1 : -1;
		int err = dx + dy;
		while (true) {
			out.setBlock(x0, 0, z0);
			if (x0 == x1 && z0 == z1) break;
			final int e2 = 2 * err;
			if (e2 >= dy) {
				err += dy;
				x0 += sx;
			}
			if (e2 <= dx) {
				err += dx;
				z0 += sy;
			}
		}
	}

	/** Linha 3D passando pelos blocos entre os dois pontos, inclusive. */
	public static void line3D(int x, int y, int z, int endX, int endY, int endZ, Output out) {
		final int dx = endX - x, dy = endY - y, dz = endZ - z;
		final int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
		for (int i = 0; i <= steps; i++) {
			final double t = steps == 0? 0 : (double)i / steps;
			out.setBlock((int)Math.round(x + dx * t), (int)Math.round(y + dy * t), (int)Math.round(z + dz * t));
		}
	}
}
