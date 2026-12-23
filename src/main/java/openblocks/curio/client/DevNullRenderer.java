package openblocks.curio.client;

import java.util.List;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.curio.DevNullItem;

/** Molduras encolhendo uma dentro da outra, com o item guardado no meio (DevNullItemOverride). */
public class DevNullRenderer extends BlockEntityWithoutLevelRenderer {
	private static final ResourceLocation FRAME_2D = OBRegistry.id("block/dev_null_2d");
	private static final ResourceLocation FULL_2D = OBRegistry.id("block/dev_null_2d_overflow");
	private static final ResourceLocation FRAME_3D = OBRegistry.id("block/dev_null_3d");
	private static final ResourceLocation FULL_3D = OBRegistry.id("block/dev_null_3d_overflow");
	static final List<ResourceLocation> MODELS = List.of(FRAME_2D, FULL_2D, FRAME_3D, FULL_3D);

	private static final float SCALE = 0.875f;

	public static final IClientItemExtensions ITEM = new IClientItemExtensions() {
		private DevNullRenderer renderer;

		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			if (renderer == null) renderer = new DevNullRenderer();
			return renderer;
		}
	};

	private DevNullRenderer() {
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	private static BakedModel model(ResourceLocation id) {
		return Minecraft.getInstance().getModelManager().getModel(id);
	}

	private static float scale(int depth) {
		return (float)Math.pow(SCALE, depth);
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final DevNullItem.Contents contents = DevNullItem.getContents(stack);
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		if (ctx == ItemDisplayContext.GUI) renderGui(stack, contents, pose, buffers, light, overlay);
		else renderWorld(stack, contents, ctx, pose, buffers, light, overlay);
		pose.popPose();
	}

	private static void renderGui(ItemStack stack, DevNullItem.Contents contents, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		// no limite, a moldura "cheia" entra além das cinco normais
		final int frames = contents.depth() >= DevNullItem.STACK_LIMIT? DevNullItem.STACK_LIMIT + 1 : contents.depth();
		for (int i = 0; i < frames; i++) {
			pose.pushPose();
			pose.scale(scale(i), scale(i), 1);
			// um fio para a frente, para a moldura de dentro não brigar com a de fora
			pose.translate(0, 0, i * 0.002);
			items.render(stack, ItemDisplayContext.GUI, false, pose, buffers, light, overlay, model(i == DevNullItem.STACK_LIMIT? FULL_2D : FRAME_2D));
			pose.popPose();
		}
		final ItemStack inner = contents.stack();
		if (inner.isEmpty()) return;

		final BakedModel innerModel = items.getModel(inner, null, null, 0);
		final boolean swapLight = innerModel.usesBlockLight() && buffers instanceof MultiBufferSource.BufferSource;
		if (swapLight) {
			((MultiBufferSource.BufferSource)buffers).endBatch();
			Lighting.setupFor3DItems();
		}
		pose.pushPose();
		pose.scale(scale(contents.depth()), scale(contents.depth()), 1);
		pose.translate(0, 0, 0.02);
		items.render(inner, ItemDisplayContext.GUI, false, pose, buffers, light, overlay, innerModel);
		pose.popPose();
		if (swapLight) {
			((MultiBufferSource.BufferSource)buffers).endBatch();
			Lighting.setupForFlatItems();
		}

		if (inner.getCount() > 1) {
			final Font font = Minecraft.getInstance().font;
			final String text = Integer.toString(inner.getCount());
			pose.pushPose();
			pose.translate(-0.5, 0.5, 1);
			pose.scale(1 / 16f, -1 / 16f, 1 / 16f);
			font.drawInBatch(text, 17 - font.width(text), 9, Config.devNullCountColor, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
			pose.popPose();
		}
	}

	private static void renderWorld(ItemStack stack, DevNullItem.Contents contents, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		// no limite, a moldura "cheia" entra além das cinco normais
		final int frames = contents.depth() >= DevNullItem.STACK_LIMIT? DevNullItem.STACK_LIMIT + 1 : contents.depth();
		final boolean left = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
		final ItemStack inner = contents.stack();
		// segura-se do jeito do item guardado; vazio, do jeito de um bloco
		final BakedModel innerModel = inner.isEmpty()? null : items.getModel(inner, null, null, 0);
		final BakedModel posed = innerModel == null? model(FRAME_3D) : innerModel;
		final BakedModel transformed = posed.applyTransform(ctx, pose, left);
		for (int i = 0; i < frames; i++) {
			pose.pushPose();
			pose.scale(scale(i), scale(i), scale(i));
			items.render(stack, ItemDisplayContext.NONE, left, pose, buffers, light, overlay, model(i == DevNullItem.STACK_LIMIT? FULL_3D : FRAME_3D));
			pose.popPose();
		}
		if (innerModel == null) return;
		pose.pushPose();
		final float s = scale(contents.depth());
		pose.scale(s, s, s);
		items.render(inner, ItemDisplayContext.NONE, left, pose, buffers, light, overlay, transformed);
		pose.popPose();
	}
}
