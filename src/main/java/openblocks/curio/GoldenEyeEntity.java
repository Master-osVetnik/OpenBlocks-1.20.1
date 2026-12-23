package openblocks.curio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** O olho em voo: vive 3 segundos e volta a ser item. */
public class GoldenEyeEntity extends SmoothMoveEntity implements ItemSupplier {
	private static final String TAG_ITEM = "SpawningItem";

	private int timeToLive;
	private ItemStack stack = ItemStack.EMPTY;

	public GoldenEyeEntity(EntityType<? extends GoldenEyeEntity> type, Level level) {
		super(type, level);
	}

	public GoldenEyeEntity(Level level, ItemStack stack, Entity owner, BlockPos target) {
		this(CurioContent.GOLDEN_EYE_ENTITY.get(), level);
		this.timeToLive = 60;
		this.stack = stack.copy();
		aim(owner, target);
	}

	private void aim(Entity owner, BlockPos target) {
		final double eyes = owner.getY() + owner.getEyeHeight();
		double dx = target.getX() - owner.getX();
		double dz = target.getZ() - owner.getZ();
		final double dist = Math.max(1e-3, Math.sqrt(dx * dx + dz * dz));
		dx /= dist;
		dz /= dist;
		final double yaw = Math.toRadians(owner.getYRot());
		setTarget(owner.getX() - 0.75 * Math.sin(yaw), eyes, owner.getZ() + 0.75 * Math.cos(yaw));
		if (dist < 16) {
			setXRot(90);
			setTarget(owner.getX(), eyes - 4, owner.getZ());
		} else {
			setYRot((float)Math.toDegrees(Math.atan2(dx, dz)));
			setTarget(owner.getX() + 6 * dx, eyes, owner.getZ() + 6 * dz);
		}
	}

	@Override
	protected void defineSynchedData() {}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		if (tag.contains(TAG_ITEM)) stack = ItemStack.of(tag.getCompound(TAG_ITEM));
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		if (!stack.isEmpty()) tag.put(TAG_ITEM, stack.save(new CompoundTag()));
	}

	@Override
	public void tick() {
		if (!level().isClientSide && timeToLive-- < 0) {
			discard();
			if (!stack.isEmpty()) level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), stack));
			return;
		}
		setOldPosAndRot();
		moveSmoothly();
		if (level().isClientSide) level().addParticle(ParticleTypes.PORTAL, getX() + random.nextGaussian() * 0.3 - 0.15, getY() - 0.5 + random.nextGaussian() * 0.3 - 0.15,
				getZ() - random.nextGaussian() * 0.3 - 0.15, getDeltaMovement().x, getDeltaMovement().y, getDeltaMovement().z);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return true;
	}

	@Override
	public ItemStack getItem() {
		return stack.isEmpty()? new ItemStack(CurioContent.GOLDEN_EYE.get()) : stack;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}
}
