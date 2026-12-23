package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.paint.GlyphItem;

/** Modelo da letra: a face com a folha "font/ascii" inteira passa a mostrar só o caractere do item. */
public class GlyphModel extends BakedModelWrapper<BakedModel> {
	private static final String FONT = "font/ascii";
	private static final int GRID = 16;

	private final Map<Integer, BakedModel> characters = new ConcurrentHashMap<>();
	private final ItemOverrides overrides = new ItemOverrides() {
		@Override
		public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
			final int index = GlyphItem.getIndex(stack);
			final boolean valid = index >= 0 && index < GlyphItem.CHAR_COUNT && !GlyphItem.isHidden(index);
			return characters.computeIfAbsent(valid? index : GlyphItem.DEFAULT_CHAR, i -> new Letter(originalModel, i));
		}
	};

	public GlyphModel(BakedModel sheet) {
		super(sheet);
	}

	@Override
	public ItemOverrides getOverrides() {
		return overrides;
	}

	private static class Letter extends BakedModelWrapper<BakedModel> {
		private final List<List<BakedQuad>> quads = new ArrayList<>();

		Letter(BakedModel sheet, int index) {
			super(sheet);
			final RandomSource rand = RandomSource.create(42);
			for (int i = 0; i <= 6; i++) {
				final List<BakedQuad> side = new ArrayList<>();
				for (BakedQuad quad : sheet.getQuads(null, i == 6? null : Direction.from3DDataValue(i), rand, ModelData.EMPTY, null))
					side.add(quad.getSprite().contents().name().getPath().equals(FONT)? crop(quad, index) : quad);
				quads.add(side);
			}
		}

		private static BakedQuad crop(BakedQuad quad, int index) {
			final TextureAtlasSprite font = quad.getSprite();
			final int[] data = quad.getVertices().clone();
			for (int v = 0; v < 4; v++) {
				final int uv = v * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
				data[uv] = cell(data[uv], font.getU0(), font.getU1(), index % GRID);
				data[uv + 1] = cell(data[uv + 1], font.getV0(), font.getV1(), index / GRID);
			}
			return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), font, quad.isShade(), quad.hasAmbientOcclusion());
		}

		/** Encolhe a coordenada para uma das 16 casas da folha. */
		private static int cell(int raw, float start, float end, int position) {
			final float inside = (Float.intBitsToFloat(raw) - start) / (end - start);
			return Float.floatToRawIntBits(start + (position + inside) / GRID * (end - start));
		}

		@Override
		public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
			return quads.get(side == null? 6 : side.get3DDataValue());
		}

		@Override
		public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType layer) {
			return getQuads(state, side, rand);
		}

		@Override
		public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
			return List.of(this);
		}

		/** O padrão devolveria o modelo original, com a folha inteira. */
		@Override
		public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
			getTransforms().getTransform(context).apply(leftHand, pose);
			return this;
		}
	}
}
