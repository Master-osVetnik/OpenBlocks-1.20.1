package openblocks.building.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import openblocks.OBRegistry;
import openblocks.building.HeightMapData;
import openblocks.building.HeightMaps;
import openblocks.building.ProjectorMenu;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentIconButton;
import openblocks.client.gui.component.Icon;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/** Tela do projetor: o mapa em 3D, girado com o botão direito e subido ou descido com a roda. */
public class ProjectorScreen extends OBScreen<ProjectorMenu> {
	private static final ResourceLocation TEXTURE = OBRegistry.id("textures/gui/projector.png");
	private static final int VIEW_WIDTH = 160;
	private static final int VIEW_HEIGHT = 138;
	private static final int SCALE = 90;
	private static final float TRACKBALL_RADIUS = 150;

	private Matrix4f transform;
	private Vector3f dragStart;
	private double mapHeight = 2;

	public ProjectorScreen(ProjectorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, 176, 234, "");
	}

	@Override
	protected BaseComposite createRoot() {
		final BaseComposite root = new BaseComposite(0, 0) {
			@Override
			public int getWidth() {
				return imageWidth;
			}

			@Override
			public int getHeight() {
				return imageHeight;
			}
		};
		addComponents(root);
		return root;
	}

	@Override
	protected void addComponents(BaseComposite root) {
		final Icon arrow = Icon.sheet(TEXTURE, 176, 0, 13, 13);
		final GuiComponentIconButton left = new GuiComponentIconButton(7, 130, 0xFFFFFF, arrow);
		left.onMouseDown((c, x, y, button) -> menu.sendRotate(-1));
		root.addComponent(left);
		final GuiComponentIconButton right = new GuiComponentIconButton(152, 130, 0xFFFFFF, arrow.mirrorVertical());
		right.onMouseDown((c, x, y, button) -> menu.sendRotate(1));
		root.addComponent(right);
	}

	private static Matrix4f cameraRotation() {
		final Entity camera = Minecraft.getInstance().getCameraEntity();
		if (camera == null) return new Matrix4f();
		return new Matrix4f().rotateX(camera.getXRot() * Mth.DEG_TO_RAD).rotateY((camera.getYRot() - 180) * Mth.DEG_TO_RAD);
	}

	private static Vector3f spherePoint(float x, float y) {
		final Vector3f result = new Vector3f(x, y, 0);
		final float z = 1 - result.lengthSquared();
		return z > 0? result.setComponent(2, Mth.sqrt(z)) : result.normalize();
	}

	private Matrix4f dragged(Vector3f current) {
		final float dot = dragStart.dot(current);
		final Vector3f axis = new Vector3f(dragStart).cross(current);
		if (Math.abs(dot - 1) < 0.0001 || axis.lengthSquared() < 1.0E-10F) return transform;
		return new Matrix4f().rotate(2 * (float)Math.acos(Mth.clamp(dot, -1, 1)), axis.normalize()).mul(transform);
	}

	/** Rotação atual; o arrasto só é incorporado quando o botão é solto. */
	private Matrix4f updateTrackball(float mouseX, float mouseY) {
		final Minecraft mc = Minecraft.getInstance();
		if (transform == null || mc.mouseHandler.isMiddlePressed()) transform = cameraRotation();
		final Vector3f point = spherePoint(mouseX / TRACKBALL_RADIUS, mouseY / TRACKBALL_RADIUS);
		if (mc.mouseHandler.isRightPressed()) {
			if (dragStart == null) dragStart = point;
			return dragged(point);
		}
		if (dragStart != null) {
			transform = dragged(point);
			dragStart = null;
		}
		return transform;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double delta) {
		mapHeight = Mth.clamp(mapHeight + delta * 0.12, -5, 10);
		return true;
	}

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
		final int viewX = leftPos + 8;
		final int viewY = topPos + 8;
		g.fill(viewX, viewY, viewX + VIEW_WIDTH, viewY + VIEW_HEIGHT, 0xFF000000);
		final float centerX = viewX + VIEW_WIDTH / 2;
		final float centerY = viewY + VIEW_HEIGHT / 2;
		final Matrix4f rotation = updateTrackball(mouseX - centerX, centerY - mouseY);
		final int mapId = menu.getMapId();
		final HeightMapData data = HeightMaps.get(menu.getOwner().getLevel(), mapId);
		if (data != null) {
			g.enableScissor(viewX, viewY, viewX + VIEW_WIDTH, viewY + VIEW_HEIGHT);
			g.flush();
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
			final PoseStack pose = g.pose();
			pose.pushPose();
			pose.translate(centerX, centerY, 50);
			pose.mulPoseMatrix(new Matrix4f().scaling(SCALE, -SCALE, SCALE));
			pose.mulPoseMatrix(rotation);
			pose.mulPose(Axis.YP.rotationDegrees(90 * menu.getOwner().getRotation()));
			pose.translate(-0.5, -mapHeight, -0.5);
			// no HUD a matriz do modelo já traz o recuo do plano de corte
			HeightMapRenderer.render(mapId, data, new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose()));
			for (int i = 0; i <= 4; i++)
				drawLevel(g, i, 0, 255);
			drawLevel(g, (float)mapHeight, 255, 0);
			g.flush();
			pose.popPose();
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
			g.disableScissor();
		}
		RenderSystem.enableBlend();
		g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		RenderSystem.disableBlend();
		root.render(g, leftPos, topPos, mouseX - leftPos, mouseY - topPos);
	}

	private static void drawLevel(GuiGraphics g, float y, int red, int green) {
		final VertexConsumer buf = g.bufferSource().getBuffer(RenderType.lines());
		final PoseStack.Pose pose = g.pose().last();
		final float[][] corners = { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 1, 0 } };
		for (int i = 0; i < 4; i++) {
			final float[] a = corners[i], b = corners[(i + 1) % 4];
			// a escala espelhada não chega à matriz das normais: calcula a direção já transformada
			final Vector3f n = pose.pose().transformDirection(new Vector3f(b[0] - a[0], 0, b[1] - a[1])).normalize();
			buf.vertex(pose.pose(), a[0], y, a[1]).color(red, green, 0, 255).normal(n.x, n.y, n.z).endVertex();
			buf.vertex(pose.pose(), b[0], y, b[1]).color(red, green, 0, 255).normal(n.x, n.y, n.z).endVertex();
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}
}
