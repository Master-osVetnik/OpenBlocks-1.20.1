package openblocks.curio;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Entidade que desliza até a posição pedida em vez de saltar (EntitySmoothMove). */
public abstract class SmoothMoveEntity extends Entity {
	private static final double MINIMAL_LENGTH_SQ = 0.01 * 0.01;

	private final double damp;
	private final double cutoff;
	private final double panicLengthSq;
	private Vec3 target;

	protected SmoothMoveEntity(EntityType<?> type, Level level) {
		super(type, level);
		final boolean remote = level.isClientSide;
		damp = remote? 0.25 : 0.5;
		cutoff = remote? 1 : 5;
		final double panic = remote? 8 : 128;
		panicLengthSq = panic * panic;
	}

	private boolean shouldJump(double lengthSq) {
		return lengthSq > panicLengthSq || lengthSq < MINIMAL_LENGTH_SQ;
	}

	/** O primeiro destino é imediato; os demais são alcançados aos poucos em {@link #moveSmoothly}. */
	public void setTarget(double x, double y, double z) {
		final Vec3 next = new Vec3(x, y, z);
		if (target == null || shouldJump(next.distanceToSqr(position()))) {
			setPos(next);
			setDeltaMovement(Vec3.ZERO);
		}
		target = next;
	}

	protected void moveSmoothly() {
		if (target == null) return;
		Vec3 delta = target.subtract(position());
		final double lengthSq = delta.lengthSqr();
		if (shouldJump(lengthSq)) {
			setPos(target);
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		if (lengthSq > cutoff * cutoff) delta = delta.scale(cutoff / Math.sqrt(lengthSq));
		move(MoverType.SELF, getDeltaMovement().add(delta.scale(damp)));
	}

	@Override
	public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
		setTarget(x, y, z);
		setRot(yaw, pitch);
	}
}
