package openblocks.utility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import openblocks.OBRegistry;
import openblocks.utility.HangGliderEntity;

public class HangGliderRenderer extends EntityRenderer<HangGliderEntity> {
	private static final float HALF_SIZE = 2.4f;
	private static final ResourceLocation TEXTURE = OBRegistry.id("textures/models/hang_glider.png");

	public HangGliderRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
	}

	@Override
	public boolean shouldRender(HangGliderEntity entity, Frustum frustum, double x, double y, double z) {
		return true;
	}

	@Override
	public void render(HangGliderEntity glider, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		final Player owner = glider.getPlayer();
		if (owner == null) return;
		final Minecraft mc = Minecraft.getInstance();
		final boolean firstPerson = owner == mc.player && mc.options.getCameraType().isFirstPerson();
		final boolean deployed = glider.isDeployed();
		if (firstPerson && !deployed) return;

		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, glider.yRotO, glider.getYRot())));
		if (firstPerson) pose.translate(0, 0.7, 0);
		else if (deployed) pose.translate(0, -0.5, -1.0);
		else pose.translate(0, 0.2, 0.3);
		if (!deployed) {
			pose.mulPose(Axis.XP.rotationDegrees(90));
			pose.scale(0.4f, 1, 0.4f);
		}
		final VertexConsumer buf = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
		vertex(buf, pose, HALF_SIZE, HALF_SIZE, 1, 1, light);
		vertex(buf, pose, -HALF_SIZE, HALF_SIZE, 0, 1, light);
		vertex(buf, pose, -HALF_SIZE, -HALF_SIZE, 0, 0, light);
		vertex(buf, pose, HALF_SIZE, -HALF_SIZE, 1, 0, light);
		pose.popPose();
	}

	private static void vertex(VertexConsumer buf, PoseStack pose, float x, float z, float u, float v, int light) {
		buf.vertex(pose.last().pose(), x, 0, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 1, 0).endVertex();
	}

	@Override
	public ResourceLocation getTextureLocation(HangGliderEntity entity) {
		return TEXTURE;
	}
}
