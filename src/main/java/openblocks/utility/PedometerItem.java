package openblocks.utility;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import openblocks.OBSounds;

/** Mede distância e velocidade; tudo fica só no cliente, como no original. */
public class PedometerItem extends Item {
	private static final Map<Entity, State> STATES = new WeakHashMap<>();

	public PedometerItem() {
		super(new Properties().stacksTo(1));
	}

	static class State {
		private boolean running;
		private double totalDistance;
		private int startTicks;
		private Vec3 startPos;
		private Vec3 prevPos;
		private int prevTime;
		private Vec3 lastCheckPos;
		private int lastCheckTime;
		private double currentSpeed;

		void init(Entity entity) {
			lastCheckPos = prevPos = startPos = entity.position();
			lastCheckTime = prevTime = startTicks = entity.tickCount;
			totalDistance = 0;
			currentSpeed = 0;
			running = true;
		}

		void update(Entity entity) {
			final Vec3 pos = entity.position();
			final double distance = pos.distanceTo(prevPos);
			final int ticks = entity.tickCount - prevTime;
			if (ticks == 0) return;
			currentSpeed = distance / ticks;
			totalDistance += distance;
			prevPos = pos;
			prevTime = entity.tickCount;
		}
	}

	private static State state(Entity entity) {
		return STATES.computeIfAbsent(entity, e -> new State());
	}

	private static void send(Player player, String key, Object... args) {
		player.sendSystemMessage(Component.translatable("openblocks.misc.pedometer." + key, args));
	}

	private static String speed(double distance, int ticks) {
		return speed(ticks == 0? 0 : distance / ticks);
	}

	private static String speed(double value) {
		return String.format(Locale.ROOT, "%.2f m/tick", value);
	}

	private static String distance(double value) {
		return String.format(Locale.ROOT, "%.0f m", value);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide) {
			final State state = state(player);
			if (player.isShiftKeyDown()) {
				state.running = false;
				send(player, "tracking_reset");
			} else if (state.running) show(player, state);
			else {
				state.init(player);
				send(player, "tracking_started");
			}
		} else level.playSound(null, player.blockPosition(), OBSounds.ITEM_PEDOMETER_USE.get(), SoundSource.PLAYERS, 1, 1);
		return InteractionResultHolder.success(player.getItemInHand(hand));
	}

	private static void show(Player player, State state) {
		final int total = state.prevTime - state.startTicks;
		final double straight = state.prevPos.distanceTo(state.startPos);
		final double lastDistance = state.prevPos.distanceTo(state.lastCheckPos);
		final int lastTime = state.prevTime - state.lastCheckTime;
		player.sendSystemMessage(Component.empty());
		send(player, "start_point", String.format(Locale.ROOT, "%.1f %.1f %.1f", state.startPos.x, state.startPos.y, state.startPos.z));
		send(player, "speed", speed(state.currentSpeed));
		send(player, "avg_speed", speed(state.totalDistance, total));
		send(player, "total_distance", distance(state.totalDistance));
		send(player, "straght_line_distance", distance(straight));
		send(player, "straigh_line_speed", speed(straight, total));
		send(player, "last_check_speed", speed(lastDistance, lastTime));
		send(player, "last_check_distance", distance(lastDistance));
		send(player, "last_check_time", lastTime);
		send(player, "total_time", total);
		state.lastCheckPos = state.prevPos;
		state.lastCheckTime = state.prevTime;
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (!level.isClientSide || slot >= 9) return;
		final State state = state(entity);
		if (state.running) state.update(entity);
	}
}
