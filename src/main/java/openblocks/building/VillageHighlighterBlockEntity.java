package openblocks.building;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import openblocks.core.OBBlockEntity;

/**
 * Mostra as vilas que alcançam o bloco. A lista de vilas por portas deixou de existir na 1.14; aqui uma vila é um sino
 * (ponto de encontro) com as camas e os aldeões ao alcance dele, ou o conjunto de camas em volta quando não há sino.
 */
public class VillageHighlighterBlockEntity extends OBBlockEntity {
	/** Distância em que um aldeão procura cama no jogo atual. */
	private static final int HOME_RANGE = 48;
	/** Raio mínimo de uma vila no jogo antigo. */
	private static final int MIN_RADIUS = 32;
	private static final int UPDATE_DELAY = 10;

	/** Centro relativo ao bloco. */
	public record Village(BlockPos center, int radius, int beds, int villagers, int color) {}

	private List<Village> villages = List.of();
	private boolean previousBreedStatus;
	private boolean canBreed;
	private long lastCheck = Long.MIN_VALUE;

	public VillageHighlighterBlockEntity(BlockPos pos, BlockState state) {
		super(BuildingContent.VILLAGE_HIGHLIGHTER_BE.get(), pos, state);
	}

	public List<Village> getVillages() {
		return villages;
	}

	public boolean isEnabled() {
		return getBlockState().getValue(VillageHighlighterBlock.POWERED);
	}

	@Override
	public void tick() {
		if (!(level instanceof ServerLevel server) || level.getGameTime() % UPDATE_DELAY != 0 || !isEnabled()) return;
		final List<Village> found = findVillages(server, worldPosition);
		update(found);
		if (!found.equals(villages)) {
			villages = found;
			sync();
		}
		if (previousBreedStatus != canBreed) {
			previousBreedStatus = canBreed;
			level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
		}
	}

	private void update(List<Village> found) {
		canBreed = found.stream().anyMatch(v -> v.villagers() < v.beds());
		lastCheck = level.getGameTime();
	}

	/** 15 se alguma vila ao alcance tem cama sobrando (o jogo antigo usava 35% das portas). */
	public int getSignalStrength() {
		if (!(level instanceof ServerLevel server)) return 0;
		if (lastCheck == Long.MIN_VALUE || level.getGameTime() - lastCheck > UPDATE_DELAY) update(findVillages(server, worldPosition));
		return canBreed? 15 : 0;
	}

	public static List<Village> findVillages(ServerLevel level, BlockPos pos) {
		final PoiManager pois = level.getPoiManager();
		final List<Village> result = new ArrayList<>();
		for (PoiRecord bell : pois.getInRange(t -> t.is(PoiTypes.MEETING), pos, HOME_RANGE, PoiManager.Occupancy.ANY).toList()) {
			final Village village = describe(level, pos, bell.getPos(), beds(pois, bell.getPos()));
			if (village != null) result.add(village);
		}
		if (result.isEmpty()) {
			final List<BlockPos> beds = beds(pois, pos);
			if (!beds.isEmpty()) {
				long x = 0, y = 0, z = 0;
				for (BlockPos bed : beds) {
					x += bed.getX();
					y += bed.getY();
					z += bed.getZ();
				}
				final int n = beds.size();
				final Village village = describe(level, pos, new BlockPos((int)Math.floorDiv(x, n), (int)Math.floorDiv(y, n), (int)Math.floorDiv(z, n)), beds);
				if (village != null) result.add(village);
			}
		}
		return List.copyOf(result);
	}

	private static List<BlockPos> beds(PoiManager pois, BlockPos center) {
		return pois.getInRange(t -> t.is(PoiTypes.HOME), center, HOME_RANGE, PoiManager.Occupancy.ANY).map(PoiRecord::getPos).toList();
	}

	private static Village describe(ServerLevel level, BlockPos pos, BlockPos center, List<BlockPos> beds) {
		double max = 0;
		for (BlockPos bed : beds)
			max = Math.max(max, bed.distSqr(center));
		final int radius = Math.max(MIN_RADIUS, Mth.floor(Math.sqrt(max)) + 1);
		if (center.distSqr(pos) >= radius * radius) return null;
		final int villagers = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(radius), v -> v.isAlive() && v.blockPosition().distSqr(center) <= radius * radius).size();
		// cor estável e bem espalhada para cada vila
		final int color = Mth.hsvToRgb((Mth.murmurHash3Mixer(center.hashCode()) & 0xFFFF) / 65536F, 0.8F, 1);
		return new Village(center.subtract(pos), radius, beds.size(), villagers, color);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		final ListTag list = new ListTag();
		for (Village v : villages) {
			final CompoundTag t = new CompoundTag();
			t.putIntArray("Center", new int[] { v.center.getX(), v.center.getY(), v.center.getZ() });
			t.putInt("Radius", v.radius);
			t.putInt("Beds", v.beds);
			t.putInt("Villagers", v.villagers);
			t.putInt("Color", v.color);
			list.add(t);
		}
		tag.put("Villages", list);
		tag.putBoolean("CanBreed", previousBreedStatus);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		final List<Village> loaded = new ArrayList<>();
		for (Tag t : tag.getList("Villages", Tag.TAG_COMPOUND)) {
			final CompoundTag v = (CompoundTag)t;
			final int[] c = v.getIntArray("Center");
			if (c.length == 3) loaded.add(new Village(new BlockPos(c[0], c[1], c[2]), v.getInt("Radius"), v.getInt("Beds"), v.getInt("Villagers"), v.getInt("Color")));
		}
		villages = List.copyOf(loaded);
		previousBreedStatus = tag.getBoolean("CanBreed");
	}

	@Override
	public AABB getRenderBoundingBox() {
		return super.getRenderBoundingBox().inflate(200);
	}
}
