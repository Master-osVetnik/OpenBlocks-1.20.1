package openblocks.paint.client;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.OBRegistry;
import openblocks.paint.CanvasBlockEntity;
import openblocks.paint.CanvasBlockEntity.Look;
import openblocks.paint.CanvasBlockEntity.SidePaint;
import openblocks.paint.CanvasSide;
import openblocks.paint.StencilPattern;
import org.joml.Vector3f;

/**
 * Modelo da lona: as faces do bloco imitado, recortadas nas divisas da tinta. A cor vai no índice de tinta do quad, que
 * o jogo, o Embeddium e os shaders já sabem aplicar; assim não há texturas criadas durante o jogo.
 */
public class CanvasModel extends BakedModelWrapper<BakedModel> {
	/** Índices de tinta com este bit são a própria cor. */
	private static final int COLOR_FLAG = 0x1000000;
	private static final int SIZE = StencilPattern.SIZE;
	private static final int STRIDE = IQuadTransformer.STRIDE;
	private static final double COVER_DELTA = 0.01;
	private static final ChunkRenderTypeSet COVER_LAYER = ChunkRenderTypeSet.of(RenderType.cutout());

	private record PaintedQuad(BakedQuad quad, SidePaint paint) {}

	private final Cache<PaintedQuad, List<BakedQuad>> cache = CacheBuilder.newBuilder().maximumSize(16384).expireAfterAccess(5, TimeUnit.MINUTES).build();
	private final Map<BlockState, AABB> bounds = new ConcurrentHashMap<>();
	private TextureAtlasSprite paintSprite;

	public CanvasModel(BakedModel plain) {
		super(plain);
	}

	/** Cor embutida no índice, ou -1 se o índice for do bloco imitado. */
	static int colorOf(int tintIndex) {
		return tintIndex >= COLOR_FLAG? tintIndex & 0xFFFFFF : -1;
	}

	private static TextureAtlasSprite sprite(String path) {
		return Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(OBRegistry.id(path));
	}

	// ---- bloco imitado

	private static BlockState innerState(Look look, BlockState canvas) {
		return hasOwnModel(look)? look.painted() : canvas;
	}

	private static boolean hasOwnModel(Look look) {
		return look != null && !look.painted().isAir() && look.painted().getRenderShape() == RenderShape.MODEL;
	}

	private BakedModel innerModel(Look look) {
		return hasOwnModel(look)? Minecraft.getInstance().getBlockRenderer().getBlockModel(look.painted()) : originalModel;
	}

	@Override
	public TextureAtlasSprite getParticleIcon(ModelData data) {
		return innerModel(data.get(CanvasBlockEntity.LOOK)).getParticleIcon(ModelData.EMPTY);
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
		final Look look = data.get(CanvasBlockEntity.LOOK);
		final ChunkRenderTypeSet inner = innerModel(look).getRenderTypes(innerState(look, state), rand, ModelData.EMPTY);
		return look == null || look.covers().isEmpty()? inner : ChunkRenderTypeSet.union(inner, COVER_LAYER);
	}

	@Override
	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
		return getQuads(state, side, rand, ModelData.EMPTY, null);
	}

	@Override
	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType layer) {
		final Look look = data.get(CanvasBlockEntity.LOOK);
		final BakedModel model = innerModel(look);
		if (look == null || state == null) return model.getQuads(state, side, rand, ModelData.EMPTY, layer);
		final BlockState inner = innerState(look, state);
		// a escolha entre variantes sorteadas não pode mudar por causa da consulta das camadas
		final long seed = rand.nextLong();
		rand.setSeed(seed);
		final boolean inLayer = layer == null || model.getRenderTypes(inner, rand, ModelData.EMPTY).contains(layer);
		rand.setSeed(seed);
		final List<BakedQuad> plain = inLayer? model.getQuads(inner, side, rand, ModelData.EMPTY, layer) : List.of();
		final boolean withCovers = side == null && !look.covers().isEmpty() && (layer == null || COVER_LAYER.contains(layer));
		if (look.paint().isEmpty() && !withCovers) return plain;
		final List<BakedQuad> result = new ArrayList<>(plain.size() + 4);
		for (BakedQuad quad : plain) {
			final SidePaint paint = classify(quad, look.paint());
			if (paint == null) result.add(quad);
			else result.addAll(paint(quad, paint));
		}
		if (withCovers) {
			final AABB box = bounds.computeIfAbsent(inner, s -> findBounds(model, s)).inflate(COVER_DELTA);
			look.covers().forEach((d, pattern) -> addCover(result, d, box, pattern));
		}
		return result;
	}

	private static AABB findBounds(BakedModel model, BlockState state) {
		final Vector3f min = new Vector3f(Float.MAX_VALUE);
		final Vector3f max = new Vector3f(-Float.MAX_VALUE);
		final RandomSource rand = RandomSource.create(42);
		for (int i = 0; i <= 6; i++)
			for (BakedQuad quad : model.getQuads(state, i == 6? null : Direction.from3DDataValue(i), rand, ModelData.EMPTY, null))
				for (int v = 0; v < 4; v++) {
					final Vector3f p = position(quad.getVertices(), v);
					min.min(p);
					max.max(p);
				}
		return min.x > max.x? new AABB(0, 0, 0, 1, 1, 1) : new AABB(min.x, min.y, min.z, max.x, max.y, max.z);
	}

	// ---- tinta

	private static Vector3f position(int[] data, int vertex) {
		final int i = vertex * STRIDE + IQuadTransformer.POSITION;
		return new Vector3f(Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]), Float.intBitsToFloat(data[i + 2]));
	}

	/** Face pintada mais recentemente para a qual o quad está virado. */
	private static SidePaint classify(BakedQuad quad, List<SidePaint> paint) {
		final int[] data = quad.getVertices();
		final Vector3f normal = position(data, 0).sub(position(data, 2)).cross(position(data, 1).sub(position(data, 3)));
		if (normal.lengthSquared() < 1e-12F) return null;
		normal.normalize();
		for (SidePaint p : paint)
			if (normal.dot(p.side.getStepX(), p.side.getStepY(), p.side.getStepZ()) > 1e-3F) return p;
		return null;
	}

	/** Um vértice do quad durante o recorte: dados originais e posição na folha de 16x16 pixels da face. */
	private record Vertex(int[] data, float column, float row) {
		static Vertex of(int[] quad, int index, Direction side) {
			final Vector3f p = position(quad, index);
			final float u = switch (side) {
				case NORTH -> 1 - p.x;
				case EAST -> 1 - p.z;
				case WEST -> p.z;
				default -> p.x;
			};
			final float v = switch (side) {
				case UP -> p.z;
				case DOWN -> 1 - p.z;
				default -> 1 - p.y;
			};
			return new Vertex(Arrays.copyOfRange(quad, index * STRIDE, (index + 1) * STRIDE), u * SIZE, v * SIZE);
		}

		Vertex lerp(Vertex to, float amount) {
			final int[] mixed = data.clone();
			for (int i = 0; i < 3; i++)
				mix(mixed, to, IQuadTransformer.POSITION + i, amount);
			for (int i = 0; i < 2; i++)
				mix(mixed, to, IQuadTransformer.UV0 + i, amount);
			return new Vertex(mixed, Mth.lerp(amount, column, to.column), Mth.lerp(amount, row, to.row));
		}

		private void mix(int[] result, Vertex to, int index, float amount) {
			result[index] = Float.floatToRawIntBits(Mth.lerp(amount, Float.intBitsToFloat(data[index]), Float.intBitsToFloat(to.data[index])));
		}

		float along(boolean columns) {
			return columns? column : row;
		}
	}

	private List<BakedQuad> paint(BakedQuad quad, SidePaint paint) {
		final PaintedQuad key = new PaintedQuad(quad, paint);
		List<BakedQuad> result = cache.getIfPresent(key);
		if (result == null) {
			result = List.copyOf(split(quad, paint));
			cache.put(key, result);
		}
		return result;
	}

	/** Linhas (ou colunas) em que alguma cor muda, incluindo as bordas. */
	private static int[] cuts(int[] pixels, boolean columns) {
		final int[] result = new int[SIZE + 1];
		int count = 1;
		for (int i = 1; i < SIZE; i++)
			for (int j = 0; j < SIZE; j++)
				if (columns? pixels[j * SIZE + i] != pixels[j * SIZE + i - 1] : pixels[i * SIZE + j] != pixels[(i - 1) * SIZE + j]) {
					result[count++] = i;
					break;
				}
		result[count++] = SIZE;
		return Arrays.copyOf(result, count);
	}

	/** Grade regular nas divisas: os pedaços se encostam vértice com vértice e não deixam frestas. */
	private List<BakedQuad> split(BakedQuad quad, SidePaint paint) {
		final List<Vertex> corners = new ArrayList<>(4);
		for (int i = 0; i < 4; i++)
			corners.add(Vertex.of(quad.getVertices(), i, paint.side));
		final int[] columns = cuts(paint.pixels, true);
		final int[] rows = cuts(paint.pixels, false);
		final List<BakedQuad> result = new ArrayList<>();
		for (int r = 0; r + 1 < rows.length; r++) {
			final List<Vertex> strip = band(corners, false, rows[r], rows[r + 1]);
			if (strip.isEmpty()) continue;
			for (int c = 0; c + 1 < columns.length; c++) {
				final List<Vertex> piece = band(strip, true, columns[c], columns[c + 1]);
				if (!piece.isEmpty()) emit(result, quad, corners, piece, paint.pixels[rows[r] * SIZE + columns[c]]);
			}
		}
		return result;
	}

	/** Recorta o polígono convexo entre duas linhas; as bordas da face não cortam, pois há modelos maiores que o bloco. */
	private static List<Vertex> band(List<Vertex> polygon, boolean columns, int from, int to) {
		List<Vertex> result = polygon;
		if (from > 0) result = clip(result, columns, from, 1);
		if (to < SIZE) result = clip(result, columns, to, -1);
		return result;
	}

	private static List<Vertex> clip(List<Vertex> polygon, boolean columns, float limit, int sign) {
		final List<Vertex> result = new ArrayList<>(polygon.size() + 1);
		boolean inside = false;
		for (int i = 0; i < polygon.size(); i++) {
			final Vertex a = polygon.get(i);
			final Vertex b = polygon.get((i + 1) % polygon.size());
			final float da = (a.along(columns) - limit) * sign;
			final float db = (b.along(columns) - limit) * sign;
			if (da >= -1e-4F) result.add(a);
			if (da > 1e-4F) inside = true;
			if (da > 1e-4F && db < -1e-4F || da < -1e-4F && db > 1e-4F) result.add(a.lerp(b, da / (da - db)));
		}
		return inside && result.size() >= 3? result : List.of();
	}

	private void emit(List<BakedQuad> output, BakedQuad original, List<Vertex> corners, List<Vertex> piece, int color) {
		if (piece.size() == 4) {
			output.add(build(original, align(corners, piece), color));
			return;
		}
		for (int i = 1; i + 1 < piece.size(); i += 2)
			output.add(build(original, List.of(piece.get(0), piece.get(i), piece.get(i + 1), piece.get(Math.min(i + 2, piece.size() - 1))), color));
	}

	/** A iluminação suave supõe que cada vértice esteja no mesmo canto que tinha no quad original. */
	private static List<Vertex> align(List<Vertex> corners, List<Vertex> piece) {
		int best = 0;
		float bestScore = -Float.MAX_VALUE;
		final float middleColumn = (float)corners.stream().mapToDouble(Vertex::column).average().orElse(0);
		final float middleRow = (float)corners.stream().mapToDouble(Vertex::row).average().orElse(0);
		for (int shift = 0; shift < 4; shift++) {
			float score = 0;
			for (int i = 0; i < 4; i++) {
				final Vertex p = piece.get((i + shift) % 4);
				score += (corners.get(i).column - middleColumn) * p.column + (corners.get(i).row - middleRow) * p.row;
			}
			if (score > bestScore) {
				bestScore = score;
				best = shift;
			}
		}
		final List<Vertex> result = new ArrayList<>(4);
		for (int i = 0; i < 4; i++)
			result.add(piece.get((i + best) % 4));
		return result;
	}

	private BakedQuad build(BakedQuad original, List<Vertex> vertices, int color) {
		final int[] data = new int[STRIDE * 4];
		if (paintSprite == null) paintSprite = sprite("block/canvas_paint");
		for (int i = 0; i < 4; i++) {
			final Vertex v = vertices.get(i);
			System.arraycopy(v.data, 0, data, i * STRIDE, STRIDE);
			if (color != 0) {
				data[i * STRIDE + IQuadTransformer.UV0] = Float.floatToRawIntBits(paintSprite.getU(Mth.clamp(v.column, 0.5F, SIZE - 0.5F)));
				data[i * STRIDE + IQuadTransformer.UV0 + 1] = Float.floatToRawIntBits(paintSprite.getV(Mth.clamp(v.row, 0.5F, SIZE - 0.5F)));
			}
		}
		if (color == 0) return new BakedQuad(data, original.getTintIndex(), original.getDirection(), original.getSprite(), original.isShade(), original.hasAmbientOcclusion());
		return new BakedQuad(data, COLOR_FLAG | color & 0xFFFFFF, original.getDirection(), paintSprite, original.isShade(), original.hasAmbientOcclusion());
	}

	// ---- estêncil encaixado

	private static void addCover(List<BakedQuad> output, Direction side, AABB box, CanvasSide.Pattern pattern) {
		// canto superior esquerdo da face e os sentidos "para a direita" e "para baixo"
		final Vector3f origin = switch (side) {
			case NORTH -> new Vector3f(1, 1, (float)box.minZ);
			case SOUTH -> new Vector3f(0, 1, (float)box.maxZ);
			case EAST -> new Vector3f((float)box.maxX, 1, 1);
			case WEST -> new Vector3f((float)box.minX, 1, 0);
			case UP -> new Vector3f(0, (float)box.maxY, 0);
			case DOWN -> new Vector3f(0, (float)box.minY, 1);
		};
		final Vector3f right = switch (side) {
			case NORTH -> new Vector3f(-1, 0, 0);
			case EAST -> new Vector3f(0, 0, -1);
			case WEST -> new Vector3f(0, 0, 1);
			default -> new Vector3f(1, 0, 0);
		};
		final Vector3f down = switch (side) {
			case UP -> new Vector3f(0, 0, 1);
			case DOWN -> new Vector3f(0, 0, -1);
			default -> new Vector3f(0, -1, 0);
		};
		final TextureAtlasSprite sprite = sprite("item/stencil/" + pattern.stencil().id());
		output.add(coverQuad(origin, right, down, side, sprite, pattern.rotation(), false));
		output.add(coverQuad(origin, right, down, side.getOpposite(), sprite, pattern.rotation(), true));
	}

	private static BakedQuad coverQuad(Vector3f origin, Vector3f right, Vector3f down, Direction side, TextureAtlasSprite sprite, int rotation, boolean back) {
		final int[] data = new int[STRIDE * 4];
		for (int i = 0; i < 4; i++) {
			final int corner = back? 3 - i : i;
			final int texture = corner + rotation & 3;
			final Vector3f p = new Vector3f(origin);
			if (corner >= 2) p.add(right);
			if (corner == 1 || corner == 2) p.add(down);
			final int o = i * STRIDE;
			data[o + IQuadTransformer.POSITION] = Float.floatToRawIntBits(p.x);
			data[o + IQuadTransformer.POSITION + 1] = Float.floatToRawIntBits(p.y);
			data[o + IQuadTransformer.POSITION + 2] = Float.floatToRawIntBits(p.z);
			data[o + IQuadTransformer.COLOR] = -1;
			data[o + IQuadTransformer.UV0] = Float.floatToRawIntBits(sprite.getU(texture >= 2? 16 : 0));
			data[o + IQuadTransformer.UV0 + 1] = Float.floatToRawIntBits(sprite.getV(texture == 1 || texture == 2? 16 : 0));
			data[o + IQuadTransformer.NORMAL] = (side.getStepX() * 127 & 0xFF) | (side.getStepY() * 127 & 0xFF) << 8 | (side.getStepZ() * 127 & 0xFF) << 16;
		}
		return new BakedQuad(data, -1, side, sprite, true);
	}
}
