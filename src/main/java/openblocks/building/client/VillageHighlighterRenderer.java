package openblocks.building.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import openblocks.building.VillageHighlighterBlockEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Uma esfera de pontos no alcance de cada vila e a caixa branca do centro dela, onde nascem os golens. */
public class VillageHighlighterRenderer implements BlockEntityRenderer<VillageHighlighterBlockEntity> {
	private static final int POINTS = 1500;
	private static final float POINT_PIXELS = 4;
	private static final float GOLDEN_ANGLE = (float)(Math.PI * (3 - Math.sqrt(5)));

	public VillageHighlighterRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(VillageHighlighterBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (!be.isEnabled()) return;
		pose.pushPose();
		pose.translate(0.5, 1, 0.5);
		final Matrix4f matrix = pose.last().pose();
		// glPointSize(4) não existe mais: quadradinhos de tamanho fixo em pixels, já no espaço da câmera
		final float pixel = 2 / (RenderSystem.getProjectionMatrix().m11() * Minecraft.getInstance().getWindow().getHeight());
		final Vector3f p = new Vector3f();
		for (VillageHighlighterBlockEntity.Village v : be.getVillages()) {
			final VertexConsumer buf = buffers.getBuffer(BuildingRenderTypes.SOLID_COLOR);
			final float step = 2F / POINTS;
			for (int i = 0; i < POINTS; i++) {
				final float y = i * step - 1 + step / 2;
				final float r = Mth.sqrt(1 - y * y);
				final float phi = i * GOLDEN_ANGLE;
				p.set(v.center().getX() + Mth.cos(phi) * r * v.radius(), v.center().getY() + y * v.radius(), v.center().getZ() + Mth.sin(phi) * r * v.radius());
				matrix.transformPosition(p);
				if (p.z > 0) continue;
				final float h = -p.z * pixel * POINT_PIXELS / 2;
				point(buf, p.x - h, p.y - h, p.z, v.color());
				point(buf, p.x + h, p.y - h, p.z, v.color());
				point(buf, p.x + h, p.y + h, p.z, v.color());
				point(buf, p.x - h, p.y + h, p.z, v.color());
			}
			final int x = v.center().getX(), y = v.center().getY(), z = v.center().getZ();
			LevelRenderer.renderLineBox(pose, buffers.getBuffer(BuildingRenderTypes.THICK_LINES), x - 8, y - 3, z - 8, x + 8, y + 3, z + 8, 1, 1, 1, 1);
		}
		pose.popPose();
	}

	private static void point(VertexConsumer buf, float x, float y, float z, int rgb) {
		buf.vertex(x, y, z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255).endVertex();
	}

	@Override
	public boolean shouldRenderOffScreen(VillageHighlighterBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 256;
	}
}
