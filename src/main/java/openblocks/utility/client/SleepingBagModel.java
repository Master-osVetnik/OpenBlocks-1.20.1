package openblocks.utility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class SleepingBagModel extends Model {
	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		private SleepingBagModel model;

		@Override
		public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
			if (slot != EquipmentSlot.CHEST) return original;
			if (model == null) model = new SleepingBagModel(createLayer().bakeRoot());
			return model;
		}
	};

	private final ModelPart root;

	private SleepingBagModel(ModelPart root) {
		super(RenderType::armorCutoutNoCull);
		this.root = root;
	}

	private static LayerDefinition createLayer() {
		final MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("main", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-9, 0, -3, 18, 26, 7), PartPose.ZERO);
		mesh.getRoot().addOrReplaceChild("pillow", CubeListBuilder.create().texOffs(50, 0).mirror().addBox(-8, -9, 0, 8, 18, 1), PartPose.offsetAndRotation(0, 0, 3, 0, 0, (float)(Math.PI / 2)));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
		root.render(pose, buffer, light, overlay, r, g, b, a);
	}
}
