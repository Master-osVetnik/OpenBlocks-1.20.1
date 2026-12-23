package openblocks.building.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import openblocks.OBRegistry;
import openblocks.building.MagnetEntity;

public class MagnetRenderer extends EntityRenderer<MagnetEntity> {
	private static final ResourceLocation TEXTURE = OBRegistry.id("textures/models/magnet.png");
	private final ModelPart model;

	public MagnetRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		final MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("magnet", CubeListBuilder.create().mirror()
				.texOffs(0, 0).addBox(-3, 0, -3, 6, 1, 6)
				.texOffs(0, 7).addBox(-2, 1, -2, 4, 1, 4)
				.texOffs(0, 12).addBox(-1, 2, -1, 2, 1, 2), PartPose.ZERO);
		model = LayerDefinition.create(mesh, 32, 32).bakeRoot();
	}

	@Override
	public void render(MagnetEntity magnet, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		pose.translate(0, magnet.getBbHeight() - 0.4, 0);
		pose.scale(2, 2, 2);
		model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(MagnetEntity entity) {
		return TEXTURE;
	}
}
