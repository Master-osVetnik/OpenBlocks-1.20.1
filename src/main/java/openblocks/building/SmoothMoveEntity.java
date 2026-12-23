package openblocks.building;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Entidade que persegue um alvo com suavização (EntitySmoothMove): imã do guindaste e cartógrafo. */
public abstract class SmoothMoveEntity extends Entity {
	private final double damp;
	private final double cutoff;
	private final double panicLengthSq;
	private static final double MINIMAL_LENGTH_SQ = 0.01 * 0.01;

	private Vec3 target;

	protected SmoothMoveEntity(EntityType<?> type, Level level) {
		super(type, level);
		final double panicLength;
		if (level.isClientSide) {
			damp = 0.25;
			cutoff = 1;
			panicLength = 8;
		} else {
			damp = 0.5;
			cutoff = 5;
			panicLength = 128;
		}
		panicLengthSq = panicLength * panicLength;
	}

	private boolean shouldJump(double lengthSq) {
		return lengthSq > panicLengthSq || lengthSq < MINIMAL_LENGTH_SQ;
	}

	private void jump() {
		setPos(target);
		setDeltaMovement(Vec3.ZERO);
	}

	protected void setTarget(Vec3 target) {
		this.target = target;
		if (shouldJump(target.distanceToSqr(position()))) jump();
	}

	protected void moveToTarget() {
		if (target == null) return;
		Vec3 delta = target.subtract(position());
		final double lengthSq = delta.lengthSqr();
		if (shouldJump(lengthSq)) {
			jump();
			return;
		}
		if (lengthSq > cutoff * cutoff) delta = delta.scale(cutoff / Math.sqrt(lengthSq));
		move(MoverType.SELF, getDeltaMovement().add(delta.scale(damp)));
	}

	@Override
	public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
		setTarget(new Vec3(x, y, z));
	}

	@Override
	public boolean displayFireAnimation() {
		return false;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}
}
