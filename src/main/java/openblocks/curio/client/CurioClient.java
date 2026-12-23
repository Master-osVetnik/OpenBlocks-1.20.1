package openblocks.curio.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentPanel;
import openblocks.curio.BrickManager;
import openblocks.curio.CurioContent;
import openblocks.curio.DevNullMenu;
import openblocks.curio.LuggageItem;
import openblocks.curio.LuggageMenu;
import openblocks.curio.flimflam.ExplosiveHandler;
import openblocks.curio.flimflam.LoreFlimFlam;
import openblocks.network.OBNetwork;

public final class CurioClient {
	private CurioClient() {}

	/** Sem tecla padrão: as teclas são registradas antes de a configuração (soSerious) ser lida. */
	private static final KeyMapping DROP_BRICK = new KeyMapping("openblocks.keybind.drop_brick", InputConstants.UNKNOWN.getValue(), "openblocks.keybind.category");

	public static void init(IEventBus bus) {
		bus.addListener(CurioClient::setup);
		bus.addListener(CurioClient::registerRenderers);
		bus.addListener(CurioClient::registerLayers);
		bus.addListener(CurioClient::registerModels);
		bus.addListener((RegisterKeyMappingsEvent evt) -> evt.register(DROP_BRICK));
		final IEventBus forge = MinecraftForge.EVENT_BUS;
		forge.addListener(CurioClient::onKey);
		forge.addListener(CurioClient::onMouse);
		forge.addListener(CurioClient::onTooltip);
		forge.addListener(CurioClient::onClientTick);
		forge.addListener(EventPriority.LOWEST, SoundEventsManager::onSound);
		forge.addListener(SoundEventsManager::onRender);
	}

	private static void setup(FMLClientSetupEvent evt) {
		evt.enqueueWork(() -> {
			MenuScreens.register(CurioContent.DEV_NULL_MENU.get(), DevNullScreen::new);
			MenuScreens.register(CurioContent.LUGGAGE_MENU.get(), LuggageScreen::new);
			// a versão "Clamped" limitaria o tamanho a 1
			final ItemPropertyFunction size = (stack, level, entity, seed) -> LuggageItem.getInventorySize(stack);
			ItemProperties.register(CurioContent.LUGGAGE.get(), OBRegistry.id("inventory"), size);
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
		evt.registerBlockEntityRenderer(CurioContent.GRAVE_BE.get(), GraveRenderer::new);
		evt.registerBlockEntityRenderer(CurioContent.TROPHY_BE.get(), TrophyRenderer::new);
		evt.registerBlockEntityRenderer(CurioContent.GOLDEN_EGG_BE.get(), GoldenEggRenderer::new);
		evt.registerEntityRenderer(CurioContent.LUGGAGE_ENTITY.get(), LuggageRenderer::new);
		evt.registerEntityRenderer(CurioContent.MINI_ME.get(), MiniMeRenderer::new);
		evt.registerEntityRenderer(CurioContent.GOLDEN_EYE_ENTITY.get(), ThrownItemRenderer::new);
		evt.registerEntityRenderer(CurioContent.FLYING_BLOCK.get(), FlyingBlockRenderer::new);
	}

	private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions evt) {
		evt.registerLayerDefinition(LuggageRenderer.LAYER, LuggageRenderer.Model::createLayer);
		evt.registerLayerDefinition(MiniMeRenderer.LAYER, MiniMeRenderer::createLayer);
		evt.registerLayerDefinition(SonicGlassesModel.LAYER, SonicGlassesModel::createLayer);
	}

	private static void registerModels(ModelEvent.RegisterAdditional evt) {
		DevNullRenderer.MODELS.forEach(evt::register);
		evt.register(TrophyRenderer.BASE);
	}

	// ---- teclas

	private static void onKey(InputEvent.Key evt) {
		if (evt.getAction() == InputConstants.PRESS && DROP_BRICK.matches(evt.getKey(), evt.getScanCode())) boo();
	}

	private static void onMouse(InputEvent.MouseButton.Post evt) {
		if (evt.getAction() == InputConstants.PRESS && DROP_BRICK.matchesMouse(evt.getButton())) boo();
	}

	private static void boo() {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && !Config.soSerious && (Config.fartTypying || mc.screen == null)) OBNetwork.sendToServer(new BrickManager.BooPacket());
	}

	private static void onClientTick(TickEvent.ClientTickEvent evt) {
		final Minecraft mc = Minecraft.getInstance();
		if (evt.phase == TickEvent.Phase.START) {
			if (mc.player != null) ExplosiveHandler.launch(mc.player);
		} else SoundEventsManager.tick();
	}

	/** Histórias escritas pela falcatrua "epic-lore". */
	private static void onTooltip(ItemTooltipEvent evt) {
		if (Config.loreDisplay <= 0) return;
		final CompoundTag display = evt.getItemStack().getTagElement(ItemStack.TAG_DISPLAY);
		if (display == null || !display.contains(LoreFlimFlam.TAG_NAME, Tag.TAG_LIST) || display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) return;
		if (Config.loreDisplay > 1 || Screen.hasAltDown()) {
			final ListTag lines = display.getList(LoreFlimFlam.TAG_NAME, Tag.TAG_STRING);
			for (int i = 0; i < lines.size(); i++)
				evt.getToolTip().add(Component.literal(lines.getString(i)).withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC));
		} else evt.getToolTip().add(Component.translatable("openblocks.misc.hidden_lore"));
	}

	// ---- telas

	private static class DevNullScreen extends OBScreen<DevNullMenu> {
		DevNullScreen(DevNullMenu menu, net.minecraft.world.entity.player.Inventory inv, Component title) {
			super(menu, inv, 176, 137, "item.openblocks.dev_null");
		}

		@Override
		protected void addComponents(BaseComposite root) {
			panel.setSlotRenderer(0, GuiComponentPanel.BIG_SLOT);
		}
	}

	private static class LuggageScreen extends OBScreen<LuggageMenu> {
		private final Component name;

		LuggageScreen(LuggageMenu menu, net.minecraft.world.entity.player.Inventory inv, Component title) {
			super(menu, inv, 176, menu.size > 27? 221 : 167, "openblocks.gui.luggage");
			this.name = title;
		}

		@Override
		public Component getTitle() {
			return name;
		}

		@Override
		protected void addComponents(BaseComposite root) {}

		@Override
		protected void renderLabels(net.minecraft.client.gui.GuiGraphics g, int mouseX, int mouseY) {
			g.drawString(font, name, (imageWidth - font.width(name)) / 2, titleLabelY, 0x404040, false);
			g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
		}
	}
}
