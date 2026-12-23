package openblocks.curio;

import java.util.EnumSet;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import openblocks.core.BlockUtils;

/** Miniatura do dono: carrega-o nas costas e arranca flores e tochas. */
public class MiniMeEntity extends PathfinderMob {
	private static final EntityDataAccessor<CompoundTag> OWNER = SynchedEntityData.defineId(MiniMeEntity.class, EntityDataSerializers.COMPOUND_TAG);

	private int pickupCooldown;
	private boolean wasRidden;

	public MiniMeEntity(EntityType<? extends MiniMeEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		setPathfindingMalus(BlockPathTypes.WATER, -1);
		getNavigation().setCanFloat(true);
	}

	public static AttributeSupplier.Builder attributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.3);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new FloatGoal(this));
		goalSelector.addGoal(2, new PickupPlayerGoal());
		goalSelector.addGoal(3, new BreakBlockGoal());
		goalSelector.addGoal(4, new RandomStrollGoal(this, 1));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(OWNER, new CompoundTag());
	}

	// ---- dono

	public GameProfile getOwner() {
		final CompoundTag tag = entityData.get(OWNER);
		return tag.isEmpty()? null : NbtUtils.readGameProfile(tag);
	}

	/** Dados do dono como estão na sincronização; muda de objeto quando o dono muda. */
	public CompoundTag getOwnerTag() {
		return entityData.get(OWNER);
	}

	public void setOwner(GameProfile profile, boolean lookup) {
		entityData.set(OWNER, profile == null? new CompoundTag() : NbtUtils.writeGameProfile(new CompoundTag(), profile));
		// busca a pele do mesmo jeito que as cabeças de jogador
		if (lookup && profile != null) SkullBlockEntity.updateGameprofile(profile, found -> {
			if (found != null && level().getServer() != null) level().getServer().execute(() -> setOwner(found, false));
		});
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		if (level().isClientSide || name == null) return;
		final GameProfile owner = getOwner();
		if (owner == null || !name.getString().equalsIgnoreCase(owner.getName())) setOwner(new GameProfile(null, name.getString()), true);
	}

	// ---- mob

	@Override
	public void tick() {
		super.tick();
		if (pickupCooldown > 0) pickupCooldown--;
		if (isVehicle()) wasRidden = true;
		else if (wasRidden) {
			wasRidden = false;
			pickupCooldown = 1200;
		}
	}

	@Override
	public double getPassengersRidingOffset() {
		return getBbHeight() + 0.15;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean isBaby() {
		return true;
	}

	@Override
	public float getScale() {
		return 1;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (!getOwnerTag().isEmpty()) tag.put("Owner", getOwnerTag().copy());
		tag.putInt("pickupCooldown", pickupCooldown);
	}

	@Override
	public void load(CompoundTag tag) {
		// antes do nome, para não buscar o perfil de novo
		if (tag.contains("Owner", Tag.TAG_COMPOUND)) entityData.set(OWNER, tag.getCompound("Owner").copy());
		super.load(tag);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		pickupCooldown = tag.getInt("pickupCooldown");
	}

	private boolean canCarry(Player player) {
		final GameProfile owner = getOwner();
		return owner != null && player != null && player.isAlive() && !player.isPassenger() && !player.isSpectator() && player.getUUID().equals(owner.getId());
	}

	private final class PickupPlayerGoal extends Goal {
		private Player target;

		PickupPlayerGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (pickupCooldown > 0 || isVehicle() || !getNavigation().isDone()) return false;
			target = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(10), MiniMeEntity.this::canCarry).stream().findFirst().orElse(null);
			return target != null;
		}

		@Override
		public boolean canContinueToUse() {
			return isAlive() && !getNavigation().isDone() && canCarry(target);
		}

		@Override
		public void start() {
			getNavigation().moveTo(getNavigation().createPath(target.getX(), target.getY(), target.getZ(), 0), 1);
		}

		@Override
		public void stop() {
			getNavigation().stop();
			target = null;
		}

		@Override
		public void tick() {
			if (canCarry(target) && distanceTo(target) < 1) target.startRiding(MiniMeEntity.this);
		}
	}

	private final class BreakBlockGoal extends Goal {
		private BlockPos target;

		BreakBlockGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		private boolean canBreak(BlockPos pos) {
			final BlockState state = level().getBlockState(pos);
			return state.getBlock() instanceof FlowerBlock || state.is(Blocks.TORCH);
		}

		@Override
		public boolean canUse() {
			if (!getNavigation().isDone() || random.nextInt(4) != 0) return false;
			for (int i = 0; i < 20; i++) {
				final BlockPos pos = BlockPos.containing(getX() + random.nextInt(16) - 8, getY() + random.nextInt(3) - 1, getZ() + random.nextInt(16) - 8);
				if (!level().isLoaded(pos) || !canBreak(pos)) continue;
				target = pos;
				return true;
			}
			return false;
		}

		@Override
		public boolean canContinueToUse() {
			return isAlive() && !getNavigation().isDone() && target != null && canBreak(target);
		}

		@Override
		public void start() {
			getNavigation().moveTo(getNavigation().createPath(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0), 1);
		}

		@Override
		public void stop() {
			getNavigation().stop();
			target = null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (target == null || !(level() instanceof ServerLevel server) || !canBreak(target) || distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) >= 1) return;
			final BlockPos pos = target;
			target = null;
			BlockUtils.withFakePlayer(server, player -> !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, pos, server.getBlockState(pos), player)) && server.destroyBlock(pos, true, player));
		}
	}
}
