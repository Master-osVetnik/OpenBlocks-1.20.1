package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.data.ModelData;

final class ModelHelper {
	private ModelHelper() {}

	static void render(ResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final Minecraft mc = Minecraft.getInstance();
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
	}

	/** Gira em torno do centro do bloco. */
	static void rotateCentered(PoseStack pose, Axis axis, float degrees) {
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(axis.rotationDegrees(degrees));
		pose.translate(-0.5, -0.5, -0.5);
	}
}
