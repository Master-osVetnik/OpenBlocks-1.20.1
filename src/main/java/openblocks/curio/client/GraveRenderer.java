package openblocks.curio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.curio.grave.GraveBlock;
import openblocks.curio.grave.GraveBlockEntity;

/** Nome gravado na lápide. */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity> {
	private final Font font;

	public GraveRenderer(BlockEntityRendererProvider.Context ctx) {
		font = ctx.getFont();
	}

	@Override
	public void render(GraveBlockEntity grave, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final BlockState state = grave.getBlockState();
		final String name = grave.getUsername();
		if (!(state.getBlock() instanceof GraveBlock) || name.isEmpty()) return;
		final float centerY = (state.getValue(GraveBlock.BASE)? 10 : 9) / 16f;
		final int width = font.width(name);
		final float scale = Math.min(0.5f / width, 0.02f);
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(-grave.getFront().toYRot()));
		pose.translate(-width * scale / 2, centerY - 0.5f + font.lineHeight * scale / 2, 0.5f - 14 / 16f + 0.001f);
		pose.scale(scale, -scale, scale);
		font.drawInBatch(name, 0, 0, 0xFF000000, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
		pose.popPose();
	}
}
