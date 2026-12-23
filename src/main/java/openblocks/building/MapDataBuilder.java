package openblocks.building;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import openblocks.core.BlockUtils;

/** Preenche um mapa de relevo chunk por chunk (MapDataBuilder do original). */
public class MapDataBuilder {
	private final int mapId;
	private final HeightMapData data;

	private MapDataBuilder(int mapId, HeightMapData data) {
		this.mapId = mapId;
		this.data = data;
	}

	/** Continua um mapa existente; null se ele sumiu ou nunca foi iniciado. */
	public static MapDataBuilder resume(ServerLevel level, int mapId) {
		final HeightMapData data = HeightMaps.getServer(level, mapId);
		return data == null || data.layers.length < 2? null : new MapDataBuilder(mapId, data);
	}

	/** Recentra o mapa e prepara as camadas; o que já estava desenhado é substituído aos poucos. */
	public static MapDataBuilder start(ServerLevel level, int mapId, int x, int z) {
		final HeightMapData data = HeightMaps.getServer(level, mapId);
		if (data == null) return null;
		data.centerX = x >> 4 << 4;
		data.centerZ = z >> 4 << 4;
		data.dimension = level.dimension().location();
		if (data.layers.length != 2) data.layers = new HeightMapData.Layer[] { new HeightMapData.Layer(), new HeightMapData.Layer() };
		data.layers[HeightMapData.LAYER_TERRAIN].alpha = 255;
		data.layers[HeightMapData.LAYER_LIQUIDS].alpha = 128;
		HeightMaps.markUpdated(mapId, data);
		return new MapDataBuilder(mapId, data);
	}

	/** Chunks por lado. */
	public int size() {
		return 4 << data.scale;
	}

	public class ChunkJob {
		final ChunkPos chunk;
		final int mapMinX;
		final int mapMinY;
		final int bit;

		private ChunkJob(ChunkPos chunk, int mapMinX, int mapMinY, int bit) {
			this.chunk = chunk;
			this.mapMinX = mapMinX;
			this.mapMinY = mapMinY;
			this.bit = bit;
		}

		private void run(ServerLevel level, LevelChunk chunk) {
			final HeightMapData.Layer ground = data.layers[HeightMapData.LAYER_TERRAIN];
			final HeightMapData.Layer liquid = data.layers[HeightMapData.LAYER_LIQUIDS];
			final int blocksPerPixel = 1 << data.scale;
			final int pixelsPerChunk = 16 / blocksPerPixel;
			for (int px = 0; px < pixelsPerChunk; px++)
				for (int pz = 0; pz < pixelsPerChunk; pz++) {
					final int index = (mapMinY + pz) * HeightMapData.SIZE + mapMinX + px;
					average(level, chunk, px * blocksPerPixel, pz * blocksPerPixel, blocksPerPixel, index, ground, liquid);
				}
			HeightMaps.markUpdated(mapId, data);
		}
	}

	public List<ChunkJob> createJobs(BitSet finished) {
		final List<ChunkJob> result = new ArrayList<>();
		final int pixelsPerChunk = 16 >> data.scale;
		final int side = size();
		final int firstX = (data.centerX >> 4) - side / 2;
		final int firstZ = (data.centerZ >> 4) - side / 2;
		int bit = 0;
		for (int x = 0; x < side; x++)
			for (int z = 0; z < side; z++, bit++)
				if (!finished.get(bit)) result.add(new ChunkJob(new ChunkPos(firstX + x, firstZ + z), x * pixelsPerChunk, z * pixelsPerChunk, bit));
		return result;
	}

	/** Mapeia o chunk pendente mais próximo que esteja carregado; null se nenhum estiver. */
	public static ChunkJob doNextChunk(ServerLevel level, double x, double z, Collection<ChunkJob> jobs) {
		final List<ChunkJob> sorted = new ArrayList<>(jobs);
		sorted.sort(Comparator.comparingDouble(j -> {
			final double dx = j.chunk.getMinBlockX() + 7.5 - x;
			final double dz = j.chunk.getMinBlockZ() + 7.5 - z;
			return dx * dx + dz * dz;
		}));
		for (ChunkJob job : sorted) {
			final LevelChunk chunk = level.getChunkSource().getChunkNow(job.chunk.x, job.chunk.z);
			if (chunk != null && !chunk.isEmpty()) {
				job.run(level, chunk);
				return job;
			}
		}
		return null;
	}

	/** Mapa vazio vira um mapa de relevo novo; os demais voltam como estão. */
	public static ItemStack upgradeToMap(ServerLevel level, ItemStack stack) {
		return stack.getItem() instanceof EmptyMapItem? HeightMapItem.create(HeightMaps.createNewMap(level, EmptyMapItem.getScale(stack))) : stack;
	}

	/** Líquido de verdade ou planta submersa sem corpo (algas), que antes não existiam. */
	private static boolean isLiquid(BlockState state) {
		return BlockUtils.isLiquid(state) || !state.getFluidState().isEmpty() && !state.blocksMotion();
	}

	private static void average(ServerLevel level, LevelChunk chunk, int startX, int startZ, int size, int index, HeightMapData.Layer ground, HeightMapData.Layer liquid) {
		final int[] groundColors = new int[64];
		final int[] liquidColors = new int[64];
		long groundHeight = 0;
		long liquidHeight = 0;
		int liquidCount = 0;
		final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = startX; x < startX + size; x++)
			for (int z = startZ; z < startZ + size; z++) {
				boolean foundLiquid = false;
				for (int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1; y >= level.getMinBuildHeight(); y--) {
					pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
					final BlockState state = chunk.getBlockState(pos);
					if (state.isAir() || HeightMaps.isTransparent(state)) continue;
					final boolean isLiquid = isLiquid(state);
					final MapColor color = isLiquid? state.getFluidState().createLegacyBlock().getMapColor(level, pos) : state.getMapColor(level, pos);
					if (color == MapColor.NONE) continue;
					if (isLiquid) {
						if (foundLiquid) continue;
						foundLiquid = true;
						liquidHeight += y;
						liquidColors[color.id]++;
						liquidCount++;
					} else {
						groundHeight += y;
						groundColors[color.id]++;
						break;
					}
				}
			}
		ground.colors[index] = mostCommon(groundColors);
		ground.heights[index] = (short)(groundHeight / (size * size));
		final boolean hasLiquid = liquidCount > size * size / 2;
		liquid.colors[index] = hasLiquid? mostCommon(liquidColors) : 0;
		liquid.heights[index] = hasLiquid? (short)(liquidHeight / liquidCount) : 0;
	}

	private static byte mostCommon(int[] counts) {
		int best = 0;
		for (int i = 1; i < counts.length; i++)
			if (counts[i] > counts[best]) best = i;
		return (byte)best;
	}
}
