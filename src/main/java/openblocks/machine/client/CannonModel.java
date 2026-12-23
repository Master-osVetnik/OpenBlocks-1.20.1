package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import openblocks.OBRegistry;

public class CannonModel {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(OBRegistry.id("cannon"), "main");
	private static final ResourceLocation TEXTURE = OBRegistry.id("textures/models/cannon.png");
	/** Recuo do cano nos ticks depois do tiro. */
	private static final float[] RECOIL = { 0, 0.5f, 1, 0.9f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f, 0.3f, 0.2f, 0.1f, 0 };

	private final ModelPart body;
	private final ModelPart shooter;
	private final ModelPart base;
	private final ModelPart wheel;

	public CannonModel(ModelPart root) {
		body = root.getChild("body");
		shooter = root.getChild("shooter");
		base = root.getChild("base");
		wheel = root.getChild("wheel");
	}

	public static LayerDefinition createLayer() {
		final MeshDefinition mesh = new MeshDefinition();
		final PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -5, -3, 6, 6, 6), PartPose.offset(0, 11, 3));
		root.addOrReplaceChild("shooter", CubeListBuilder.create().texOffs(34, 0).addBox(-2, -4, 2, 4, 4, 6), PartPose.offset(0, 11, 3));
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(14, 19).addBox(-6, 0, -6, 12, 1, 12), PartPose.offset(0, 15, 0));
		root.addOrReplaceChild("wheel", CubeListBuilder.create().texOffs(0, 20).addBox(3, -3, -3, 1, 6, 6), PartPose.offset(0, 11, 3));
		return LayerDefinition.create(mesh, 64, 32);
	}

	public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double pitch, double yaw, int ticksSinceFire) {
		final VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
		pose.pushPose();
		pose.translate(0.5, 1, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees((float)(180 - yaw)));
		pose.mulPose(Axis.XP.rotationDegrees(180));

		final float ease = RECOIL[Mth.clamp(ticksSinceFire, 0, 12)];
		final float slide = -3 * ease;
		final float angle = (float)Math.toRadians(pitch);
		final float offset = ease * 4;
		shooter.y = 11 - slide * Mth.sin(angle);
		shooter.z = 3 + slide * Mth.cos(angle) - offset;
		body.z = 3 - offset;
		shooter.xRot = body.xRot = angle + ease / 2;
		body.render(pose, buffer, light, overlay);
		shooter.render(pose, buffer, light, overlay);
		base.render(pose, buffer, light, overlay);

		wheel.z = -offset;
		renderWheel(pose, buffer, light, overlay, 0, ease);
		renderWheel(pose, buffer, light, overlay, Mth.PI, -ease);
		pose.popPose();
	}

	/** Três caixas giradas de 30 em 30 graus fazem a roda. */
	private void renderWheel(PoseStack pose, VertexConsumer buffer, int light, int overlay, float side, float angle) {
		wheel.zRot = side;
		for (int i = 0; i < 3; i++) {
			wheel.x = -0.01f * i;
			wheel.xRot = angle + (float)Math.toRadians(30 * i);
			wheel.render(pose, buffer, light, overlay);
		}
	}
}
