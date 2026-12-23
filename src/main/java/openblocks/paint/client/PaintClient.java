package openblocks.paint.client;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import openblocks.OBRegistry;
import openblocks.OpenBlocks;
import openblocks.core.OBBlock;
import openblocks.paint.CanvasBlock;
import openblocks.paint.CrayonGlassesItem;
import openblocks.paint.ImaginaryItem;
import openblocks.paint.PaintBrushItem;
import openblocks.paint.PaintCanBlockEntity;
import openblocks.paint.PaintCanItem;
import openblocks.paint.PaintContent;
import openblocks.paint.StencilItem;

public final class PaintClient {
	private PaintClient() {}

	public static void init(IEventBus bus) {
		bus.addListener(PaintClient::setup);
		bus.addListener(PaintClient::registerRenderers);
		bus.addListener(PaintClient::registerModels);
		bus.addListener(PaintClient::wrapModels);
		bus.addListener(PaintClient::blockColors);
		bus.addListener(PaintClient::itemColors);
		bus.addListener(SkyRenderer::registerShaders);
		MinecraftForge.EVENT_BUS.addListener(SkyRenderer::onStage);
		MinecraftForge.EVENT_BUS.addListener(SkyRenderer::onHighlight);
		MinecraftForge.EVENT_BUS.addListener(GlyphGrid::onHighlight);
	}

	private static void setup(FMLClientSetupEvent evt) {
		evt.enqueueWork(() -> {
			MenuScreens.register(PaintContent.PAINT_MIXER_MENU.get(), PaintMixerScreen::new);
			MenuScreens.register(PaintContent.DRAWING_TABLE_MENU.get(), DrawingTableScreen::new);
			ItemProperties.register(PaintContent.STENCIL.get(), OBRegistry.id("pattern"), (stack, level, entity, seed) -> StencilItem.getPattern(stack).ordinal());
			for (Item item : new Item[] { PaintContent.PENCIL.get(), PaintContent.CRAYON.get() })
				ItemProperties.register(item, OBRegistry.id("mode"), (stack, level, entity, seed) -> ImaginaryItem.getMode(stack).ordinal());
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
		evt.registerEntityRenderer(PaintContent.GLYPH_ENTITY.get(), GlyphRenderer::new);
		evt.registerBlockEntityRenderer(PaintContent.PAINT_MIXER_BE.get(), PaintMixerRenderer::new);
		evt.registerBlockEntityRenderer(PaintContent.IMAGINARY_BE.get(), ImaginaryRenderer::new);
		evt.registerBlockEntityRenderer(PaintContent.SKY_BE.get(), SkyRenderer::new);
	}

	private static void registerModels(ModelEvent.RegisterAdditional evt) {
		evt.register(PaintMixerRenderer.CAN);
		ImaginaryRenderer.registerModels(evt);
	}

	private static void wrapModels(ModelEvent.ModifyBakingResult evt) {
		evt.getModels().replaceAll((id, model) -> {
			if (!id.getNamespace().equals(OpenBlocks.MODID) || !(id instanceof ModelResourceLocation location)) return model;
			final boolean item = location.getVariant().equals("inventory");
			return switch (id.getPath()) {
				case "canvas", "canvas_glass" -> item? model : new CanvasModel(model);
				case "glyph" -> item? new GlyphModel(model) : model;
				default -> model;
			};
		});
	}

	private static void blockColors(RegisterColorHandlersEvent.Block evt) {
		final BlockColors colors = evt.getBlockColors();
		evt.register((state, level, pos, tint) -> {
			final int color = CanvasModel.colorOf(tint);
			if (color >= 0) return color;
			final BlockState painted = level == null || pos == null? null : CanvasBlock.painted(level, pos);
			return painted == null? -1 : colors.getColor(painted, level, pos, tint);
		}, PaintContent.CANVAS.get(), PaintContent.CANVAS_GLASS.get());
		evt.register((state, level, pos, tint) -> {
			final PaintCanBlockEntity can = tint == 1 && level != null && pos != null? OBBlock.getBE(level, pos, PaintCanBlockEntity.class) : null;
			return can == null? -1 : can.getColor();
		}, PaintContent.PAINT_CAN.get());
	}

	private static void itemColors(RegisterColorHandlersEvent.Item evt) {
		evt.register((stack, tint) -> tint == 1? PaintCanItem.getColor(stack) : -1, PaintContent.PAINT_CAN_ITEM.get());
		evt.register(PaintBrushItem::tint, PaintContent.PAINTBRUSH.get());
		evt.register((stack, tint) -> tint == 1 && ImaginaryItem.isCrayon(stack)? ImaginaryItem.getColor(stack) : -1, PaintContent.CRAYON.get());
		evt.register((stack, tint) -> CrayonGlassesItem.getGlassesColor(stack), PaintContent.CRAYON_GLASSES.get());
		evt.register((stack, tint) -> 0, PaintContent.GLYPH.get());
	}
}
