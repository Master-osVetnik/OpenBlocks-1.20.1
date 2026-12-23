package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.OBRegistry;
import openblocks.paint.PaintMixerBlockEntity;

/** A lata dentro do misturador, que chacoalha durante a mistura. */
public class PaintMixerRenderer implements BlockEntityRenderer<PaintMixerBlockEntity> {
	static final ResourceLocation CAN = OBRegistry.id("block/paint_mixer_can");
	private static final RandomSource RANDOM = RandomSource.create(42);
	/** Uma volta da animação original ("working") dura um segundo. */
	private static final float[] ANGLE = { -10, 10 };
	private static final float[] OFFSET_Y = { 0, 0.2F, 0, 0.3F, 0, 0.1F, 0, 0.3F, 0, 0.1F, 0, 0.2F };

	public PaintMixerRenderer(BlockEntityRendererProvider.Context ctx) {}

	private static float sample(float[] samples, float time) {
		final float position = time * samples.length;
		final int index = Mth.floor(position);
		return Mth.lerp(position - index, samples[index % samples.length], samples[(index + 1) % samples.length]);
	}

	@Override
	public void render(PaintMixerBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (!be.hasPaint() || be.getLevel() == null) return;
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - be.getFront().toYRot()));
		if (be.getProgress() > 0) {
			final float time = (be.getLevel().getGameTime() % 20 + partial) / 20;
			pose.translate(0, sample(OFFSET_Y, time), 0);
			pose.mulPose(Axis.YP.rotationDegrees(sample(ANGLE, time)));
		}
		pose.translate(-0.5, -0.5, -0.5);
		final BakedModel model = Minecraft.getInstance().getModelManager().getModel(CAN);
		final VertexConsumer out = buffers.getBuffer(Sheets.cutoutBlockSheet());
		final int color = be.getShownColor();
		for (int i = 0; i <= 6; i++)
			for (BakedQuad quad : model.getQuads(null, i == 6? null : Direction.from3DDataValue(i), RANDOM, ModelData.EMPTY, null)) {
				final int c = quad.isTinted()? color : 0xFFFFFF;
				out.putBulkData(pose.last(), quad, (c >> 16 & 0xFF) / 255F, (c >> 8 & 0xFF) / 255F, (c & 0xFF) / 255F, light, overlay);
			}
		pose.popPose();
	}
}
