package openblocks.client.gui.component;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Bloco em 3D: botão direito gira, esquerdo liga/desliga a face apontada. */
public class GuiComponentSideSelector extends BaseComponent {
	private static final float RADIUS = 40;

	private final float scale;
	private final int diameter;
	private final BlockState state;
	private final BlockEntity blockEntity;
	private final boolean highlightSelected;
	private final Set<Direction> selected = EnumSet.noneOf(Direction.class);
	private BiConsumer<Direction, Boolean> listener;
	private Direction hovered;
	private Quaternionf rotation;
	private Vector3f dragStart;

	public GuiComponentSideSelector(int x, int y, double scale, BlockState state, BlockEntity blockEntity, boolean highlightSelected) {
		super(x, y);
		this.scale = (float)scale;
		this.diameter = Mth.ceil(scale * Math.sqrt(3));
		this.state = state;
		this.blockEntity = blockEntity;
		this.highlightSelected = highlightSelected;
	}

	private static Quaternionf viewRotation() {
		final var camera = Minecraft.getInstance().getCameraEntity();
		if (camera == null) return new Quaternionf();
		return new Quaternionf().rotateX(camera.getXRot() * Mth.DEG_TO_RAD).rotateY((camera.getYRot() + 180) * Mth.DEG_TO_RAD);
	}

	private static Vector3f spherePoint(float x, float y) {
		final Vector3f result = new Vector3f(x, y, 0);
		final float sqrZ = 1 - result.lengthSquared();
		if (sqrZ > 0) result.z = Mth.sqrt(sqrZ);
		else result.normalize();
		return result;
	}

	private Quaternionf currentRotation(int mouseX, int mouseY) {
		final Minecraft mc = Minecraft.getInstance();
		if (rotation == null || mc.mouseHandler.isMiddlePressed()) rotation = viewRotation();
		final Vector3f point = spherePoint(mouseX / RADIUS, mouseY / RADIUS);
		final boolean dragging = mc.mouseHandler.isRightPressed();
		if (dragging && dragStart == null) dragStart = point;
		if (dragStart == null) return rotation;
		final Quaternionf result = new Quaternionf(rotation);
		final float dot = Mth.clamp(dragStart.dot(point), -1, 1);
		if (Math.abs(dot - 1) >= 0.0001f) {
			final Vector3f axis = new Vector3f(dragStart).cross(point);
			if (axis.lengthSquared() > 1e-8f) result.premul(new Quaternionf().rotateAxis(2 * (float)Math.acos(dot), axis.normalize()));
		}
		if (!dragging) {
			rotation = result;
			dragStart = null;
		}
		return result;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int half = diameter / 2;
		final int mx = mouseX - x - half;
		final int my = -(mouseY - y - half);
		final Quaternionf rot = currentRotation(mx, my);
		hovered = isMouseOver(mouseX, mouseY)? pick(rot, mx / scale, my / scale) : null;

		final PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate(offsetX + x + half, offsetY + y + half, 100 + diameter);
		pose.scale(scale, -scale, scale);
		pose.mulPose(rot);
		g.flush();
		RenderSystem.enableDepthTest();
		drawBlock(g, pose);
		drawHighlights(pose.last().pose());
		pose.popPose();
	}

	private void drawBlock(GuiGraphics g, PoseStack pose) {
		final Minecraft mc = Minecraft.getInstance();
		pose.pushPose();
		pose.translate(-0.5, -0.5, -0.5);
		Lighting.setupFor3DItems();
		final MultiBufferSource.BufferSource buffers = g.bufferSource();
		if (blockEntity != null) {
			final var renderer = mc.getBlockEntityRenderDispatcher().getRenderer(blockEntity);
			if (renderer != null) renderer.render(blockEntity, 0, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		}
		if (state.getRenderShape() == RenderShape.MODEL) {
			ModelData data = blockEntity != null? blockEntity.getModelData() : ModelData.EMPTY;
			// modelos com partes (funil a vácuo) dependem do que há no mundo
			if (blockEntity != null && blockEntity.getLevel() != null) data = mc.getBlockRenderer().getBlockModel(state).getModelData(blockEntity.getLevel(), blockEntity.getBlockPos(), state, data);
			mc.getBlockRenderer().renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, data, null);
		}
		buffers.endBatch();
		pose.popPose();
	}

	private static final float[][][] FACES = new float[6][][];

	static {
		final float a = -0.5f;
		final float b = 0.5f;
		FACES[Direction.EAST.ordinal()] = new float[][] { { b, a, a }, { b, b, a }, { b, b, b }, { b, a, b } };
		FACES[Direction.UP.ordinal()] = new float[][] { { a, b, a }, { a, b, b }, { b, b, b }, { b, b, a } };
		FACES[Direction.SOUTH.ordinal()] = new float[][] { { a, a, b }, { b, a, b }, { b, b, b }, { a, b, b } };
		FACES[Direction.WEST.ordinal()] = new float[][] { { a, a, a }, { a, a, b }, { a, b, b }, { a, b, a } };
		FACES[Direction.DOWN.ordinal()] = new float[][] { { a, a, a }, { b, a, a }, { b, a, b }, { a, a, b } };
		FACES[Direction.NORTH.ordinal()] = new float[][] { { a, a, a }, { a, b, a }, { b, b, a }, { b, a, a } };
	}

	private void drawHighlights(Matrix4f matrix) {
		if (hovered == null && (!highlightSelected || selected.isEmpty())) return;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableDepthTest();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		final BufferBuilder buf = Tesselator.getInstance().getBuilder();
		buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		if (hovered != null) face(buf, matrix, hovered, 0x44, 0x44, 0x44);
		if (highlightSelected) for (Direction d : selected)
			face(buf, matrix, d, 0xCC, 0, 0);
		BufferUploader.drawWithShader(buf.end());
		RenderSystem.enableCull();
		RenderSystem.enableDepthTest();
		RenderSystem.disableBlend();
	}

	private static void face(BufferBuilder buf, Matrix4f matrix, Direction side, int r, int g, int b) {
		for (float[] v : FACES[side.ordinal()])
			buf.vertex(matrix, v[0], v[1], v[2]).color(r, g, b, 128).endVertex();
	}

	/** Face mais próxima sob o cursor; a projeção da GUI é ortográfica, então o raio é paralelo ao eixo Z. */
	static Direction pick(Quaternionf rot, float mx, float my) {
		final Quaternionf inv = new Quaternionf(rot).conjugate();
		final Vector3f origin = inv.transform(new Vector3f(mx, my, 10));
		final Vector3f dir = inv.transform(new Vector3f(0, 0, -1));
		Direction best = null;
		float bestT = Float.MAX_VALUE;
		for (Direction side : Direction.values()) {
			final int axis = side.getAxis().ordinal();
			final float d = dir.get(axis);
			if (Math.abs(d) < 1e-5f) continue;
			final float t = (side.getAxisDirection().getStep() * 0.5f - origin.get(axis)) / d;
			if (t >= bestT) continue;
			final Vector3f hit = new Vector3f(dir).mul(t).add(origin);
			boolean inside = true;
			for (int i = 0; i < 3; i++)
				inside &= i == axis || Math.abs(hit.get(i)) <= 0.5f;
			if (!inside) continue;
			best = side;
			bestT = t;
		}
		return best;
	}

	@Override
	public void mouseUp(int mouseX, int mouseY, int button) {
		super.mouseUp(mouseX, mouseY, button);
		if (button != 0 || hovered == null) return;
		final boolean on = !selected.remove(hovered);
		if (on) selected.add(hovered);
		if (listener != null) listener.accept(hovered, on);
	}

	@Override
	public int getWidth() {
		return diameter;
	}

	@Override
	public int getHeight() {
		return diameter;
	}

	public void setValue(Collection<Direction> sides) {
		selected.clear();
		selected.addAll(sides);
	}

	public void setListener(BiConsumer<Direction, Boolean> listener) {
		this.listener = listener;
	}
}
