package openblocks.curio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import openblocks.OBRegistry;
import openblocks.curio.LuggageEntity;

public class LuggageRenderer extends MobRenderer<LuggageEntity, LuggageRenderer.Model> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(OBRegistry.id("luggage"), "main");
	private static final ResourceLocation NORMAL = OBRegistry.id("textures/models/luggage.png");
	private static final ResourceLocation SPECIAL = OBRegistry.id("textures/models/luggage_special.png");
	private static final ResourceLocation CHARGE = new ResourceLocation("textures/entity/creeper/creeper_armor.png");

	public LuggageRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new Model(ctx.bakeLayer(LAYER)), 0.5F);
		addLayer(new RenderLayer<>(this) {
			@Override
			public void render(PoseStack pose, MultiBufferSource buffers, int light, LuggageEntity entity, float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
				if (!entity.isSpecial() || entity.isInvisible()) return;
				final float offset = (entity.tickCount + partial) * 0.01F;
				getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.energySwirl(CHARGE, offset % 1, offset % 1)), light, OverlayTexture.NO_OVERLAY, 0.5F, 0.5F, 0.5F, 1);
			}
		});
	}

	@Override
	public ResourceLocation getTextureLocation(LuggageEntity entity) {
		return entity.isSpecial()? SPECIAL : NORMAL;
	}

	/** Corpo, tampa e uma única perna desenhada 21 vezes. */
	static class Model extends EntityModel<LuggageEntity> {
		private final ModelPart lid;
		private final ModelPart body;
		private final ModelPart leg;
		private float limbSwing;
		private float limbAmount;

		Model(ModelPart root) {
			lid = root.getChild("lid");
			body = root.getChild("body");
			leg = root.getChild("leg");
		}

		static LayerDefinition createLayer() {
			final MeshDefinition mesh = new MeshDefinition();
			final PartDefinition root = mesh.getRoot();
			root.addOrReplaceChild("lid", CubeListBuilder.create().mirror().texOffs(0, 23).addBox(-8, -2, -8, 16, 2, 8), PartPose.offset(0, 13, 4));
			root.addOrReplaceChild("body", CubeListBuilder.create().mirror().texOffs(0, 0).addBox(-8, 0, -4, 16, 7, 8), PartPose.offset(0, 13, 0));
			root.addOrReplaceChild("leg", CubeListBuilder.create().mirror().texOffs(0, 41).addBox(-0.5F, 0, -0.5F, 1, 4, 1), PartPose.offset(0, 20, 0));
			return LayerDefinition.create(mesh, 128, 64);
		}

		@Override
		public void setupAnim(LuggageEntity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
			this.limbSwing = limbSwing;
			this.limbAmount = limbAmount;
			lid.xRot = Math.min(0, Mth.cos(limbSwing * 0.6662F) * 1.4F * limbAmount);
		}

		@Override
		public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
			lid.render(pose, buffer, light, overlay, r, g, b, a);
			body.render(pose, buffer, light, overlay, r, g, b, a);
			for (int x = -3; x <= 3; x++)
				for (int z = -1; z <= 1; z++) {
					leg.setPos(x * 2, 20, z * 2);
					leg.xRot = Mth.cos(limbSwing + x * z * 0.6662F) * 1.4F * limbAmount;
					leg.render(pose, buffer, light, overlay, r, g, b, a);
				}
		}
	}
}
