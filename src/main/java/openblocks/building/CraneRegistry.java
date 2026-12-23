package openblocks.building;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Estado do guindaste de cada jogador: comprimento do cabo, sentido e o imã em uso. Cliente e servidor têm chaves próprias. */
public final class CraneRegistry {
	private CraneRegistry() {}

	private static final double MIN_LENGTH = 0.25;
	private static final double MAX_LENGTH = 10;
	private static final double LENGTH_DELTA = 0.1;
	public static final double ARM_RADIUS = 2.0;
	/** Acima disso o imã salta até o dono: ele pode ter ficado em um chunk que não roda mais. */
	private static final double LOST_DISTANCE = 64;

	public static class Data {
		public boolean isExtending;
		public double length = MIN_LENGTH;

		float prevYaw;
		Vec3 prevPos;

		private Data(LivingEntity player) {
			remember(player);
		}

		void remember(LivingEntity player) {
			prevYaw = player.getYRot();
			prevPos = player.position();
		}

		void updateLength() {
			if (isExtending && length < MAX_LENGTH) length += LENGTH_DELTA;
			else if (!isExtending && length > MIN_LENGTH) length -= LENGTH_DELTA;
		}
	}

	private static final Map<LivingEntity, Data> DATA = new MapMaker().weakKeys().makeMap();
	private static final Map<LivingEntity, MagnetEntity> MAGNETS = new MapMaker().weakKeys().weakValues().makeMap();

	public static Data getData(LivingEntity player, boolean create) {
		return create? DATA.computeIfAbsent(player, Data::new) : DATA.get(player);
	}

	/** Imã do jogador, ou null. */
	public static MagnetEntity getMagnet(LivingEntity player) {
		final MagnetEntity magnet = MAGNETS.get(player);
		return magnet == null || magnet.isRemoved()? null : magnet;
	}

	static void bind(LivingEntity player, MagnetEntity magnet) {
		MAGNETS.put(player, magnet);
	}

	/** Servidor: chamado a cada tick de quem veste a mochila. */
	static void ensureMagnetExists(Player player) {
		final MagnetEntity magnet = getMagnet(player);
		if (magnet != null && magnet.isOwnerValid()) {
			if (magnet.distanceToSqr(player) > LOST_DISTANCE * LOST_DISTANCE) magnet.jumpToOwner();
			return;
		}
		if (magnet != null) magnet.discard();
		final MagnetEntity created = new MagnetEntity(player);
		if (player.level().addFreshEntity(created)) bind(player, created);
	}

	/** Ponto de onde o cabo desce, já com o comprimento atual. */
	static Vec3 getTarget(LivingEntity player) {
		final float angle = (player.getYRot() + 90) * Mth.DEG_TO_RAD;
		final Data data = getData(player, false);
		return new Vec3(
				player.getX() + ARM_RADIUS * Mth.cos(angle),
				player.getY() + player.getBbHeight() - (data != null? data.length : MIN_LENGTH),
				player.getZ() + ARM_RADIUS * Mth.sin(angle));
	}
}
