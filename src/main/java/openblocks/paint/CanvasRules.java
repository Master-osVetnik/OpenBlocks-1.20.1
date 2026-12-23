package openblocks.paint;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import openblocks.Config;
import openblocks.api.IPaintableBlock;
import openblocks.core.ColorMeta;

/** O que o pincel e o estêncil podem fazer com um bloco. */
public final class CanvasRules {
	private CanvasRules() {}

	private static final int SINGLE_COLOR_THRESHOLD = 16;
	/** Blocos que no original tinham a propriedade "color", hoje um id por cor. Os nomes mais longos vêm primeiro. */
	private static final List<String> COLORED = List.of("stained_glass_pane", "stained_glass", "concrete_powder", "concrete", "terracotta", "carpet", "wool", "rotating_elevator", "elevator");

	private static Set<String> blacklist;

	static void reset() {
		blacklist = null;
	}

	public static boolean canReplace(Level level, BlockPos pos) {
		final BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.hasBlockEntity() || state.getBlock() instanceof CanvasBlock || state.getBlock() instanceof LiquidBlock) return false;
		// blocos de duas partes não funcionam bem com a lona
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART)) return false;
		if (blacklist == null) blacklist = Arrays.stream(Config.canvasBlacklist).map(s -> s.indexOf(':') < 0? "minecraft:" + s : s).collect(Collectors.toSet());
		return !blacklist.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
	}

	/** Troca a cor sem criar lona: qualquer cor em {@link IPaintableBlock}, ou a mais próxima nos blocos tingidos. */
	static boolean recolor(Level level, BlockPos pos, int rgb, Direction... sides) {
		final BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof IPaintableBlock paintable) {
			boolean result = false;
			for (Direction d : sides)
				result |= paintable.recolorBlock(level, pos, d, rgb);
			return result;
		}
		final ColorMeta nearest = nearest(rgb);
		final BlockState recolored = nearest == null? null : withColor(state, nearest.dye);
		return recolored != null && recolored != state && level.setBlock(pos, recolored, Block.UPDATE_ALL);
	}

	private static BlockState withColor(BlockState state, DyeColor color) {
		final ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		for (String kind : COLORED) {
			if (!id.getPath().endsWith("_" + kind)) continue;
			final String prefix = id.getPath().substring(0, id.getPath().length() - kind.length() - 1);
			if (DyeColor.byName(prefix, null) == null) continue;
			final Block other = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(id.getNamespace(), color.getName() + "_" + kind)).orElse(null);
			if (other == null) return null;
			BlockState result = other.defaultBlockState();
			for (Property<?> p : state.getProperties())
				if (result.hasProperty(p)) result = copy(state, result, p);
			return result;
		}
		return null;
	}

	private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
		return to.setValue(property, from.getValue(property));
	}

	private static ColorMeta nearest(int rgb) {
		ColorMeta result = null;
		int best = Integer.MAX_VALUE;
		for (ColorMeta c : ColorMeta.values()) {
			final int distance = distance(rgb, c.rgb);
			if (distance < best) {
				best = distance;
				result = c;
			}
		}
		return best < 3 * SINGLE_COLOR_THRESHOLD * SINGLE_COLOR_THRESHOLD? result : null;
	}

	/** Fórmula de http://www.compuphase.com/cmetric.htm */
	private static int distance(int a, int b) {
		final int mean = (a >> 16 & 0xFF) + (b >> 16 & 0xFF) >>> 1;
		final int dr = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
		final int dg = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
		final int db = (a & 0xFF) - (b & 0xFF);
		return Math.abs(((512 + mean) * dr * dr >> 8) + (dg * dg << 2) + ((767 - mean) * db * db >> 8));
	}
}
