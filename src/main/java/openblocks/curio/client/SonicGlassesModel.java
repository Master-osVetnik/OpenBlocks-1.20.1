package openblocks.curio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.OBRegistry;

/** Óculos com cornetas; só a cabeça tem peças. */
public class SonicGlassesModel extends HumanoidModel<LivingEntity> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(OBRegistry.id("sonic_glasses"), "main");

	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		private SonicGlassesModel model;

		@Override
		public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
			if (model == null) model = new SonicGlassesModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER));
			return model;
		}
	};

	private SonicGlassesModel(ModelPart root) {
		super(root);
	}

	static LayerDefinition createLayer() {
		final MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
		for (String part : new String[] { "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg" })
			mesh.getRoot().addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
		mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
				// armação
				.texOffs(0, 16).addBox(-5, -4, -5, 10, 1, 1)
				// orelhas
				.texOffs(0, 22).addBox(-6, -5, -1, 2, 3, 3).addBox(4, -5, -1, 2, 3, 3)
				// lentes
				.texOffs(0, 28).addBox(-3, -5, -5, 2, 3, 1).addBox(1, -5, -5, 2, 3, 1)
				// hastes
				.texOffs(0, 18).addBox(-5, -4, -4, 1, 1, 3).addBox(4, -4, -4, 1, 1, 3)
				// tubos
				.texOffs(10, 18).addBox(-5, -10, 0, 1, 5, 1).addBox(4, -10, 0, 1, 5, 1)
				// cornetas
				.texOffs(32, 0).addBox(-6, -11, -3, 3, 3, 3).addBox(3, -11, -3, 3, 3, 3)
				.texOffs(32, 6).addBox(-7, -12, -7, 5, 5, 4).addBox(2, -12, -7, 5, 5, 4)
				.texOffs(32, 15).addBox(-8, -13, -9, 7, 7, 2).addBox(1, -13, -9, 7, 7, 2), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
		pose.pushPose();
		pose.scale(1.2F, 1.2F, 1.2F);
		super.renderToBuffer(pose, buffer, light, overlay, r, g, b, a);
		pose.popPose();
	}
}
