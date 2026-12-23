package openblocks.utility.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.core.ColorMeta;
import openblocks.network.OBNetwork;
import openblocks.utility.ElevatorHandler;
import openblocks.utility.HangGliderEntity;
import openblocks.utility.IVarioController;
import openblocks.utility.SleepingBagItem;
import openblocks.utility.SlimalyzerItem;
import openblocks.utility.UtilityContent;

public final class UtilityClient {
	private UtilityClient() {}

	private static final String KEY_CATEGORY = "openblocks.keybind.category";
	private static final KeyMapping VARIO_SWITCH = new KeyMapping("openblocks.keybind.vario_switch", InputConstants.KEY_V, KEY_CATEGORY);
	private static final KeyMapping VARIO_UP = new KeyMapping("openblocks.keybind.vario_vol_up", InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
	private static final KeyMapping VARIO_DOWN = new KeyMapping("openblocks.keybind.vario_vol_down", InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);

	private static boolean wasJumping;
	private static boolean wasSneaking;

	public static void init(IEventBus bus) {
		HangGliderEntity.varioFactory = p -> p == Minecraft.getInstance().player? Vario.INSTANCE.acquire() : IVarioController.NULL;
		bus.addListener(UtilityClient::setup);
		bus.addListener(UtilityClient::registerRenderers);
		bus.addListener(UtilityClient::registerModels);
		bus.addListener(UtilityClient::blockColors);
		bus.addListener(UtilityClient::itemColors);
		bus.addListener(UtilityClient::keys);
		MinecraftForge.EVENT_BUS.addListener(UtilityClient::onInput);
		MinecraftForge.EVENT_BUS.addListener(UtilityClient::onRenderTick);
		MinecraftForge.EVENT_BUS.addListener(UtilityClient::onClientTick);
		// última prioridade: se outro mod cancelar o desenho, a matriz não fica desbalanceada
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, UtilityClient::beforePlayer);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, UtilityClient::afterPlayer);
	}

	private static void setup(FMLClientSetupEvent evt) {
		evt.enqueueWork(() -> {
			MenuScreens.register(UtilityContent.BIG_BUTTON_MENU.get(), BigButtonScreen::new);
			ItemProperties.register(UtilityContent.HANG_GLIDER.get(), OBRegistry.id("hidden"), (stack, level, entity, seed) -> HangGliderEntity.isHeldStackDeployed(entity, stack)? 1 : 0);
			ItemProperties.register(UtilityContent.SLIMALYZER.get(), OBRegistry.id("active"), (stack, level, entity, seed) -> SlimalyzerItem.isActive(stack)? 1 : 0);
			ItemProperties.register(UtilityContent.PEDOMETER.get(), OBRegistry.id("speed"), (stack, level, entity, seed) -> entity == null? 0 : (float)entity.position().distanceTo(new net.minecraft.world.phys.Vec3(entity.xOld, entity.yOld, entity.zOld)));
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
		evt.registerEntityRenderer(UtilityContent.HANG_GLIDER_ENTITY.get(), HangGliderRenderer::new);
		evt.registerBlockEntityRenderer(UtilityContent.FLAG_BE.get(), FlagRenderer::new);
	}

	private static void registerModels(ModelEvent.RegisterAdditional evt) {
		evt.register(FlagRenderer.MODEL);
	}

	private static void blockColors(RegisterColorHandlersEvent.Block evt) {
		for (Map<DyeColor, ? extends Supplier<? extends Block>> group : java.util.List.of(UtilityContent.ELEVATORS, UtilityContent.ROTATING_ELEVATORS, UtilityContent.FLAGS))
			group.forEach((color, block) -> evt.register((state, level, pos, tint) -> tint == 0? ColorMeta.of(color).rgb : -1, block.get()));
	}

	private static void itemColors(RegisterColorHandlersEvent.Item evt) {
		for (Map<DyeColor, ? extends Supplier<? extends Block>> group : java.util.List.of(UtilityContent.ELEVATORS, UtilityContent.ROTATING_ELEVATORS, UtilityContent.FLAGS))
			group.forEach((color, block) -> evt.register((stack, tint) -> tint == 0? ColorMeta.of(color).rgb : -1, block.get()));
	}

	private static void keys(RegisterKeyMappingsEvent evt) {
		evt.register(VARIO_SWITCH);
		evt.register(VARIO_UP);
		evt.register(VARIO_DOWN);
	}

	private static void onInput(MovementInputUpdateEvent evt) {
		final boolean jumping = evt.getInput().jumping;
		final boolean sneaking = evt.getInput().shiftKeyDown;
		if (jumping && !wasJumping) OBNetwork.sendToServer(new ElevatorHandler.MovementPacket(true));
		if (sneaking && !wasSneaking) OBNetwork.sendToServer(new ElevatorHandler.MovementPacket(false));
		wasJumping = jumping;
		wasSneaking = sneaking;
	}

	private static void onRenderTick(TickEvent.RenderTickEvent evt) {
		if (evt.phase == TickEvent.Phase.START && Minecraft.getInstance().level != null) HangGliderEntity.updateGliders();
	}

	private static void onClientTick(TickEvent.ClientTickEvent evt) {
		if (evt.phase != TickEvent.Phase.END) return;
		while (VARIO_SWITCH.consumeClick())
			if (Config.hanggliderEnableThermal) Vario.INSTANCE.toggle();
		while (VARIO_UP.consumeClick())
			Vario.INSTANCE.changeVolume(2);
		while (VARIO_DOWN.consumeClick())
			Vario.INSTANCE.changeVolume(-2);
	}

	private static void beforePlayer(RenderPlayerEvent.Pre evt) {
		evt.getPoseStack().pushPose();
		if (!(evt.getEntity() instanceof AbstractClientPlayer player)) return;
		if (player.isSleeping() && SleepingBagItem.isWearing(player)) {
			// o jogador dorme 11/16 acima do chão por causa da altura da cama
			evt.getPoseStack().translate(0, -0.6, 0);
		} else if (HangGliderEntity.isGliderDeployed(player)) {
			player.walkAnimation.update(0, 1);
			player.walkAnimation.update(0, 1);
			// deita o corpo em torno do eixo lateral dele; o giro do próprio corpo vem depois
			final float yaw = 180 - Mth.rotLerp(evt.getPartialTick(), player.yBodyRotO, player.yBodyRot);
			evt.getPoseStack().mulPose(Axis.YP.rotationDegrees(yaw));
			evt.getPoseStack().mulPose(Axis.XN.rotationDegrees(75));
			evt.getPoseStack().mulPose(Axis.YP.rotationDegrees(-yaw));
		}
	}

	private static void afterPlayer(RenderPlayerEvent.Post evt) {
		evt.getPoseStack().popPose();
	}
}
