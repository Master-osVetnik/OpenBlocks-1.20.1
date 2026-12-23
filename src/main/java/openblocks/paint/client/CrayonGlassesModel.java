package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.LivingEntity;

/** Óculos de giz vestidos: a armação leva a cor do giz e os riscos das lentes, na metade de baixo da textura, não. */
public class CrayonGlassesModel extends HumanoidModel<LivingEntity> {
	private static CrayonGlassesModel instance;

	private final ModelPart lenses;
	private int color;

	private CrayonGlassesModel(ModelPart root) {
		super(root);
		lenses = root.getChild("lenses");
	}

	private static ModelPart createRoot() {
		final CubeDeformation size = new CubeDeformation(1);
		final MeshDefinition mesh = HumanoidModel.createMesh(size, 0);
		mesh.getRoot().addOrReplaceChild("lenses", CubeListBuilder.create().texOffs(0, 32).addBox(-4, -8, -4, 8, 8, 8, size), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64).bakeRoot();
	}

	public static CrayonGlassesModel get(int color) {
		if (instance == null) instance = new CrayonGlassesModel(createRoot());
		instance.color = color;
		return instance;
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
		super.renderToBuffer(pose, out, light, overlay, r * (color >> 16 & 0xFF) / 255F, g * (color >> 8 & 0xFF) / 255F, b * (color & 0xFF) / 255F, a);
		lenses.copyFrom(head);
		lenses.visible = head.visible;
		// filhotes têm a cabeça em outra escala, tratada só pelo modelo base
		if (!young) lenses.render(pose, out, light, overlay, r, g, b, a);
	}
}
