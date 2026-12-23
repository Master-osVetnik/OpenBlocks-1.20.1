package openblocks.machine.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

/** Modelo de bloco com partes que aparecem conforme o que há no mundo (openmods:variantmodel). */
public class PartsModel extends BakedModelWrapper<BakedModel> {
	private static final ModelProperty<Integer> PARTS = new ModelProperty<>();

	@FunctionalInterface
	public interface Selector {
		/** Um bit por parte, na ordem da lista. */
		int getParts(BlockAndTintGetter level, BlockPos pos);
	}

	private final List<List<BakedQuad>> parts;
	private final Selector selector;

	public PartsModel(BakedModel base, List<List<BakedQuad>> parts, Selector selector) {
		super(base);
		this.parts = parts;
		this.selector = selector;
	}

	/** Todas as faces de um modelo, sem descarte por bloco vizinho. */
	public static List<BakedQuad> allQuads(BakedModel model) {
		final RandomSource random = RandomSource.create(42);
		final List<BakedQuad> result = new ArrayList<>(model.getQuads(null, null, random, ModelData.EMPTY, null));
		for (Direction side : Direction.values())
			result.addAll(model.getQuads(null, side, random, ModelData.EMPTY, null));
		return result;
	}

	@Override
	public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
		return super.getModelData(level, pos, state, data).derive().with(PARTS, selector.getParts(level, pos)).build();
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
		return ChunkRenderTypeSet.of(RenderType.cutout());
	}

	@Override
	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
		final List<BakedQuad> base = super.getQuads(state, side, random, data, null);
		final Integer mask = data.get(PARTS);
		if (side != null || mask == null || mask == 0) return base;
		final List<BakedQuad> result = new ArrayList<>(base);
		for (int i = 0; i < parts.size(); i++)
			if ((mask & 1 << i) != 0) result.addAll(parts.get(i));
		return result;
	}
}
