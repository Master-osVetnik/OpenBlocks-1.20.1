package openblocks.utility;

import com.google.common.collect.MapMaker;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import openblocks.Config;

/** Asa-delta presa ao jogador; ela altera o movimento dele enquanto está no ar. */
public class HangGliderEntity extends Entity implements IEntityAdditionalSpawnData {
	private static final int THERMAL_HEIGHT_MIN = 70;
	private static final int THERMAL_HEIGHT_OPT = 110;
	private static final int THERMAL_HEIGHT_MAX = 136;
	private static final int THERMAL_STRONG_BONUS_HEIGHT = 100;

	private static final double VSPEED_NORMAL = -0.052;
	private static final double VSPEED_FAST = -0.176;
	private static final double VSPEED_MIN = -0.32;
	private static final double VSPEED_MAX = 0.4;

	private static final int TICKS_PER_VARIO_UPDATE = 4;
	private static final int FREQ_MIN = 300;
	private static final int FREQ_AVG = 600;
	private static final int FREQ_MAX = 2000;
	private static final int BEEP_RATE_AVG = 4;
	private static final int BEEP_RATE_MAX = 24;

	private static final EntityDataAccessor<Boolean> DEPLOYED = SynchedEntityData.defineId(HangGliderEntity.class, EntityDataSerializers.BOOLEAN);

	/** Planadores conhecidos pelo cliente, por jogador. */
	private static final Map<Player, HangGliderEntity> GLIDERS = new MapMaker().weakKeys().weakValues().makeMap();

	/** Preenchido pelo cliente: devolve o variômetro se o jogador for o local. */
	public static Function<Player, IVarioController> varioFactory = p -> IVarioController.NULL;

	private final SimplexNoise[] noise = new SimplexNoise[2];
	private IVarioController vario = IVarioController.NULL;
	private int ticksSinceVario;
	private double motionSinceVario;
	private double lastMotionY;
	private Player player;
	private InteractionHand hand = InteractionHand.MAIN_HAND;

	public HangGliderEntity(EntityType<?> type, Level level) {
		super(type, level);
		// as térmicas mudam a cada dia real
		final RandomSource random = RandomSource.create(LocalDate.now().getDayOfYear());
		for (int i = 0; i < noise.length; i++)
			noise[i] = new SimplexNoise(random);
		noPhysics = true;
	}

	public HangGliderEntity(Level level, Player player, InteractionHand hand) {
		this(UtilityContent.HANG_GLIDER_ENTITY.get(), level);
		this.player = player;
		this.hand = hand;
	}

	public static boolean isHeldStackDeployed(LivingEntity entity, ItemStack stack) {
		if (!(entity instanceof Player p)) return false;
		final HangGliderEntity glider = GLIDERS.get(p);
		return glider != null && p.getItemInHand(glider.hand) == stack;
	}

	public static boolean isGliderDeployed(Player player) {
		final HangGliderEntity glider = GLIDERS.get(player);
		return glider != null && glider.isDeployed();
	}

	/** Cliente, a cada quadro: cola os planadores nos jogadores. */
	public static void updateGliders() {
		for (Map.Entry<Player, HangGliderEntity> e : List.copyOf(GLIDERS.entrySet())) {
			if (e.getValue().isValid()) e.getValue().fixPositions();
			else e.getValue().discard();
		}
	}

	/** Falso se ficou para trás num teleporte: o chunk antigo para de rodar antes de o planador perceber. */
	boolean isFollowing(Player owner) {
		return isValid() && distanceToSqr(owner) < 16 * 16;
	}

	private boolean isValid() {
		return player != null && !player.isRemoved() && player.isAlive() && !isRemoved()
				&& player.getItemInHand(hand).getItem() instanceof HangGliderItem
				&& player.level() == level()
				&& !player.isFallFlying() && !player.isSpectator();
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buf) {
		buf.writeInt(player == null? -42 : player.getId());
		buf.writeEnum(hand);
	}

	@Override
	public void readSpawnData(FriendlyByteBuf buf) {
		if (level().getEntity(buf.readInt()) instanceof Player p) {
			player = p;
			GLIDERS.put(p, this);
			vario = varioFactory.apply(p);
		} else discard();
		hand = buf.readEnum(InteractionHand.class);
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(DEPLOYED, false);
	}

	public boolean isDeployed() {
		return entityData.get(DEPLOYED);
	}

	public Player getPlayer() {
		return player;
	}

	public InteractionHand getHandHeld() {
		return hand;
	}

	@Override
	public void tick() {
		if (!isValid()) {
			discard();
			return;
		}
		vario.keepAlive();
		final boolean deployed = !player.onGround() && !player.isInWater() && !player.isSleeping();
		if (!level().isClientSide) {
			entityData.set(DEPLOYED, deployed);
			fixPositions();
		}
		if (!deployed) {
			resetVario();
			return;
		}
		final Vec3 motion = player.getDeltaMovement();
		if (motion.y >= lastMotionY) return;

		final double thermal = Config.hanggliderEnableThermal? getNoise() : 0;
		final double factor = thermal >= 0? VSPEED_MAX : -VSPEED_MIN;
		final boolean fast = player.isShiftKeyDown();
		final double horizontal = fast? 0.1 : 0.03;
		final double vertical = Math.max((fast? VSPEED_FAST : VSPEED_NORMAL) + thermal * factor, VSPEED_MIN);
		lastMotionY = vertical;
		if (vario.isValid()) {
			ticksSinceVario++;
			motionSinceVario += vertical;
			if (ticksSinceVario > TICKS_PER_VARIO_UPDATE) {
				updateVario(motionSinceVario / TICKS_PER_VARIO_UPDATE);
				ticksSinceVario = 0;
				motionSinceVario = 0;
			}
		}
		final double yaw = Math.toRadians(player.getYHeadRot() + 90);
		player.setDeltaMovement(motion.x + Math.cos(yaw) * horizontal, vertical, motion.z + Math.sin(yaw) * horizontal);
		player.fallDistance = 0;
	}

	private void resetVario() {
		if (!vario.isValid()) return;
		vario.setFrequencies(0, 0);
		ticksSinceVario = 0;
		motionSinceVario = 0;
	}

	private void updateVario(double vspeed) {
		if (vspeed <= 0) {
			final double v = Math.max(VSPEED_MIN, vspeed);
			vario.setFrequencies((v - VSPEED_MIN) / Math.abs(VSPEED_MIN) * (FREQ_AVG - FREQ_MIN) + FREQ_MIN, 0);
		} else {
			final double v = Math.min(VSPEED_MAX, vspeed) / VSPEED_MAX;
			vario.setFrequencies(v * (FREQ_MAX - FREQ_AVG) + FREQ_AVG, v * (BEEP_RATE_MAX - BEEP_RATE_AVG) + BEEP_RATE_AVG);
		}
	}

	private double getNoise() {
		if (level().dimension() != Level.OVERWORLD) return 0;
		final double nx = player.getX() / 20;
		final double nz = player.getZ() / 20;
		double result = (noise[0].getValue(nx, nz) + noise[1].getValue(nx * 0.5, nz * 0.5) * 2) / 4;
		final boolean strong = result > 0.7;
		final int bonus = strong? THERMAL_STRONG_BONUS_HEIGHT : 0;
		final BlockPos pos = BlockPos.containing(player.getX(), player.getY() + 0.5, player.getZ());
		if (level().isRaining() && !strong) return level().getBiome(pos).value().hasPrecipitation()? -0.5 : 0;
		result *= Mth.clamp((player.getY() - THERMAL_HEIGHT_MIN) / (THERMAL_HEIGHT_OPT - THERMAL_HEIGHT_MIN), 0, 1);
		result *= Mth.clamp((THERMAL_HEIGHT_MAX + bonus - player.getY()) / (THERMAL_HEIGHT_MAX - THERMAL_HEIGHT_OPT + bonus / 4), 0, 1);
		final int time = (int)(level().getDayTime() % 24000);
		result *= Math.min(time / 1000d, 1);
		result *= Math.min(Math.max(12000 - time, 0) / 1000d, 1);
		return result;
	}

	@Override
	public void onRemovedFromWorld() {
		super.onRemovedFromWorld();
		release();
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		release();
	}

	private void release() {
		if (player != null) GLIDERS.remove(player, this);
		if (vario.isValid()) {
			vario.kill();
			vario.release();
		}
	}

	private void fixPositions() {
		setPos(player.getX(), player.getY() + 1.2, player.getZ());
		xo = xOld = player.xo;
		yo = yOld = player.yo + 1.2;
		zo = zOld = player.zo;
		yRotO = player.yBodyRotO;
		setYRot(player.yBodyRot);
		xRotO = player.xRotO;
		setXRot(player.getXRot());
	}

	/** A posição vem sempre do jogador; a que o servidor manda chega atrasada e só faria a asa tremer. */
	@Override
	public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 128 * 128;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
