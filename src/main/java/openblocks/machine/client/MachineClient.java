package openblocks.machine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import openblocks.machine.LiquidSpray;
import openblocks.machine.MachineContent;

public final class MachineClient {
	private MachineClient() {}

	public static void init(IEventBus bus) {
		LiquidSpray.particleSetting = () -> Minecraft.getInstance().options.particles().get().getId();
		LiquidSpray.spawner = (level, fluid, x, y, z, scale, gravity, velocity) -> {
			if (level instanceof ClientLevel client) Minecraft.getInstance().particleEngine.add(new LiquidSprayParticle(client, fluid, x, y, z, scale, gravity, velocity));
		};
		bus.addListener(MachineClient::setup);
		bus.addListener(MachineClient::registerRenderers);
		bus.addListener(MachineClient::registerLayers);
		bus.addListener(MachineClient::registerModels);
		bus.addListener(PartsModels::install);
	}

	@SuppressWarnings("removal")
	private static void setup(FMLClientSetupEvent evt) {
		evt.enqueueWork(() -> {
			MenuScreens.register(MachineContent.XP_BOTTLER_MENU.get(), MachineScreens.XpBottler::new);
			MenuScreens.register(MachineContent.VACUUM_HOPPER_MENU.get(), MachineScreens.VacuumHopper::new);
			MenuScreens.register(MachineContent.SPRINKLER_MENU.get(), MachineScreens.Sprinkler::new);
			MenuScreens.register(MachineContent.AUTO_ANVIL_MENU.get(), MachineScreens.AutoAnvil::new);
			MenuScreens.register(MachineContent.AUTO_ENCHANTMENT_TABLE_MENU.get(), MachineScreens.AutoEnchantmentTable::new);
			MenuScreens.register(MachineContent.BLOCK_PLACER_MENU.get(), MachineScreens.BlockPlacer::new);
			MenuScreens.register(MachineContent.ITEM_DROPPER_MENU.get(), MachineScreens.ItemDropper::new);
			ItemBlockRenderTypes.setRenderLayer(MachineContent.XP_DRAIN.get(), RenderType.cutout());
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
		evt.registerEntityRenderer(MachineContent.XP_ORB_NO_FLY.get(), ExperienceOrbRenderer::new);
		evt.registerEntityRenderer(MachineContent.ITEM_PROJECTILE.get(), ItemEntityRenderer::new);
		evt.registerBlockEntityRenderer(MachineContent.TANK_BE.get(), TankRenderer::new);
		evt.registerBlockEntityRenderer(MachineContent.CANNON_BE.get(), CannonRenderer::new);
		evt.registerBlockEntityRenderer(MachineContent.FAN_BE.get(), MachineRenderers.Fan::new);
		evt.registerBlockEntityRenderer(MachineContent.SPRINKLER_BE.get(), MachineRenderers.Sprinkler::new);
		evt.registerBlockEntityRenderer(MachineContent.BEAR_TRAP_BE.get(), MachineRenderers.BearTrap::new);
		evt.registerBlockEntityRenderer(MachineContent.AUTO_ENCHANTMENT_TABLE_BE.get(), MachineRenderers.EnchantmentTable::new);
	}

	private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions evt) {
		evt.registerLayerDefinition(CannonModel.LAYER, CannonModel::createLayer);
	}

	private static void registerModels(ModelEvent.RegisterAdditional evt) {
		PartsModels.register(evt);
		evt.register(MachineItemRenderer.TANK_FRAME);
		evt.register(MachineRenderers.FAN_FRAME);
		evt.register(MachineRenderers.FAN_BLADES);
		evt.register(MachineRenderers.SPRAYER);
		evt.register(MachineRenderers.TRAP_MIDDLE);
		evt.register(MachineRenderers.TRAP_LEFT);
		evt.register(MachineRenderers.TRAP_RIGHT);
	}
}
