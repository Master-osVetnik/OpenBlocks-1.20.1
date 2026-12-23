package openblocks.test.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import openblocks.OpenBlocks;

/** Só com -Pcenas: cria um mundo plano, monta cada cena, fotografa em run-cenas/screenshots e fecha o jogo. */
@Mod.EventBusSubscriber(modid = OpenBlocks.MODID, value = Dist.CLIENT)
public final class Scenes {
	private static final String WANTED = System.getProperty("openblocks.cenas");

	/**
	 * Uma foto. "server" monta a cena no servidor (origem da cena já deslocada das outras); "client" roda alguns ticks
	 * depois, na thread do cliente (abrir telas, trocar câmera).
	 */
	record Scene(double camX, double camY, double camZ, float yaw, float pitch, int waitTicks, BiConsumer<ServerPlayer, BlockPos> server, Runnable client) {}

	static final Map<String, Scene> SCENES = new LinkedHashMap<>();

	/** A câmera fica em (x, y, z) relativo à origem; yaw 180 olha para o norte. O chão fica em y = -1. */
	static void scene(String name, double x, double y, double z, float yaw, float pitch, int wait, BiConsumer<ServerPlayer, BlockPos> server, Runnable client) {
		SCENES.put(name, new Scene(x, y, z, yaw, pitch, wait, server, client));
	}

	static void scene(String name, double x, double y, double z, float yaw, float pitch, BiConsumer<ServerPlayer, BlockPos> server) {
		scene(name, x, y, z, yaw, pitch, 60, server, () -> {});
	}

	private static final List<Runnable> LATER = new ArrayList<>();

	/** Dentro da montagem: roda no servidor 5 ticks depois, quando o cliente já recebeu os blocos e itens da cena. */
	static void later(Runnable action) {
		LATER.add(action);
	}

	private static List<Map.Entry<String, Scene>> queue;
	private static boolean worldRequested;
	private static int index;
	private static int timer;

	@SubscribeEvent
	public static void tick(TickEvent.ClientTickEvent evt) {
		if (WANTED == null || evt.phase != TickEvent.Phase.END) return;
		final Minecraft mc = Minecraft.getInstance();
		if (queue == null) {
			// uma classe por lote
			SceneList.register();
			MachineScenes.register();
			CurioScenes.register();
			PaintScenes.register();
			BuildingScenes.register();
			queue = new ArrayList<>();
			final List<String> wanted = List.of(WANTED.split(","));
			SCENES.entrySet().forEach(e -> {
				if (WANTED.equals("todas") || wanted.stream().anyMatch(w -> e.getKey().startsWith(w))) queue.add(e);
			});
		}
		if (!worldRequested) {
			if (!(mc.screen instanceof TitleScreen)) return;
			worldRequested = true;
			mc.options.renderDistance().set(4);
			mc.options.pauseOnLostFocus = false;
			mc.options.hideGui = false;
			mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
			final GameRules rules = new GameRules();
			rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
			rules.getRule(GameRules.RULE_FALL_DAMAGE).set(false, null);
			rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
			rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
			rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
			mc.createWorldOpenFlows().createFreshLevel("cenas" + System.currentTimeMillis(),
					new LevelSettings("cenas", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, new WorldDataConfiguration(DataPackConfig.DEFAULT, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS)),
					new WorldOptions(42, false, false),
					access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
			return;
		}
		final IntegratedServer server = mc.getSingleplayerServer();
		if (mc.player == null || server == null || server.getPlayerList().getPlayers().isEmpty()) return;
		if (index >= queue.size()) {
			if (timer++ > 5) mc.stop();
			return;
		}
		final Scene scene = queue.get(index).getValue();
		if (timer == 0) {
			mc.setScreen(null);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			final BlockPos origin = new BlockPos(index * 100, -60, 0);
			server.execute(() -> {
				final ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				final ServerLevel level = player.serverLevel();
				level.setDayTime(6000);
				// a tela da cena anterior foi fechada só no cliente; sem isto ele ignoraria mudanças na armadura
				player.closeContainer();
				player.setGameMode(GameType.CREATIVE);
				player.setHealth(20);
				player.getInventory().clearContent();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, origin.getX() + scene.camX, origin.getY() + scene.camY, origin.getZ() + scene.camZ, scene.yaw, scene.pitch);
			});
		}
		timer++;
		// só monta a cena depois que o cliente recebeu os chunks do lugar novo
		if (timer == 25) {
			final String name = queue.get(index).getKey();
			final BlockPos origin = new BlockPos(index * 100, -60, 0);
			server.execute(() -> {
				final ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				try {
					scene.server.accept(player, origin);
				} catch (Throwable t) {
					OpenBlocks.LOG.error("CENA {} falhou", name, t);
				}
			});
		}
		if (timer == 30) server.execute(() -> {
			LATER.forEach(Runnable::run);
			LATER.clear();
		});
		if (timer == 35) scene.client.run();
		if (timer == 35 + scene.waitTicks) {
			final String name = queue.get(index).getKey();
			Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OpenBlocks.LOG.info("CENA {}: {}", name, msg.getString()));
		}
		if (timer >= 40 + scene.waitTicks) {
			timer = 0;
			index++;
		}
	}
}
