package openblocks.curio.client;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import openblocks.curio.GoldenEggBlockEntity;

/** Ovo girando; nas etapas finais, também o fantasma crescente e os raios como os do dragão. */
public class GoldenEggRenderer implements BlockEntityRenderer<GoldenEggBlockEntity> {
	private static final float PHANTOM_SCALE = 1.5f;
	private static final Random RANDOM = new Random(432L);
	private static final RandomSource MODEL_RANDOM = RandomSource.create();
	private static final Direction[] FACES = { Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null };

	/** Camadas aditivas, sem iluminação. */
	private abstract static class Types extends RenderType {
		private Types() {
			super(null, null, null, 0, false, false, null, null);
		}

		static final RenderType PHANTOM = create("openblocks_egg_phantom", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 4096, false, true, CompositeState.builder()
				.setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(BLOCK_SHEET).setTransparencyState(LIGHTNING_TRANSPARENCY).createCompositeState(false));
		static final RenderType BEAMS = create("openblocks_egg_beams", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 8192, false, true, CompositeState.builder()
				.setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
	}

	public GoldenEggRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(GoldenEggBlockEntity egg, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final float rotation = egg.getRotation(partial);
		final float progress = Math.max(0, egg.getProgress(partial));
		final BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(egg.getBlockState());
		pose.pushPose();
		pose.translate(0.5, progress * GoldenEggBlockEntity.MAX_HEIGHT, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(rotation % 360));
		renderEgg(model, egg, pose, buffers.getBuffer(Sheets.cutoutBlockSheet()), 1, light, overlay);
		if (egg.getState().specialEffects) {
			final float scale = PHANTOM_SCALE * (0.2f + progress * 0.8f);
			pose.translate(0, -0.1f * progress, 0);
			pose.scale(scale, scale, scale);
			renderEgg(model, egg, pose, buffers.getBuffer(Types.PHANTOM), Math.min(1, 0.2f + 0.8f * progress), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
			renderStar(rotation, progress, pose, buffers.getBuffer(Types.BEAMS));
		}
		pose.popPose();
	}

	private static void renderEgg(BakedModel model, GoldenEggBlockEntity egg, PoseStack pose, VertexConsumer buffer, float alpha, int light, int overlay) {
		pose.pushPose();
		pose.translate(-0.5, 0, -0.5);
		for (Direction face : FACES) {
			MODEL_RANDOM.setSeed(0);
			for (BakedQuad quad : model.getQuads(egg.getBlockState(), face, MODEL_RANDOM))
				buffer.putBulkData(pose.last(), quad, 1, 1, 1, alpha, light, overlay, false);
		}
		pose.popPose();
	}

	private static float angle() {
		return RANDOM.nextFloat() * 360;
	}

	private static void renderStar(float rotation, float progress, PoseStack pose, VertexConsumer buffer) {
		pose.translate(0, 0.5, 0);
		pose.mulPose(Axis.of(new Vector3f(0.5f, 1, 0.5f).normalize()).rotationDegrees(rotation * -0.2f % 360));
		final float fade = progress > 0.8f? Math.min(1, (progress - 0.8f) / 0.2f) : 0;
		final int alpha = (int)(192 * (1 - fade));
		RANDOM.setSeed(432L);
		for (int i = 0; i < (progress + progress * progress) / 2 * 60; i++) {
			pose.mulPose(Axis.XP.rotationDegrees(angle()));
			pose.mulPose(Axis.YP.rotationDegrees(angle()));
			pose.mulPose(Axis.ZP.rotationDegrees(angle()));
			pose.mulPose(Axis.XP.rotationDegrees(angle()));
			pose.mulPose(Axis.YP.rotationDegrees(angle()));
			pose.mulPose(Axis.ZP.rotationDegrees(angle() + progress * 90));
			final float length = RANDOM.nextFloat() * 10 + 5 + fade * 10;
			final float width = RANDOM.nextFloat() * 2 + 1 + fade * 2;
			final float[][] base = { { -0.866f * width, -0.5f * width }, { 0.866f * width, -0.5f * width }, { 0, width } };
			final Matrix4f matrix = pose.last().pose();
			for (int side = 0; side < 3; side++) {
				final float[] a = base[side], b = base[(side + 1) % 3];
				buffer.vertex(matrix, 0, 0, 0).color(255, 255, 255, alpha).endVertex();
				buffer.vertex(matrix, a[0], length, a[1]).color(255, 0, 255, 0).endVertex();
				buffer.vertex(matrix, b[0], length, b[1]).color(255, 0, 255, 0).endVertex();
			}
		}
	}

	@Override
	public boolean shouldRenderOffScreen(GoldenEggBlockEntity egg) {
		return egg.getState().specialEffects;
	}
}
