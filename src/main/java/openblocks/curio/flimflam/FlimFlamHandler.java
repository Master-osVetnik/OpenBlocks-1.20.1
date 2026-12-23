package openblocks.curio.flimflam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.api.FlimFlam;
import openblocks.api.IFlimFlamAction;
import openblocks.curio.CurioContent;

/** Sorte dos jogadores e sorteio das falcatruas. */
public final class FlimFlamHandler {
	private FlimFlamHandler() {}

	private static final int LUCK_MARGIN = -30;
	private static final int EFFECT_DELAY = 20 * 15;
	private static final String TAG_LUCK = "openblocks:luck";
	private static final Random RANDOM = new Random();

	private static final Map<String, FlimFlam> REGISTRY = new LinkedHashMap<>();
	private static Set<String> configList;

	/** O que não é salvo com o jogador. */
	private static final class State {
		int cooldown;
		boolean forceNext;
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	// ---- registro

	public static FlimFlam register(String name, int cost, int weight, IFlimFlamAction action) {
		final FlimFlam result = new FlimFlam(name, cost, weight, action);
		REGISTRY.put(name, result);
		return result;
	}

	public static Collection<FlimFlam> all() {
		return Collections.unmodifiableCollection(REGISTRY.values());
	}

	public static FlimFlam byName(String name) {
		return REGISTRY.get(name);
	}

	public static void init() {
		register("inventory-shuffle", -50, 100, FlimFlams::inventoryShuffle).markSafe();
		register("useless-tool", -125, 50, FlimFlams::uselessTool).markSafe();
		register("bane", -125, 100, FlimFlams::bane).markSafe();
		register("epic-lore", -10, 100, LoreFlimFlam::execute).markSafe();
		register("living-rename", -10, 100, FlimFlams::rename).markSafe();
		register("squid", -75, 50, FlimFlams::squid).markSafe();
		register("sheep-dye", -5, 50, FlimFlams::sheepDye).markSafe();
		register("invisible-mobs", -25, 10, FlimFlams::invisibleMobs).markSafe();
		register("sound", -5, 150, FlimFlams::sound).markSilent().markSafe();

		register("snowballs", -50, 50, FlimFlams::snowballs);
		register("teleport", -100, 30, FlimFlams::teleport);
		register("mount", -150, 25, FlimFlams::mount);
		register("encase", -50, 50, FlimFlams::encase).setRange(Integer.MIN_VALUE, -300);
		register("creepers", -60, 50, FlimFlams::creepers);
		register("disarm", -50, 50, FlimFlams::disarm);
		register("effect", -75, 75, FlimFlams::effect);
		register("skyblock", -100, 150, FlimFlams::skyblock).setRange(Integer.MIN_VALUE, -400);
		Config.onReload(FlimFlamHandler::reloadList);
	}

	/** A lista da configuração é conferida de novo no próximo uso. */
	public static void reloadList() {
		configList = null;
	}

	static boolean isBlacklisted(FlimFlam effect) {
		if (Config.safeFlimFlams && !effect.isSafe()) return true;
		if (configList == null) {
			final Set<String> names = new HashSet<>();
			for (String s : Config.flimFlamList)
				if (REGISTRY.containsKey(s)) names.add(s);
				else OpenBlocks.LOG.warn("Trying to blacklist unknown flimflam name '{}'", s);
			configList = names;
		}
		return Config.flimFlamWhitelist ^ configList.contains(effect.name);
	}

	// ---- sorte

	public static int getLuck(Player player) {
		return player.getPersistentData().getInt(TAG_LUCK);
	}

	public static int modifyLuck(Player player, int amount) {
		final int luck = getLuck(player) + amount;
		player.getPersistentData().putInt(TAG_LUCK, luck);
		return luck;
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static int armorLevel(Player player) {
		int sum = 0;
		for (ItemStack stack : player.getArmorSlots())
			sum += stack.getEnchantmentLevel(CurioContent.FLIM_FLAM.get());
		return sum;
	}

	public static void onHurt(LivingHurtEvent evt) {
		if (!Config.flimFlamEnchantmentEnabled || !(evt.getEntity() instanceof ServerPlayer target)) return;
		if (!(evt.getSource().getEntity() instanceof ServerPlayer source) || source == target) return;
		// a armadura vale menos porque pode somar mais níveis
		final int diff = armorLevel(target) / 3 - source.getMainHandItem().getEnchantmentLevel(CurioContent.FLIM_FLAM.get());
		if (diff == 0) return;
		final ServerPlayer victim = diff > 0? source : target;
		final State state = state(victim);
		for (int i = Math.abs(diff); i > 0; i--) {
			final int roll = RANDOM.nextInt(20) + 1;
			if (roll == 20) state.forceNext = true;
			modifyLuck(victim, -roll);
		}
		if (getLuck(victim) < LUCK_MARGIN) state.forceNext = true;
	}

	public static void onPlayerTick(TickEvent.PlayerTickEvent evt) {
		if (evt.phase == TickEvent.Phase.START && Config.flimFlamEnchantmentEnabled && evt.player instanceof ServerPlayer player && player.isAlive()) deliverKarma(player);
	}

	/** Próximo {@link #deliverKarma} acontece com certeza. */
	public static void forceNext(ServerPlayer player) {
		state(player).forceNext = true;
	}

	private static boolean canFlimFlam(ServerPlayer player) {
		final State state = state(player);
		if (state.forceNext) {
			state.forceNext = false;
			state.cooldown = EFFECT_DELAY;
			return true;
		}
		final int luck = getLuck(player);
		if (luck > -LUCK_MARGIN || state.cooldown-- > 0) return false;
		state.cooldown = EFFECT_DELAY;
		return RANDOM.nextDouble() < 0.75 * 2 * Math.abs(Math.atan(luck / 250.0) / Math.PI);
	}

	public static void deliverKarma(ServerPlayer player) {
		if (!canFlimFlam(player)) return;
		final int luck = getLuck(player);
		final List<FlimFlam> selected = new ArrayList<>();
		int totalWeight = 0;
		for (FlimFlam effect : REGISTRY.values())
			if (effect.canApply(luck) && !isBlacklisted(effect)) {
				selected.add(effect);
				totalWeight += effect.weight;
			}
		Collections.shuffle(selected);
		while (!selected.isEmpty()) {
			final int wanted = RANDOM.nextInt(Math.max(1, totalWeight));
			int current = 0;
			for (Iterator<FlimFlam> it = selected.iterator(); it.hasNext();) {
				final FlimFlam effect = it.next();
				current += effect.weight;
				if (wanted > current) continue;
				try {
					if (effect.action.execute(player)) {
						modifyLuck(player, -effect.cost);
						OpenBlocks.LOG.debug("Player {} flim-flammed with {}, current luck: {}", player, effect.name, getLuck(player));
						if (!effect.isSilent()) player.sendSystemMessage(Component.translatable("openblocks.flim_flammed"));
						return;
					}
				} catch (Exception e) {
					OpenBlocks.LOG.warn("Error during flimflam '{}' execution", effect.name, e);
				}
				totalWeight -= effect.weight;
				it.remove();
				break;
			}
		}
	}
}
