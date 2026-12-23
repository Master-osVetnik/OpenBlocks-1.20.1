package openblocks.building.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.building.CraneBackpackItem;
import openblocks.building.CraneRegistry;
import openblocks.building.MagnetEntity;
import org.joml.Vector3f;

/** Mochila-guindaste no corpo, o braço que acompanha a cabeça e o cabo até o imã. */
public class CraneModel extends HumanoidModel<LivingEntity> {
	private static final ResourceLocation TEXTURE = new ResourceLocation(CraneBackpackItem.TEXTURE);
	private static CraneModel instance;

	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		@Override
		public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
			return slot == EquipmentSlot.CHEST? instance() : original;
		}
	};

	private final ModelPart arm;

	private static CraneModel instance() {
		if (instance == null) instance = new CraneModel(createLayer().bakeRoot());
		return instance;
	}

	private CraneModel(ModelPart root) {
		super(root, RenderType::armorCutoutNoCull);
		arm = root.getChild("crane_arm");
	}

	private static LayerDefinition createLayer() {
		final MeshDefinition mesh = new MeshDefinition();
		// peças exigidas por HumanoidModel, sem nada para mostrar
		for (String name : List.of("head", "hat", "right_arm", "left_arm", "right_leg", "left_leg"))
			mesh.getRoot().addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
		mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, 0, -2, 8, 12, 8)
				.texOffs(32, 0).addBox(-1, -16, 6, 2, 24, 2), PartPose.ZERO);
		mesh.getRoot().addOrReplaceChild("crane_arm", CubeListBuilder.create().texOffs(0, 0).addBox(-1, 0, 1, 2, 2, 42), PartPose.offset(0, -16, 7));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
		body.render(pose, buffer, light, overlay, r, g, b, a);
		arm.setPos(0, crouching? -14.8F : -16, crouching? -0.15F : 7);
		arm.yRot = Mth.PI + head.yRot;
		arm.render(pose, buffer, light, overlay, r, g, b, a);
	}

	private static Vec3 lerp(LivingEntity e, float partial) {
		return new Vec3(Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ()));
	}

	/** Ponta de cima do imã em relação aos pés do jogador. */
	private static Vec3 magnetTop(MagnetEntity magnet, Vec3 feet, double offset, float partial) {
		return new Vec3(Mth.lerp(partial, magnet.xOld, magnet.getX()), Mth.lerp(partial, magnet.yOld, magnet.getY()) + magnet.getBbHeight() + offset, Mth.lerp(partial, magnet.zOld, magnet.getZ())).subtract(feet);
	}

	static void renderPlayer(RenderPlayerEvent.Post evt) {
		final Player player = evt.getEntity();
		if (!CraneBackpackItem.isWearing(player)) return;
		final MagnetEntity magnet = CraneRegistry.getMagnet(player);
		if (magnet == null) return;
		final float partial = evt.getPartialTick();
		final float body = (Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) + 90) * Mth.DEG_TO_RAD;
		final float head = (Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) + 90) * Mth.DEG_TO_RAD;
		final boolean sneaking = player.isCrouching();
		final double back = sneaking? 0 : -0.45;
		final double length = sneaking? 2 : 2.4;
		final Vec3 tip = new Vec3(back * Mth.cos(body) + length * Mth.cos(head), sneaking? 2.24 : 2.27, back * Mth.sin(body) + length * Mth.sin(head));
		final PoseStack pose = evt.getPoseStack();
		pose.pushPose();
		// o renderizador baixa quem está agachado; o imã não desce junto
		if (sneaking) pose.translate(0, 0.125, 0);
		drawCable(pose, evt.getMultiBufferSource(), magnetTop(magnet, lerp(player, partial), -0.1, partial), tip);
		pose.popPose();
	}

	/** Cabo listrado de amarelo e preto (era um par de linhas pontilhadas complementares). */
	private static void drawCable(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to) {
		final VertexConsumer buf = buffers.getBuffer(BuildingRenderTypes.CABLE);
		final Vec3 delta = to.subtract(from);
		final double length = delta.length();
		if (length < 1.0E-3) return;
		final Vector3f normal = delta.scale(1 / length).toVector3f();
		final int parts = Mth.clamp((int)(length / 0.08), 1, 512);
		for (int i = 0; i < parts; i++) {
			final int color = (i & 1) == 0? 0 : 255;
			for (int end = 0; end < 2; end++) {
				final Vec3 p = from.add(delta.scale((i + end) / (double)parts));
				buf.vertex(pose.last().pose(), (float)p.x, (float)p.y, (float)p.z).color(color, color, 0, 255).normal(pose.last().normal(), normal.x, normal.y, normal.z).endVertex();
			}
		}
	}

	static void renderFirstPerson(RenderLevelStageEvent evt) {
		if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
		final Minecraft mc = Minecraft.getInstance();
		if (!mc.options.getCameraType().isFirstPerson() || !(mc.getCameraEntity() instanceof Player player) || !CraneBackpackItem.isWearing(player)) return;
		final float partial = evt.getPartialTick();
		final Vec3 feet = lerp(player, partial);
		final Vec3 camera = evt.getCamera().getPosition();
		final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		final PoseStack pose = evt.getPoseStack();
		final float yaw = Mth.rotLerp(partial, player.yRotO, player.getYRot());
		pose.pushPose();
		pose.translate(feet.x - camera.x, feet.y - camera.y, feet.z - camera.z);

		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-yaw));
		pose.translate(0, player.getEyeHeight() + 1.6, -1);
		final ModelPart arm = instance().arm;
		arm.setPos(0, -16, 7);
		arm.yRot = 0;
		arm.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial), OverlayTexture.NO_OVERLAY);
		pose.popPose();

		final MagnetEntity magnet = CraneRegistry.getMagnet(player);
		if (magnet != null) {
			final float angle = (yaw + 90) * Mth.DEG_TO_RAD;
			drawCable(pose, buffers, magnetTop(magnet, feet, -0.05, partial), new Vec3(1.9 * Mth.cos(angle), player.getEyeHeight() + 0.6, 1.9 * Mth.sin(angle)));
		}
		pose.popPose();
		buffers.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
		buffers.endBatch(BuildingRenderTypes.CABLE);
	}
}
