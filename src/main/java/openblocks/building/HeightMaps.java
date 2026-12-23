package openblocks.building;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.network.OBNetwork;

/**
 * Guarda e distribui os mapas de relevo (MapDataManager). O servidor grava em data/height_map_N.dat; o cliente só recebe
 * o que pedir e volta a pedir quando o servidor avisa que um mapa conhecido mudou.
 */
public final class HeightMaps {
	private HeightMaps() {}

	private static final int MAP_UPDATE_DELAY = 10;
	private static final int MAX_IDS_PER_PACKET = 24;

	// ---- servidor

	/** Próximo id livre. */
	private static class Index extends SavedData {
		static final String NAME = "openblocks_height_map_ids";
		int next;

		static Index load(CompoundTag tag) {
			final Index result = new Index();
			result.next = tag.getInt("Next");
			return result;
		}

		@Override
		public CompoundTag save(CompoundTag tag) {
			tag.putInt("Next", next);
			return tag;
		}
	}

	private static final Set<Integer> UPDATED = new HashSet<>();
	private static int updateCounter;

	private static DimensionDataStorage storage(ServerLevel level) {
		return level.getServer().overworld().getDataStorage();
	}

	private static String fileName(int id) {
		return "height_map_" + id;
	}

	public static int createNewMap(ServerLevel level, int scale) {
		final Index index = storage(level).computeIfAbsent(Index::load, Index::new, Index.NAME);
		final int id = index.next++;
		index.setDirty();
		final HeightMapData data = new HeightMapData();
		data.scale = HeightMapData.clampScale(scale);
		data.setDirty();
		storage(level).set(fileName(id), data);
		return id;
	}

	/** Mapa salvo, ou null. */
	public static HeightMapData getServer(ServerLevel level, int id) {
		return id < 0? null : storage(level).get(HeightMapData::load, fileName(id));
	}

	/** Mapa nos dois lados, ou null; no cliente, pede ao servidor na primeira vez. */
	public static HeightMapData get(Level level, int id) {
		if (id < 0 || level == null) return null;
		return level instanceof ServerLevel s? getServer(s, id) : getClient(id);
	}

	static void markUpdated(int id, HeightMapData data) {
		data.setDirty();
		UPDATED.add(id);
	}

	static void onServerTick(TickEvent.ServerTickEvent evt) {
		if (evt.phase != TickEvent.Phase.START || updateCounter++ <= MAP_UPDATE_DELAY) return;
		updateCounter = 0;
		if (UPDATED.isEmpty()) return;
		OBNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new Updated(new ArrayList<>(UPDATED)));
		UPDATED.clear();
	}

	static void onServerStopped() {
		UPDATED.clear();
	}

	// ---- cliente

	private static final Map<Integer, HeightMapData> CLIENT = new HashMap<>();
	private static final Set<Integer> REQUESTED = new HashSet<>();

	private static HeightMapData getClient(int id) {
		final HeightMapData data = CLIENT.get(id);
		if (data == null && REQUESTED.add(id)) OBNetwork.sendToServer(new Request(List.of(id)));
		return data;
	}

	/** Ao sair do mundo. */
	public static void clearClient() {
		CLIENT.clear();
		REQUESTED.clear();
	}

	// ---- pacotes

	private static void writeIds(List<Integer> ids, FriendlyByteBuf buf) {
		buf.writeCollection(ids, FriendlyByteBuf::writeVarInt);
	}

	private static List<Integer> readIds(FriendlyByteBuf buf, int max) {
		return buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, max), FriendlyByteBuf::readVarInt);
	}

	public record Request(List<Integer> ids) {
		void write(FriendlyByteBuf buf) {
			writeIds(ids, buf);
		}

		static Request read(FriendlyByteBuf buf) {
			return new Request(readIds(buf, MAX_IDS_PER_PACKET));
		}

		void handle(ServerPlayer player) {
			final Map<Integer, HeightMapData> maps = new HashMap<>();
			final List<Integer> missing = new ArrayList<>();
			for (int id : ids) {
				final HeightMapData data = getServer(player.serverLevel(), id);
				if (data != null) maps.put(id, data);
				else missing.add(id);
			}
			if (!missing.isEmpty() && Config.alwaysReportInvalidMapRequests) OpenBlocks.LOG.info("Jogador {} pediu mapas inexistentes: {}", player.getGameProfile().getName(), missing);
			if (!maps.isEmpty()) OBNetwork.sendTo(player, new Response(maps));
		}
	}

	public record Response(Map<Integer, HeightMapData> maps) {
		void write(FriendlyByteBuf buf) {
			buf.writeMap(maps, FriendlyByteBuf::writeVarInt, (b, m) -> m.write(b));
		}

		static Response read(FriendlyByteBuf buf) {
			return new Response(buf.readMap(FriendlyByteBuf::readVarInt, HeightMapData::read));
		}

		void handle() {
			CLIENT.putAll(maps);
		}
	}

	public record Updated(List<Integer> ids) {
		void write(FriendlyByteBuf buf) {
			writeIds(ids, buf);
		}

		static Updated read(FriendlyByteBuf buf) {
			return new Updated(readIds(buf, Integer.MAX_VALUE));
		}

		/** Só pede de novo os mapas que este cliente já usou. */
		void handle() {
			final List<Integer> known = ids.stream().filter(REQUESTED::contains).toList();
			for (int i = 0; i < known.size(); i += MAX_IDS_PER_PACKET)
				OBNetwork.sendToServer(new Request(new ArrayList<>(known.subList(i, Math.min(known.size(), i + MAX_IDS_PER_PACKET)))));
		}
	}

	static void initNetwork() {
		OBNetwork.toServer(Request.class, Request::write, Request::read, Request::handle);
		OBNetwork.toClient(Response.class, Response::write, Response::read, () -> Response::handle);
		OBNetwork.toClient(Updated.class, Updated::write, Updated::read, () -> Updated::handle);
	}

	// ---- blocos invisíveis para o cartógrafo

	private static Set<Block> blacklist = Set.of();

	static void reloadBlacklist() {
		final Set<Block> result = new HashSet<>();
		for (String name : Config.mapBlacklist) {
			final ResourceLocation id = ResourceLocation.tryParse(name);
			if (id != null && ForgeRegistries.BLOCKS.containsKey(id)) result.add(ForgeRegistries.BLOCKS.getValue(id));
			else OpenBlocks.LOG.debug("Bloco desconhecido na lista do cartógrafo: {}", name);
		}
		blacklist = Set.copyOf(result);
	}

	static boolean isTransparent(BlockState state) {
		return blacklist.contains(state.getBlock());
	}

}
