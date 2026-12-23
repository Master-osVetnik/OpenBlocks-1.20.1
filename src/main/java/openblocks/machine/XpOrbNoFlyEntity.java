package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

/** Orbe do chuveiro de XP: cai reto, sem perseguir o jogador. */
public class XpOrbNoFlyEntity extends ExperienceOrb implements IEntityAdditionalSpawnData {
	private static final int LIFETIME = 6000;

	public XpOrbNoFlyEntity(EntityType<? extends XpOrbNoFlyEntity> type, Level level) {
		super(type, level);
	}

	public XpOrbNoFlyEntity(Level level, double x, double y, double z, int value) {
		this(MachineContent.XP_ORB_NO_FLY.get(), level);
		setPos(x, y, z);
		this.value = value;
		setDeltaMovement(0, -0.1f * random.nextFloat(), 0);
	}

	@Override
	public void tick() {
		// substitui o tick do orbe comum: a perseguição ao jogador fica em campos privados dele
		baseTick();
		xo = getX();
		yo = getY();
		zo = getZ();
		if (isEyeInFluid(FluidTags.WATER)) {
			final Vec3 v = getDeltaMovement();
			setDeltaMovement(v.x * 0.99, Math.min(v.y + 5.0E-4, 0.06), v.z * 0.99);
		} else if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));
		if (level().getFluidState(blockPosition()).is(FluidTags.LAVA))
			setDeltaMovement((random.nextFloat() - random.nextFloat()) * 0.2f, 0.2f, (random.nextFloat() - random.nextFloat()) * 0.2f);
		if (!level().noCollision(getBoundingBox())) moveTowardsClosestSpace(getX(), (getBoundingBox().minY + getBoundingBox().maxY) / 2, getZ());
		move(MoverType.SELF, getDeltaMovement());
		float friction = 0.98f;
		if (onGround()) {
			final BlockPos below = getBlockPosBelowThatAffectsMyMovement();
			friction = level().getBlockState(below).getFriction(level(), below, this) * 0.98f;
		}
		setDeltaMovement(getDeltaMovement().multiply(friction, onGround()? -0.98 * 0.9 : 0.98, friction));
		if (tickCount >= LIFETIME && !level().isClientSide) discard();
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buffer) {
		buffer.writeVarInt(value);
	}

	@Override
	public void readSpawnData(FriendlyByteBuf buffer) {
		value = buffer.readVarInt();
	}
}
