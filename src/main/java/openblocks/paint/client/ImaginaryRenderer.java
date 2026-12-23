package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.paint.ImaginaryBlock;
import openblocks.paint.ImaginaryBlockEntity;

public class ImaginaryRenderer implements BlockEntityRenderer<ImaginaryBlockEntity> {
	private static final RandomSource RANDOM = RandomSource.create(42);

	public ImaginaryRenderer(BlockEntityRendererProvider.Context ctx) {}

	private static ResourceLocation model(boolean pencil, ImaginaryBlock.Shape shape) {
		return OBRegistry.id("block/imaginary/" + (pencil? "pencil_" : "crayon_") + (shape == ImaginaryBlock.Shape.HALF_PANEL? "half" : shape.id));
	}

	static void registerModels(ModelEvent.RegisterAdditional evt) {
		for (ImaginaryBlock.Shape shape : ImaginaryBlock.Shape.values()) {
			evt.register(model(true, shape));
			evt.register(model(false, shape));
		}
	}

	@Override
	public void render(ImaginaryBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final Minecraft mc = Minecraft.getInstance();
		final BlockState state = be.getBlockState();
		if (mc.player == null || !(state.getBlock() instanceof ImaginaryBlock)) return;
		// aparece e some aos poucos, a cada quadro, como no original
		if (be.is(ImaginaryBlockEntity.Property.VISIBLE, mc.player)) be.visibility = Math.min(be.visibility + Config.imaginaryFadingSpeed, 1);
		else be.visibility = Math.max(be.visibility - Config.imaginaryFadingSpeed, 0);
		if (be.visibility <= 0) return;

		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(ImaginaryBlock.FACING).toYRot()));
		pose.translate(-0.5, -0.5, -0.5);
		final BakedModel model = mc.getModelManager().getModel(model(be.isPencil(), be.getShape()));
		final VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
		final int alpha = (int)(be.visibility * 255);
		for (int i = 0; i <= 6; i++)
			for (BakedQuad quad : model.getQuads(null, i == 6? null : Direction.from3DDataValue(i), RANDOM, ModelData.EMPTY, null))
				draw(out, pose.last(), quad.getVertices(), be.getColor(), alpha);
		pose.popPose();
	}

	/** Sem luz nem sombreamento: a normal para cima recebe sempre o brilho cheio. */
	private static void draw(VertexConsumer out, PoseStack.Pose pose, int[] data, int rgb, int alpha) {
		for (int v = 0; v < 4; v++) {
			final int o = v * IQuadTransformer.STRIDE;
			out.vertex(pose.pose(), Float.intBitsToFloat(data[o]), Float.intBitsToFloat(data[o + 1]), Float.intBitsToFloat(data[o + 2]))
					.color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha)
					.uv(Float.intBitsToFloat(data[o + IQuadTransformer.UV0]), Float.intBitsToFloat(data[o + IQuadTransformer.UV0 + 1]))
					.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
		}
	}
}
