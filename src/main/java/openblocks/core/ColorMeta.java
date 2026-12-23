package openblocks.core;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/** Cores do OpenModsLib (tons próprios, diferentes dos do Minecraft). */
public enum ColorMeta {
	BLACK("black", 0x1E1B1B, DyeColor.BLACK),
	RED("red", 0xB3312C, DyeColor.RED),
	GREEN("green", 0x3B511A, DyeColor.GREEN),
	BROWN("brown", 0x51301A, DyeColor.BROWN),
	BLUE("blue", 0x253192, DyeColor.BLUE),
	PURPLE("purple", 0x7B2FBE, DyeColor.PURPLE),
	CYAN("cyan", 0x287697, DyeColor.CYAN),
	LIGHT_GRAY("lightGray", 0xABABAB, DyeColor.LIGHT_GRAY),
	GRAY("gray", 0x434343, DyeColor.GRAY),
	PINK("pink", 0xD88198, DyeColor.PINK),
	LIME("lime", 0x41CD34, DyeColor.LIME),
	YELLOW("yellow", 0xDECF2A, DyeColor.YELLOW),
	LIGHT_BLUE("lightBlue", 0x6689D3, DyeColor.LIGHT_BLUE),
	MAGENTA("magenta", 0xC354CD, DyeColor.MAGENTA),
	ORANGE("orange", 0xEB8844, DyeColor.ORANGE),
	WHITE("white", 0xF0F0F0, DyeColor.WHITE);

	public final String unlocalizedName;
	public final int rgb;
	public final DyeColor dye;
	/** Máscara de bits na ordem dos metadados antigos de blocos. */
	public final int bitmask;

	ColorMeta(String name, int rgb, DyeColor dye) {
		this.unlocalizedName = "openblocks.lib.color." + name;
		this.rgb = rgb;
		this.dye = dye;
		this.bitmask = 1 << dye.getId();
	}

	private static final Map<DyeColor, ColorMeta> BY_DYE = new EnumMap<>(DyeColor.class);

	static {
		for (ColorMeta c : values())
			BY_DYE.put(c.dye, c);
	}

	public static ColorMeta of(DyeColor dye) {
		return BY_DYE.get(dye);
	}

	/** Todas as cores cujas tags de corante o item possui (equivale aos nomes dyeXxx do OreDictionary). */
	public static Set<ColorMeta> fromStack(ItemStack stack) {
		final Set<ColorMeta> result = EnumSet.noneOf(ColorMeta.class);
		if (!stack.isEmpty()) for (ColorMeta c : values())
			if (stack.is(c.dye.getTag())) result.add(c);
		return result;
	}

	public static ColorMeta fromName(String name) {
		final String n = name.replace("_", "");
		for (ColorMeta c : values())
			if (c.name().replace("_", "").equalsIgnoreCase(n)) return c;
		return null;
	}
}
