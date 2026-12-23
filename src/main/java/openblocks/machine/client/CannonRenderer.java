package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import openblocks.machine.CannonBlockEntity;
import openblocks.machine.MachineContent;

public class CannonRenderer implements BlockEntityRenderer<CannonBlockEntity> {
	private static final int CURVE_POINTS = 200;

	private final CannonModel model;

	public CannonRenderer(BlockEntityRendererProvider.Context ctx) {
		model = new CannonModel(ctx.bakeLayer(CannonModel.LAYER));
	}

	@Override
	public void render(CannonBlockEntity cannon, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		model.render(pose, buffers, light, overlay, cannon.getPitch(), cannon.getYaw(), cannon.getTicksSinceLastFire());
		final LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && player.getMainHandItem().is(MachineContent.POINTER.get())) renderCurve(cannon.getMotion(), pose, buffers);
	}

	/** Trajetória do próximo tiro. */
	private static void renderCurve(Vec3 motion, PoseStack pose, MultiBufferSource buffers) {
		final VertexConsumer buffer = buffers.getBuffer(RenderType.lines());
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		Vec3 pos = Vec3.ZERO;
		for (int i = 1; i < CURVE_POINTS; i++) {
			motion = motion.add(0, -0.04, 0);
			final Vec3 next = pos.add(motion);
			final Vec3 normal = motion.normalize();
			for (Vec3 p : new Vec3[] { pos, next })
				buffer.vertex(pose.last().pose(), (float)p.x, (float)p.y, (float)p.z).color(0, 0, 0, 255).normal(pose.last().normal(), (float)normal.x, (float)normal.y, (float)normal.z).endVertex();
			pos = next;
		}
		pose.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(CannonBlockEntity cannon) {
		return true;
	}
}
