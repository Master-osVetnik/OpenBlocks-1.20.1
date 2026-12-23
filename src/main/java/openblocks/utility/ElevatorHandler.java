package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import openblocks.Config;
import openblocks.OBSounds;
import openblocks.api.ElevatorCheckEvent;
import openblocks.api.IElevatorBlock;
import openblocks.api.IElevatorBlock.PlayerRotation;
import openblocks.core.BlockUtils;
import openblocks.core.XpUtils;

public final class ElevatorHandler {
	private ElevatorHandler() {}

	/** Cliente avisa que o jogador pulou ou agachou; todo o resto é decidido no servidor. */
	public record MovementPacket(boolean jump) {
		public MovementPacket(FriendlyByteBuf buf) {
			this(buf.readBoolean());
		}

		public void write(FriendlyByteBuf buf) {
			buf.writeBoolean(jump);
		}

		public void handle(ServerPlayer player) {
			onMovement(player, jump? Direction.UP : Direction.DOWN);
		}
	}

	private record Target(BlockPos pos, PlayerRotation rotation) {}

	private static boolean isPassable(Level level, BlockPos pos) {
		if (level.isEmptyBlock(pos)) return true;
		if (!Config.irregularBlocksArePassable) return false;
		final AABB aabb = BlockUtils.collisionBox(level, pos);
		return aabb == null || aabb.getSize() < 0.7;
	}

	private static boolean canTeleport(Player player, Level level, BlockPos pos) {
		final int height = Math.max(1, Mth.ceil(player.getBoundingBox().getYsize()));
		for (int dy = 0; dy < height; dy++)
			if (!isPassable(level, pos.above(dy))) return false;
		return true;
	}

	private static ElevatorCheckEvent check(Player player, Level level, BlockPos pos, BlockState state) {
		final ElevatorCheckEvent evt = new ElevatorCheckEvent(level, pos, state, player);
		if (state.getBlock() instanceof IElevatorBlock elevator) {
			evt.setColor(elevator.getColor(level, pos, state));
			evt.setRotation(elevator.getRotation(level, pos, state));
		}
		ElevatorRules.configureEvent(evt);
		MinecraftForge.EVENT_BUS.post(evt);
		return evt;
	}

	private static Target findLevel(Player player, Level level, DyeColor color, BlockPos start, Direction dir) {
		int blocksInTheWay = 0;
		BlockPos pos = start;
		for (int i = 0; i < Config.elevatorTravelDistance; i++) {
			pos = pos.relative(dir);
			if (!level.isLoaded(pos)) break;
			if (level.isEmptyBlock(pos)) continue;
			final BlockState state = level.getBlockState(pos);
			final ElevatorCheckEvent result = check(player, level, pos, state);
			if (result.isElevator() && result.getColor() == color && canTeleport(player, level, pos.above())) return new Target(pos, result.getRotation());
			if (Config.elevatorIgnoreBlocks) continue;
			switch (ElevatorRules.getActionForBlock(state)) {
				case ABORT -> {
					return null;
				}
				case INCREMENT -> {
					if (++blocksInTheWay > Config.elevatorMaxBlockPassCount) return null;
				}
				case IGNORE -> {}
			}
		}
		return null;
	}

	private static float getYaw(PlayerRotation rotation, float current) {
		return switch (rotation) {
			case EAST -> 90;
			case NORTH -> 0;
			case SOUTH -> 180;
			case WEST -> -90;
			case NONE -> current;
		};
	}

	private static boolean payXp(Player player, BlockPos target) {
		if (Config.elevatorXpDrainRatio == 0 || player.getAbilities().instabuild) return true;
		final int distance = (int)Math.abs(player.getY() - target.getY());
		final int needed = Mth.ceil(Config.elevatorXpDrainRatio * distance);
		if (XpUtils.getPlayerXP(player) < needed) return false;
		XpUtils.addPlayerXP(player, -needed);
		return true;
	}

	/** Retorna verdadeiro se o jogador foi teleportado. */
	public static boolean onMovement(ServerPlayer player, Direction dir) {
		if (player.isPassenger() || player.isSpectator()) return false;
		final Level level = player.level();
		final BlockPos pos = BlockPos.containing(player.getX(), Mth.floor(player.getBoundingBox().minY) - 1, player.getZ());
		final ElevatorCheckEvent here = check(player, level, pos, level.getBlockState(pos));
		if (!here.isElevator()) return false;
		final Target target = findLevel(player, level, here.getColor(), pos, dir);
		if (target == null || !payXp(player, target.pos)) return false;

		final double x = Config.elevatorCenter? target.pos.getX() + 0.5 : player.getX();
		final double z = Config.elevatorCenter? target.pos.getZ() + 0.5 : player.getZ();
		player.connection.teleport(x, target.pos.getY() + 1.1, z, getYaw(target.rotation, player.getYRot()), player.getXRot());
		level.playSound(null, player.blockPosition(), OBSounds.BLOCK_ELEVATOR_ACTIVATE.get(), SoundSource.BLOCKS, 1, 1);
		return true;
	}
}
