package openblocks.building;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import openblocks.Config;
import openblocks.api.IMagnetAware;

/**
 * Imã pendurado no guindaste (EntityMagnet.PlayerBound). O que está preso nele é passageiro da entidade: se o dono some
 * (sai, morre, muda de dimensão, tira a mochila), o imã se remove e o bloco carregado se recoloca sozinho.
 */
public class MagnetEntity extends SmoothMoveEntity {
	private static final float HEIGHT = 0.5F;
	private static final float WIDTH = 0.5F;
	private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(MagnetEntity.class, EntityDataSerializers.INT);

	private Player owner;
	private boolean aboveTarget;

	public MagnetEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	public MagnetEntity(Player owner) {
		this(BuildingContent.MAGNET.get(), owner.level());
		this.owner = owner;
		entityData.set(OWNER, owner.getId());
		setPos(CraneRegistry.getTarget(owner));
		setOldPosAndRot();
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(OWNER, -1);
	}

	// ligado só ao dono em memória: um imã carregado do disco se desfaz no primeiro tick
	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}

	public boolean isOwnerValid() {
		return owner != null && owner.isAlive() && !owner.isRemoved() && owner.level() == level() && CraneBackpackItem.isWearing(owner);
	}

	private Entity passenger() {
		return getFirstPassenger();
	}

	/** O alvo é a ponta do cabo; o corpo do imã, com a carga, fica logo abaixo. */
	private Vec3 ownerTarget() {
		return CraneRegistry.getTarget(owner).subtract(0, getBbHeight(), 0);
	}

	void jumpToOwner() {
		setPos(ownerTarget());
		getPassengers().forEach(this::positionRider);
	}

	@Override
	public void tick() {
		firstTick = false;
		if (getBbHeight() != getDimensions(getPose()).height || getBbWidth() != getDimensions(getPose()).width) refreshDimensions();
		if (level().isClientSide) {
			if (owner == null || owner.isRemoved()) {
				owner = level().getEntity(entityData.get(OWNER)) instanceof Player p? p : null;
				if (owner != null) CraneRegistry.bind(owner, this);
			}
		} else {
			if (!isOwnerValid()) {
				discard();
				return;
			}
			setTarget(ownerTarget());
		}
		moveToTarget();
		aboveTarget = !findTargets().isEmpty();
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		final Entity passenger = passenger();
		if (passenger == null) return EntityDimensions.scalable(WIDTH, HEIGHT);
		return EntityDimensions.scalable(Math.max(WIDTH, passenger.getBbWidth()), HEIGHT + passenger.getBbHeight());
	}

	// ---- carga

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		if (hasPassenger(passenger)) move.accept(passenger, getX(), getY(), getZ());
	}

	/** Quem é solto continua onde estava, em vez de subir no imã. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
	}

	@Override
	public boolean shouldRiderSit() {
		return false;
	}

	public boolean toggle() {
		final Entity passenger = passenger();
		if (passenger != null) {
			if (passenger instanceof IMagnetAware aware && !aware.canRelease()) return false;
			final Vec3 pos = passenger.position();
			ejectPassengers();
			passenger.setPos(pos);
			return true;
		}
		if (level().isClientSide) return false;
		Entity target = null;
		if (Config.canMagnetPickEntities) target = findTargets().stream().findFirst().orElse(null);
		if (target == null && Config.canMagnetPickBlocks) target = createBlockEntity();
		if (target == null) return false;
		return target.startRiding(this);
	}

	private List<Entity> findTargets() {
		final AABB area = getBoundingBox().inflate(0.25, 0, 0.25).move(0, -1, 0);
		final Predicate<Entity> filter = e -> e != owner && !e.isSpectator() && !hasPassenger(e) && (e instanceof LivingEntity || MagnetWhitelists.testEntity(e));
		return level().getEntities(this, area, filter);
	}

	private Entity createBlockEntity() {
		final BlockPos pos = new BlockPos(Mth.floor(getX()), Mth.floor(getY() - 0.5), Mth.floor(getZ()));
		if (!level().isLoaded(pos) || !MagnetWhitelists.testBlock(level(), pos)) return null;
		return MountedBlockEntity.pickUp(owner, pos, position());
	}

	public boolean isAboveTarget() {
		return aboveTarget && Config.canMagnetPickEntities;
	}

	public boolean isLocked() {
		return isVehicle();
	}

	// ---- só some com o dono

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}
}
