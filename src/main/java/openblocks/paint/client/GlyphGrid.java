package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderHighlightEvent;
import openblocks.paint.GlyphItem;

/** Grade de 16x16 sobre a parede e o quadrado que a letra vai ocupar, com uma letra na mão. */
final class GlyphGrid {
	private GlyphGrid() {}

	private static final int GRAY = 0x80;
	/** Afasta o desenho da parede para não brigar com ela. */
	private static final double LIFT = 0.004;

	static void onHighlight(RenderHighlightEvent.Block evt) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof GlyphItem)) return;
		final Direction side = evt.getTarget().getDirection();
		if (side.getAxis() == Direction.Axis.Y) return;
		final BlockPos pos = evt.getTarget().getBlockPos();
		final Vec3 hit = evt.getTarget().getLocation().subtract(Vec3.atLowerCornerOf(pos));
		final boolean alongZ = side.getAxis() == Direction.Axis.X;
		final Vec3 across = alongZ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		final double depth = (alongZ? hit.x : hit.z) + (side.getAxisDirection() == Direction.AxisDirection.POSITIVE? LIFT : -LIFT);

		final PoseStack pose = evt.getPoseStack();
		final Vec3 camera = evt.getCamera().getPosition();
		pose.pushPose();
		pose.translate(pos.getX() - camera.x + (alongZ? depth : 0), pos.getY() - camera.y, pos.getZ() - camera.z + (alongZ? 0 : depth));
		final PoseStack.Pose last = pose.last();
		final VertexConsumer lines = evt.getMultiBufferSource().getBuffer(RenderType.lines());
		for (int i = 0; i <= 16; i++) {
			line(lines, last, across.scale(i / 16.0), across.scale(i / 16.0).add(0, 1, 0));
			line(lines, last, new Vec3(0, i / 16.0, 0), across.add(0, i / 16.0, 0));
		}
		final double u = Math.floor((alongZ? hit.z : hit.x) * 16 - 4) / 16;
		final double v = Math.floor(hit.y * 16 - 4) / 16;
		final VertexConsumer quads = evt.getMultiBufferSource().getBuffer(RenderType.debugQuads());
		corner(quads, last, across, u, v);
		corner(quads, last, across, u + 0.5, v);
		corner(quads, last, across, u + 0.5, v + 0.5);
		corner(quads, last, across, u, v + 0.5);
		pose.popPose();
	}

	private static void line(VertexConsumer out, PoseStack.Pose pose, Vec3 from, Vec3 to) {
		final Vec3 dir = to.subtract(from).normalize();
		for (Vec3 p : new Vec3[] { from, to })
			out.vertex(pose.pose(), (float)p.x, (float)p.y, (float)p.z).color(GRAY, GRAY, GRAY, GRAY).normal(pose.normal(), (float)dir.x, (float)dir.y, (float)dir.z).endVertex();
	}

	private static void corner(VertexConsumer out, PoseStack.Pose pose, Vec3 across, double u, double v) {
		out.vertex(pose.pose(), (float)(across.x * u), (float)v, (float)(across.z * u)).color(GRAY, GRAY, GRAY, GRAY).endVertex();
	}
}
