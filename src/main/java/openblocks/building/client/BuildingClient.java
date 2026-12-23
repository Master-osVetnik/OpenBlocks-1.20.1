package openblocks.building.client;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import openblocks.OBRegistry;
import openblocks.building.BuildingContent;
import openblocks.building.CraneControlItem;
import openblocks.building.GuideBlock;
import openblocks.building.GuideButtons;
import openblocks.building.GuidePlacedPacket;
import openblocks.building.HeightMaps;
import openblocks.building.InfoBookItem;
import openblocks.building.ShapeGenerators;

public final class BuildingClient {
	private BuildingClient() {}

	private static final Random RANDOM = new Random();
	private static int ticks;

	public static void init(IEventBus bus) {
		GuideBlock.greenFlame = BuildingClient::greenFlame;
		GuidePlacedPacket.handler = BuildingClient::placedTrail;
		InfoBookItem.openScreen = () -> Minecraft.getInstance().setScreen(new InfoBookScreen());
		bus.addListener(BuildingClient::setup);
		bus.addListener(BuildingClient::registerRenderers);
		bus.addListener(BuildingClient::registerModels);
		MinecraftForge.EVENT_BUS.addListener(BuildingClient::highlightButton);
		MinecraftForge.EVENT_BUS.addListener(LateRenderer::onStage);
		MinecraftForge.EVENT_BUS.addListener(CraneModel::renderPlayer);
		MinecraftForge.EVENT_BUS.addListener(CraneModel::renderFirstPerson);
		MinecraftForge.EVENT_BUS.addListener(CartographerRenderer::renderSelection);
		MinecraftForge.EVENT_BUS.addListener(BuildingClient::onLogout);
		MinecraftForge.EVENT_BUS.addListener(BuildingClient::onTick);
	}

	private static void setup(FMLClientSetupEvent evt) {
		evt.enqueueWork(() -> {
			MenuScreens.register(BuildingContent.PROJECTOR_MENU.get(), ProjectorScreen::new);
			MenuScreens.register(BuildingContent.DONATION_STATION_MENU.get(), DonationStationScreen::new);
			ItemProperties.register(BuildingContent.CRANE_CONTROL.get(), OBRegistry.id("lift"), (stack, level, entity, seed) -> CraneControlItem.liftState(stack, entity));
			ItemProperties.register(BuildingContent.CRANE_CONTROL.get(), OBRegistry.id("magnet"), (stack, level, entity, seed) -> CraneControlItem.magnetState(entity));
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
		evt.registerBlockEntityRenderer(BuildingContent.GUIDE_BE.get(), GuideRenderer::new);
		evt.registerBlockEntityRenderer(BuildingContent.BUILDER_GUIDE_BE.get(), GuideRenderer::new);
		evt.registerBlockEntityRenderer(BuildingContent.VILLAGE_HIGHLIGHTER_BE.get(), VillageHighlighterRenderer::new);
		evt.registerBlockEntityRenderer(BuildingContent.PROJECTOR_BE.get(), ProjectorRenderer::new);
		evt.registerEntityRenderer(BuildingContent.MAGNET.get(), MagnetRenderer::new);
		evt.registerEntityRenderer(BuildingContent.MOUNTED_BLOCK.get(), MountedBlockRenderer::new);
		evt.registerEntityRenderer(BuildingContent.CARTOGRAPHER_ENTITY.get(), CartographerRenderer::new);
	}

	private static void registerModels(ModelEvent.RegisterAdditional evt) {
		evt.register(ProjectorRenderer.INNER);
		evt.register(ProjectorRenderer.OUTER);
	}

	// ---- guias

	/** No lugar do contorno do bloco, só o do botão sob a mira. */
	private static void highlightButton(RenderHighlightEvent.Block evt) {
		final Minecraft mc = Minecraft.getInstance();
		final BlockPos pos = evt.getTarget().getBlockPos();
		final BlockState state = mc.level.getBlockState(pos);
		if (!(state.getBlock() instanceof GuideBlock guide)) return;
		evt.setCanceled(true);
		if (mc.player == null || !guide.areButtonsActive(mc.player)) return;
		final GuideButtons.Button button = GuideBlock.findButton(state, pos, evt.getTarget().getLocation());
		if (button == null) return;
		final Vec3 camera = evt.getCamera().getPosition();
		final AABB box = state.getValue(GuideBlock.ORIENTATION).toWorld(button.box()).move(pos).move(-camera.x, -camera.y, -camera.z);
		LevelRenderer.renderLineBox(evt.getPoseStack(), evt.getMultiBufferSource().getBuffer(RenderType.lines()), box, 0, 0, 0, 0.4F);
	}

	private static void greenFlame(Vec3 pos) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.options.particles().get() != ParticleStatus.ALL) return;
		final Particle flame = mc.particleEngine.createParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 0, 0, 0);
		if (flame != null) flame.setColor(0, 1, 1);
	}

	private static void placedTrail(GuidePlacedPacket msg) {
		final ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		final BlockPos a = msg.from(), b = msg.to();
		final BlockParticleOption block = new BlockParticleOption(ParticleTypes.BLOCK, msg.state());
		ShapeGenerators.line3D(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), (x, y, z) -> {
			for (int i = 0; i < 5; i++) {
				final double px = x + 0.5 + 0.3 * RANDOM.nextFloat(), py = y + 0.5 + 0.3 * RANDOM.nextFloat(), pz = z + 0.5 + 0.3 * RANDOM.nextFloat();
				level.addParticle(ParticleTypes.PORTAL, px, py, pz, 0, 0, 0);
				level.addParticle(block, px, py, pz, 0, 0, 0);
			}
		});
	}

	// ---- limpeza

	private static void onLogout(ClientPlayerNetworkEvent.LoggingOut evt) {
		HeightMaps.clearClient();
		HeightMapRenderer.clear();
	}

	private static void onTick(TickEvent.ClientTickEvent evt) {
		if (evt.phase == TickEvent.Phase.END && ++ticks % 40 == 0) GuideRenderer.releaseUnused();
	}
}
