package openblocks.curio;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import openblocks.Config;
import openblocks.core.OBBlockEntity;

/** Gira cada vez mais rápido, sobe levantando blocos, cai, explode e deixa um Mini Me de quem o colocou. */
public class GoldenEggBlockEntity extends OBBlockEntity {
	private static final float SPEED_CHANGE_RATE = 0.1F;
	private static final int STAGE_CHANGE_TICK = 100;
	private static final int RISING_TIME = 400;
	private static final int FALLING_TIME = 10;
	private static final double STAGE_CHANGE_CHANCE = 0.8;
	public static final int MAX_HEIGHT = 5;
	private static final GameProfile MR_GLITCH = new GameProfile(UUID.fromString("d4d119aa-d410-488a-8734-0053577d4a1a"), null);

	public enum State {
		INERT(0, 0, false),
		ROTATING_SLOW(1, 0, false),
		ROTATING_MEDIUM(10, 0, false),
		ROTATING_FAST(50, 0, false),
		FLOATING(100, 1F / RISING_TIME, true),
		FALLING(150, -1F / FALLING_TIME, true),
		EXPLODING(666, 0, true);

		public final float rotationSpeed;
		public final float progressSpeed;
		public final boolean specialEffects;

		State(float rotationSpeed, float progressSpeed, boolean specialEffects) {
			this.rotationSpeed = rotationSpeed;
			this.progressSpeed = progressSpeed;
			this.specialEffects = specialEffects;
		}
	}

	private State state = State.INERT;
	private int tickCounter;
	private GameProfile owner;
	private final List<FlyingBlockEntity> blocks = new ArrayList<>();

	private float rotation;
	private float progress;
	private float rotationSpeed;
	private float progressSpeed;

	public GoldenEggBlockEntity(BlockPos pos, BlockState state) {
		super(CurioContent.GOLDEN_EGG_BE.get(), pos, state);
	}

	public State getState() {
		return state;
	}

	public float getRotation(float partial) {
		return rotation + rotationSpeed * partial;
	}

	public float getProgress(float partial) {
		return progress + progressSpeed * partial;
	}

	@Override
	public void tick() {
		if (level instanceof ServerLevel server) serverTick(server);
		else {
			rotationSpeed = (1 - SPEED_CHANGE_RATE) * rotationSpeed + SPEED_CHANGE_RATE * state.rotationSpeed;
			rotation += rotationSpeed;
			progressSpeed = (1 - SPEED_CHANGE_RATE) * progressSpeed + SPEED_CHANGE_RATE * state.progressSpeed;
			progress += progressSpeed;
		}
	}

	private void serverTick(ServerLevel server) {
		setChanged();
		switch (state) {
			case INERT, ROTATING_SLOW, ROTATING_MEDIUM, ROTATING_FAST -> {
				if (++tickCounter % STAGE_CHANGE_TICK == 0 && server.random.nextDouble() < STAGE_CHANGE_CHANCE) enter(State.values()[state.ordinal() + 1]);
			}
			case FLOATING -> {
				tickCounter--;
				if (Config.eggCanPickBlocks && server.random.nextInt(6) == 0) {
					final BlockPos target = worldPosition.offset(server.random.nextInt(20) - 10, server.random.nextInt(2) - 1, server.random.nextInt(20) - 10);
					if (server.isLoaded(target) && MovableBlocks.test(server, target)) pickUp(server, target);
				}
				if (tickCounter <= 0) enter(State.FALLING);
			}
			case FALLING -> {
				if (--tickCounter <= 0) enter(State.EXPLODING);
			}
			case EXPLODING -> {}
		}
	}

	/** Público para os testes e cenas pularem etapas. */
	public void enter(State next) {
		state = next;
		switch (next) {
			case FLOATING -> tickCounter = RISING_TIME;
			case FALLING -> {
				tickCounter = FALLING_TIME;
				dropBlocks();
			}
			case EXPLODING -> {
				explode();
				return;
			}
			default -> {}
		}
		sync();
	}

	private void pickUp(ServerLevel server, BlockPos pos) {
		final FlyingBlockEntity block = FlyingBlockEntity.pickUp(server, pos);
		if (block == null) return;
		block.setAirResistance(false);
		block.setDeltaMovement(0, 0.1, 0);
		// se a entidade for recusada, o bloco volta para o lugar como bloco ou item
		if (server.addFreshEntity(block)) blocks.add(block);
		else block.settle(server);
	}

	private void dropBlocks() {
		for (FlyingBlockEntity block : blocks) {
			block.setDeltaMovement(block.getDeltaMovement().x, -0.9, block.getDeltaMovement().z);
			block.setFalls(true);
			block.hurtMarked = true;
		}
		blocks.clear();
	}

	private void explode() {
		final Level level = this.level;
		final double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5;
		level.removeBlock(worldPosition, false);
		level.explode(null, x, y, z, 2, Level.ExplosionInteraction.BLOCK);
		final MiniMeEntity mini = new MiniMeEntity(CurioContent.MINI_ME.get(), level);
		mini.setOwner(owner != null? owner : MR_GLITCH, true);
		mini.moveTo(x, y, z, 0, 0);
		level.addFreshEntity(mini);
	}

	@Override
	public void onBroken() {
		dropBlocks();
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		dropBlocks();
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		if (!level.isClientSide && placer instanceof Player player) owner = player.getGameProfile();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putString("Stage", state.name());
		tag.putInt("Ticks", tickCounter);
		if (owner != null) tag.put("Owner", NbtUtils.writeGameProfile(new CompoundTag(), owner));
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		readSync(tag);
		tickCounter = tag.getInt("Ticks");
		owner = tag.contains("Owner", Tag.TAG_COMPOUND)? NbtUtils.readGameProfile(tag.getCompound("Owner")) : null;
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putString("Stage", state.name());
	}

	@Override
	protected void readSync(CompoundTag tag) {
		state = State.INERT;
		for (State s : State.values())
			if (s.name().equals(tag.getString("Stage"))) state = s;
	}

	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(worldPosition).inflate(16);
	}
}
