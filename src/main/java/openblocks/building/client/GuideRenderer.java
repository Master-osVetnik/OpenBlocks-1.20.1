package openblocks.building.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.building.BuilderGuideBlockEntity;
import openblocks.building.GuideBlockEntity;
import org.joml.Matrix4f;

/** Marcadores da forma e, no guia aprimorado, os três cubinhos em órbita. */
public class GuideRenderer<T extends GuideBlockEntity> implements BlockEntityRenderer<T> {
	private static final float MIN = 0.8F / 16;
	private static final float MAX = 15.2F / 16;
	private static final long UNUSED_MS = 5000;

	/** Geometria pronta de uma forma parada; liberada quando deixa de ser vista. */
	private static class Cached {
		List<BlockPos> shape;
		TextureAtlasSprite sprite;
		VertexBuffer buffer;
		long lastUsed;
	}

	private static final Map<GuideBlockEntity, Cached> CACHE = new IdentityHashMap<>();

	public GuideRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(T guide, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (guide instanceof BuilderGuideBlockEntity builder) renderCubes(builder.getTicks() + partial, pose, buffers.getBuffer(BuildingRenderTypes.SOLID_COLOR));
		if (!guide.shouldRender()) return;
		final Matrix4f matrix = new Matrix4f(pose.last().pose());
		LateRenderer.add(() -> renderShapes(guide, partial, matrix));
	}

	private static void renderShapes(GuideBlockEntity guide, float partial, Matrix4f pose) {
		final List<BlockPos> shape = guide.getShape();
		final float scale = guide.getTimeSinceChange(partial);
		final TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(OBRegistry.id("block/guide"));
		if (scale >= 1 && Config.useAdvancedRenderer) {
			final Cached cached = CACHE.computeIfAbsent(guide, g -> new Cached());
			cached.lastUsed = Util.getMillis();
			if (cached.shape != shape || cached.sprite != sprite) {
				if (cached.buffer != null) cached.buffer.close();
				cached.buffer = null;
				cached.shape = shape;
				cached.sprite = sprite;
				if (!shape.isEmpty()) cached.buffer = upload(shape, 1, sprite, VertexBuffer.Usage.STATIC);
			}
			if (cached.buffer != null) LateRenderer.draw(BuildingRenderTypes.MARKERS, cached.buffer, pose, GameRenderer::getPositionTexColorShader, guide.getColor());
			return;
		}
		renderNow(shape, scale, sprite, guide.getColor(), pose);
		if (scale < 1) renderNow(guide.getPreviousShape(), 1 - scale, sprite, guide.getColor(), pose);
	}

	private static void renderNow(List<BlockPos> shape, float scale, TextureAtlasSprite sprite, int color, Matrix4f pose) {
		if (shape == null || shape.isEmpty() || scale <= 0) return;
		try (VertexBuffer buffer = upload(shape, scale, sprite, VertexBuffer.Usage.DYNAMIC)) {
			LateRenderer.draw(BuildingRenderTypes.MARKERS, buffer, pose, GameRenderer::getPositionTexColorShader, color);
		}
	}

	private static VertexBuffer upload(List<BlockPos> shape, float scale, TextureAtlasSprite sprite, VertexBuffer.Usage usage) {
		final BufferBuilder builder = new BufferBuilder(shape.size() * 24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize());
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		final float u0 = sprite.getU(0.8), u1 = sprite.getU(15.2), v0 = sprite.getV(0.8), v1 = sprite.getV(15.2);
		final float a = MIN * scale, b = MAX * scale;
		for (BlockPos p : shape)
			cube(builder, null, p.getX() + a, p.getY() + a, p.getZ() + a, p.getX() + b, p.getY() + b, p.getZ() + b, u0, v0, u1, v1, 0xFFFFFF);
		final VertexBuffer buffer = new VertexBuffer(usage);
		buffer.bind();
		buffer.upload(builder.end());
		VertexBuffer.unbind();
		return buffer;
	}

	/** Cubo com as faces para fora; sem matriz, os vértices vão como estão e com textura. */
	private static void cube(VertexConsumer buf, Matrix4f pose, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1, int rgb) {
		for (Direction side : Direction.values()) {
			final float[][] c = switch (side) {
				case DOWN -> new float[][] { { x0, y0, z1 }, { x0, y0, z0 }, { x1, y0, z0 }, { x1, y0, z1 } };
				case UP -> new float[][] { { x0, y1, z0 }, { x0, y1, z1 }, { x1, y1, z1 }, { x1, y1, z0 } };
				case NORTH -> new float[][] { { x1, y1, z0 }, { x1, y0, z0 }, { x0, y0, z0 }, { x0, y1, z0 } };
				case SOUTH -> new float[][] { { x0, y1, z1 }, { x0, y0, z1 }, { x1, y0, z1 }, { x1, y1, z1 } };
				case WEST -> new float[][] { { x0, y1, z0 }, { x0, y0, z0 }, { x0, y0, z1 }, { x0, y1, z1 } };
				case EAST -> new float[][] { { x1, y1, z1 }, { x1, y0, z1 }, { x1, y0, z0 }, { x1, y1, z0 } };
			};
			for (int i = 0; i < 4; i++) {
				if (pose == null) buf.vertex(c[i][0], c[i][1], c[i][2]).uv(i < 2? u0 : u1, i == 0 || i == 3? v0 : v1).color(255, 255, 255, 255).endVertex();
				else buf.vertex(pose, c[i][0], c[i][1], c[i][2]).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255).endVertex();
			}
		}
	}

	static void releaseUnused() {
		final long now = Util.getMillis();
		for (Iterator<Map.Entry<GuideBlockEntity, Cached>> it = CACHE.entrySet().iterator(); it.hasNext();) {
			final Map.Entry<GuideBlockEntity, Cached> e = it.next();
			if (!e.getKey().isRemoved() && now - e.getValue().lastUsed < UNUSED_MS) continue;
			if (e.getValue().buffer != null) e.getValue().buffer.close();
			it.remove();
		}
	}

	private static final float ORBIT_RADIUS = 0.4F;
	private static final float HALF_SIZE = 0.03F;
	private static final int CUBE_COLOR = 0x062320;
	/** Velocidade e fase dos dois ângulos de cada cubo. */
	private static final float[][] ORBITS = {
			{ 0.0413F, 0.5423F, 0.0765F, 0.4241F },
			{ 0.0543F, 0.1295F, 0.0914F, 0.6532F },
			{ 0.0624F, 0.6243F, 0.0351F, 0.7635F },
	};

	private static void renderCubes(float time, PoseStack pose, VertexConsumer buf) {
		for (float[] o : ORBITS) {
			pose.pushPose();
			pose.translate(0.5, 0.5, 0.5);
			pose.mulPose(Axis.YP.rotationDegrees(360 * Mth.sin(o[0] * time + o[1])));
			pose.mulPose(Axis.ZP.rotationDegrees(360 * Mth.sin(o[2] * time + o[3])));
			pose.translate(ORBIT_RADIUS, 0, 0);
			cube(buf, pose.last().pose(), -HALF_SIZE, -HALF_SIZE, -HALF_SIZE, HALF_SIZE, HALF_SIZE, HALF_SIZE, 0, 0, 0, 0, CUBE_COLOR);
			pose.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen(T guide) {
		return guide.shouldRender();
	}

	@Override
	public int getViewDistance() {
		return (int)Math.sqrt(Math.max(0, Config.guideRenderRangeSq));
	}
}
