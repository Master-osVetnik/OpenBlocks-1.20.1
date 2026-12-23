package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import openblocks.OBSounds;
import openblocks.core.ItemMover;
import openblocks.core.OBBlockEntity;

/** Com sinal de redstone, atira a cada segundo uma pilha tirada dos inventários encostados. */
public class CannonBlockEntity extends OBBlockEntity implements IPointable {
	private static final int EVENT_FIRE = 1;
	private static final int KNOB_YAW_CHANGE_SPEED = 3;
	private static final int KNOB_PITCH_CHANGE_SPEED = 20;
	private static final int KNOB_SPEED_CHANGE_SPEED = 20;
	private static final int LOB_MINIMUM = 20;
	private static final int LOB_MAXIMUM = 75;
	private static final int LOB_VERTICAL_MUL = 4;
	private static final int LOB_BONUS = 5;
	private static final double GRAVITY = 0.04;

	private double targetPitch;
	private double targetYaw;
	private double targetSpeed = 1.4;
	private double currentPitch = 45;
	private double currentYaw;
	private double currentSpeed = 1.4;
	private int ticksSinceLastFire = 100;

	public CannonBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.CANNON_BE.get(), pos, state);
	}

	public double getPitch() {
		return currentPitch;
	}

	public double getYaw() {
		return currentYaw;
	}

	public int getTicksSinceLastFire() {
		return ticksSinceLastFire;
	}

	private static double normalizeAngle(double angle) {
		return Mth.wrapDegrees(angle);
	}

	@Override
	public void tick() {
		currentPitch -= (currentPitch - targetPitch) / KNOB_PITCH_CHANGE_SPEED;
		currentYaw = normalizeAngle(currentYaw);
		final double distance = normalizeAngle(targetYaw - currentYaw);
		if (Math.abs(distance) < KNOB_YAW_CHANGE_SPEED) currentYaw = normalizeAngle(targetYaw);
		else currentYaw += KNOB_YAW_CHANGE_SPEED * Math.signum(distance);
		currentSpeed -= (currentSpeed - targetSpeed) / KNOB_SPEED_CHANGE_SPEED;
		if (level.isClientSide) {
			if (ticksSinceLastFire < 100) ticksSinceLastFire++;
		} else if (level.getGameTime() % 20 == 0 && level.hasNeighborSignal(worldPosition)) {
			final ItemStack stack = findStack();
			if (!stack.isEmpty()) fireStack(stack);
		}
	}

	private ItemStack findStack() {
		for (Direction side : Direction.values()) {
			final IItemHandler inventory = ItemMover.handlerAt(level, worldPosition.relative(side), side.getOpposite());
			if (inventory == null) continue;
			for (int i = 0; i < inventory.getSlots(); i++) {
				final ItemStack stack = inventory.extractItem(i, 64, false);
				if (!stack.isEmpty()) return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	private void fireStack(ItemStack stack) {
		level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_FIRE, 0);
		final ItemProjectileEntity item = new ItemProjectileEntity(level, worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, stack);
		item.setDefaultPickUpDelay();
		item.setDeltaMovement(getMotion());
		level.addFreshEntity(item);
		level.playSound(null, worldPosition, OBSounds.BLOCK_CANNON_ACTIVATE.get(), SoundSource.BLOCKS, 0.2f, 1);
	}

	@Override
	public boolean triggerEvent(int id, int param) {
		if (id != EVENT_FIRE) return false;
		if (level.isClientSide) {
			ticksSinceLastFire = 0;
			final double yaw = Math.toRadians(currentYaw - 90);
			final double x = worldPosition.getX() - 0.5 * Math.cos(yaw);
			final double z = worldPosition.getZ() - 0.5 * Math.sin(yaw);
			for (int i = 0; i < 20; i++)
				level.addParticle(i < 4? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x + 0.3 + level.random.nextDouble() * 0.4, worldPosition.getY() + 0.7, z + 0.3 + level.random.nextDouble() * 0.4, 0, 0, 0);
		}
		return true;
	}

	/** Velocidade inicial do item para a mira atual. */
	public Vec3 getMotion() {
		final double p = Math.toRadians(currentPitch);
		final double y = Math.toRadians(180 - currentYaw);
		return new Vec3(-Math.cos(p) * Math.sin(y), Math.sin(p), -Math.cos(p) * Math.cos(y)).scale(currentSpeed);
	}

	/** Mira no topo do bloco escolhido. */
	public void setTarget(BlockPos pos) {
		final Vec3 origin = Vec3.atBottomCenterOf(worldPosition);
		final Vec3 target = Vec3.atBottomCenterOf(pos).add(0, 1, 0);
		final double horizontal = target.subtract(origin).horizontalDistance();
		final double vertical = Math.max((target.y - origin.y) * LOB_VERTICAL_MUL, 0);
		final float lob = (float)Mth.clamp(LOB_BONUS + horizontal + vertical, LOB_MINIMUM, LOB_MAXIMUM);
		final Vec3 velocity = calculateTrajectory(origin, target, lob);
		final Vec3 direction = velocity.normalize();
		targetSpeed = velocity.length();
		targetYaw = Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90;
		targetPitch = Math.toDegrees(Math.asin(direction.y));
		currentYaw = targetYaw;
		currentPitch = targetPitch;
		sync();
	}

	/** Velocidade para chegar ao alvo em "ticks", com a gravidade dos itens e sem atrito. */
	private static Vec3 calculateTrajectory(Vec3 start, Vec3 target, double ticks) {
		final double fall = GRAVITY * (ticks * ticks + ticks) / 2;
		return target.subtract(start).add(0, fall, 0).scale(1 / ticks);
	}

	@Override
	public void onPointingStart(ItemStack stack, Player player) {
		player.sendSystemMessage(Component.translatable("openblocks.misc.selected_cannon"));
	}

	@Override
	public void onPointingEnd(ItemStack stack, Player player, BlockPos pos) {
		player.sendSystemMessage(Component.translatable("openblocks.misc.pointed_cannon", pos.getX(), pos.getY(), pos.getZ()));
		setTarget(pos);
	}

	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(worldPosition).inflate(32);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putDouble("Pitch", targetPitch);
		tag.putDouble("Yaw", targetYaw);
		tag.putDouble("Speed", targetSpeed);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		targetPitch = finite(tag.getDouble("Pitch"), 45);
		targetYaw = finite(tag.getDouble("Yaw"), 0);
		if (tag.contains("Speed")) targetSpeed = finite(tag.getDouble("Speed"), 1.4);
	}

	private static double finite(double value, double fallback) {
		return Double.isFinite(value)? value : fallback;
	}
}
