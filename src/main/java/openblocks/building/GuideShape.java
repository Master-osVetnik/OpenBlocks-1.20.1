package openblocks.building;

import net.minecraft.network.chat.Component;
import openblocks.building.ShapeGenerators.Generator;

/** Formas dos guias, na ordem do original (o índice é salvo no item). */
public enum GuideShape {
	SPHERE("sphere", ShapeGenerators.sphere(false)),
	CYLINDER("cylinder", ShapeGenerators::cylinder),
	CUBOID("cuboid", ShapeGenerators.cuboid(false)),
	FULL_CUBOID("full_cuboid", ShapeGenerators.cuboid(true)),
	DOME("dome", ShapeGenerators.sphere(true)),
	TRIANGLE("triangle", ShapeGenerators.equilateral(3)),
	PENTAGON("pentagon", ShapeGenerators.equilateral(5)),
	HEXAGON("hexagon", ShapeGenerators.equilateral(6)),
	OCTAGON("octagon", ShapeGenerators.equilateral(8)),
	AXES("axes", ShapeGenerators::axes),
	PLANES("planes", ShapeGenerators::planes);

	private static final GuideShape[] VALUES = values();

	private final String key;
	public final Generator generator;

	GuideShape(String name, Generator generator) {
		this.key = "openblocks.misc.shape." + name;
		this.generator = generator;
	}

	public Component displayName() {
		return Component.translatable(key);
	}

	public GuideShape shift(int delta) {
		return VALUES[Math.floorMod(ordinal() + delta, VALUES.length)];
	}

	/** Forma pelo índice, ou null se inválido. */
	public static GuideShape byIndex(int index) {
		return index >= 0 && index < VALUES.length? VALUES[index] : null;
	}
}
