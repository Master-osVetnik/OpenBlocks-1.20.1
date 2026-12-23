package openblocks.paint;

import java.util.Locale;
import net.minecraft.world.item.ItemStack;

/** Desenhos de estêncil: X marca os pixels vazados, por onde a tinta passa. */
public enum StencilPattern {
	CREEPER_FACE(
			"                " +
			"                " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"      XXXX      " +
			"      XXXX      " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XX    XX    " +
			"    XX    XX    " +
			"                " +
			"                "),
	BORDER(
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              " +
			"XX              "),
	STRIPES(
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X " +
			"X X X X X X X X "),
	CORNER(
			"                " +
			"                " +
			"  XXXXXX        " +
			"  XXXXXX        " +
			"  XX            " +
			"  XX            " +
			"  XX            " +
			"  XX            " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                "),
	CORNER2(
			"XXXXXXXX        " +
			"XXXXXXX         " +
			"XXXXXX          " +
			"XXXXX           " +
			"XXXX            " +
			"XXX             " +
			"XX              " +
			"X               " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                "),
	CORNER3(
			"                " +
			" XXXXXXX        " +
			" XXXXXXX        " +
			" XX             " +
			" XX XXXX        " +
			" XX XXXX        " +
			" XX XX          " +
			" XX XX          " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                " +
			"                "),
	HOLE(
			"                " +
			"                " +
			"                " +
			"                " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"    XXXXXXXX    " +
			"                " +
			"                " +
			"                " +
			"                "),
	SPIRAL(
			"                " +
			"XXXXXXXXXXXXXXX " +
			"              X " +
			" XXXXXXXXXXXX X " +
			" X          X X " +
			" X XXXXXXXX X X " +
			" X X      X X X " +
			" X X XXXX X X X " +
			" X X X  X X X X " +
			" X X X    X X X " +
			" X X XXXXXX X X " +
			" X X        X X " +
			" X XXXXXXXXXX X " +
			" X            X " +
			" XXXXXXXXXXXXXX " +
			"                "),
	THICKSTRIPES(
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  " +
			"  XXXX    XXXX  "),
	SPLAT(
			" XX     X    XX " +
			"XXX    XXX   XXX" +
			"XX     XX      X" +
			"    X      XX   " +
			"   XXX    XXX   " +
			"   XXX    X    X" +
			"    XX      XXXX" +
			"              XX" +
			"        X       " +
			"       XX  XX   " +
			" XX   XXX     X " +
			" XXX  XXX     XX" +
			" XXX   X        " +
			"           XX   " +
			"    XX     XXX  " +
			"    XXX     XX  "),
	STORAGE(
			"                " +
			"                " +
			"                " +
			"   XXXXXXXXXX   " +
			"   X        X   " +
			"   X        X   " +
			"   X   XX   X   " +
			"   XXXXXXXXXX   " +
			"   X   XX   X   " +
			"   X        X   " +
			"   X        X   " +
			"   X        X   " +
			"   XXXXXXXXXX   " +
			"                " +
			"                " +
			"                "),
	HEART(
			"                " +
			"                " +
			"   XXX    XXX   " +
			"  X   X  X   X  " +
			" X     XX     X " +
			" X            X " +
			" X            X " +
			" X            X " +
			"  X          X  " +
			"   X        X   " +
			"    X      X    " +
			"     X    X     " +
			"      X  X      " +
			"       XX       " +
			"                " +
			"                "),
	HEART2(
			"                " +
			"                " +
			"                " +
			"   XXX    XXX   " +
			"  XXXXX  XXXXX  " +
			"  XXXXXXXXXXXX  " +
			"  XXXXXXXXXXXX  " +
			"  XXXXXXXXXXXX  " +
			"   XXXXXXXXXX   " +
			"    XXXXXXXX    " +
			"     XXXXXX     " +
			"      XXXX      " +
			"       XX       " +
			"                " +
			"                " +
			"                "),
	MUSIC(
			"                " +
			"                " +
			"       XXXXXX   " +
			"  XXXXXXXXXXX   " +
			"  XXXXXX    X   " +
			"  X         X   " +
			"  X         X   " +
			"  X         X   " +
			"  X         X   " +
			"  X         XX  " +
			"  XX        XXX " +
			"  XXX       XXX " +
			"  XXX        X  " +
			"   X            " +
			"                " +
			"                "),
	BALLOON(
			"                " +
			"      XXXX      " +
			"     XXXXXX     " +
			"    XXXXXXXX    " +
			"   XXXXXXXXXX   " +
			"   XXXXXXXXXX   " +
			"   XXXXXXXXXX   " +
			"   XXXXXXXXXX   " +
			"   XXXXXXXXXX   " +
			"    XXXXXXXX    " +
			"     XXXXXX     " +
			"      XXXX      " +
			"       X        " +
			"      XXX       " +
			"         X      " +
			"          XXX   ");

	public static final int SIZE = 16;
	private static final StencilPattern[] VALUES = values();

	private final boolean[] holes = new boolean[SIZE * SIZE];

	StencilPattern(String format) {
		if (format.length() != holes.length) throw new IllegalArgumentException("Desenho inválido: " + this);
		for (int i = 0; i < holes.length; i++)
			holes[i] = format.charAt(i) != ' ';
	}

	public boolean isHole(int index) {
		return holes[index];
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static StencilPattern byId(String id) {
		for (StencilPattern p : VALUES)
			if (p.id().equals(id)) return p;
		return null;
	}

	public StencilPattern next(int step) {
		return VALUES[Math.floorMod(ordinal() + step, VALUES.length)];
	}

	public ItemStack toStack(int count) {
		return StencilItem.create(this, count);
	}
}
