package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import openblocks.Config;
import openblocks.core.OBBlockEntity;

/** Empurra o que estiver no cone à frente, conforme a força do sinal de redstone. */
public class FanBlockEntity extends OBBlockEntity {
	private static final float ANGLE_SPEED_PER_REDSTONE_POWER = 45;
	private static final double CONE_COS = Math.cos(1.2 / 2);

	private float angle;
	private int power;
	private float bladeRotation;
	private float bladeSpeed;

	public FanBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.FAN_BE.get(), pos, state);
	}

	public float getAngle() {
		return angle;
	}

	public int getPower() {
		return power;
	}

	public float getBladeRotation(float partial) {
		return (bladeRotation + bladeSpeed * partial) % 360;
	}

	@Override
	public void tick() {
		final float redstone = power / 15f;
		bladeSpeed = ANGLE_SPEED_PER_REDSTONE_POWER * redstone;
		bladeRotation = (bladeRotation + bladeSpeed) % 360;
		final double range = Config.fanRange;
		final double maxForce = Config.fanForce * redstone;
		if (maxForce <= 0 || range <= 0) return;

		final double yaw = Math.toRadians(angle - 90);
		final double cos = Math.cos(yaw);
		final double sin = Math.sin(yaw);
		final Vec3 corner = Vec3.atLowerCornerOf(worldPosition);
		final Vec3 apex = corner.add(0.5 - cos * 1.1, 0.5, 0.5 - sin * 1.1);
		final Vec3 axis = corner.add(cos * range, 0.5, sin * range).subtract(apex).normalize();
		final AABB area = new AABB(worldPosition.getX(), worldPosition.getY() - 2, worldPosition.getZ(), worldPosition.getX() + 1, worldPosition.getY() + 3, worldPosition.getZ() + 1).inflate(range);
		for (Entity entity : level.getEntitiesOfClass(Entity.class, area)) {
			if (entity instanceof Player player && player.getAbilities().instabuild) continue;
			final Vec3 direction = entity.position().subtract(apex);
			final double distance = direction.length();
			final double force = (1 - distance / range) * maxForce;
			if (force <= 0 || distance < 1.0E-4 || direction.dot(axis) / distance <= CONE_COS) continue;
			entity.setDeltaMovement(entity.getDeltaMovement().add(force * direction.x / distance, 0, force * direction.z / distance));
		}
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		if (placer == null) return;
		angle = placer.getYHeadRot();
		sync();
	}

	@Override
	public void onNeighbourChanged(BlockPos from) {
		if (level.isClientSide) return;
		final int current = Config.redstoneActivatedFan? level.getBestNeighborSignal(worldPosition) : 15;
		if (current == power) return;
		power = current;
		sync();
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level.isClientSide) {
			angle = (angle + (player.isShiftKeyDown()? -10 : 10)) % 360;
			sync();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putFloat("Angle", angle);
		tag.putInt("Power", power);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		angle = tag.getFloat("Angle");
		power = tag.getInt("Power");
	}
}
