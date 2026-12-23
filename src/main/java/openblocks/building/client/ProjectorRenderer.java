package openblocks.building.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.OBRegistry;
import openblocks.building.HeightMapData;
import openblocks.building.HeightMaps;
import openblocks.building.ProjectorBlockEntity;
import org.joml.Matrix4f;

/** Anéis giratórios do projetor e o mapa flutuando em cima; o cone faz parte do modelo do bloco ativo. */
public class ProjectorRenderer implements BlockEntityRenderer<ProjectorBlockEntity> {
	static final ResourceLocation INNER = OBRegistry.id("block/projector_spinner_inner");
	static final ResourceLocation OUTER = OBRegistry.id("block/projector_spinner_outer");

	public ProjectorRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(ProjectorBlockEntity projector, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final float spin = projector.getSpin(partial);
		renderPart(INNER, 360 * spin, projector, pose, buffers, light, overlay);
		renderPart(OUTER, outerAngle(spin), projector, pose, buffers, light, overlay);

		final int mapId = projector.getMapId();
		final HeightMapData data = HeightMaps.get(projector.getLevel(), mapId);
		if (data == null) return;
		pose.pushPose();
		pose.translate(0.5, 1, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(90 * projector.getRotation()));
		pose.translate(-0.5, 0, -0.5);
		final Matrix4f matrix = new Matrix4f(pose.last().pose());
		pose.popPose();
		LateRenderer.add(() -> HeightMapRenderer.render(mapId, data, matrix));
	}

	/** Amostras 0, 60, 120, 0, 60, 120 da armadura original: avança 120° e volta, duas vezes por volta. */
	private static float outerAngle(float spin) {
		final float t = spin * 2 % 1 * 3;
		return t < 2? 60 * t : 120 * (3 - t);
	}

	private static void renderPart(ResourceLocation model, float angle, ProjectorBlockEntity projector, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final Minecraft mc = Minecraft.getInstance();
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(angle));
		pose.translate(-0.5, 0, -0.5);
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), projector.getBlockState(), mc.getModelManager().getModel(model),
				1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
		pose.popPose();
	}
}
