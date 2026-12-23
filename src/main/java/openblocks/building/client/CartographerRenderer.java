package openblocks.building.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.BitSet;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import openblocks.OBRegistry;
import openblocks.building.CartographerEntity;
import org.joml.Matrix4f;

public class CartographerRenderer extends EntityRenderer<CartographerEntity> {
	private static final ResourceLocation TEXTURE = OBRegistry.id("textures/models/cartographer.png");
	private static final Random RANDOM = new Random();
	private static final ItemStack EYE = new ItemStack(Items.ENDER_EYE);

	private final ItemRenderer items;
	private final ModelPart body;
	private final ModelPart base;

	public CartographerRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		items = ctx.getItemRenderer();
		final MeshDefinition mesh = new MeshDefinition();
		final PartDefinition root = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -1.5F, -2.5F, 5, 2, 5), PartPose.ZERO);
		root.addOrReplaceChild("base", CubeListBuilder.create()
				.texOffs(0, 7).addBox(-1.5F, 0.5F, -1.5F, 3, 1, 3)
				.texOffs(0, 11).addBox(-0.5F, 0.5F, -2.5F, 1, 4, 1)
				.texOffs(4, 11).addBox(-0.5F, 0.5F, 1.5F, 1, 4, 1), PartPose.ZERO);
		body = LayerDefinition.create(mesh, 32, 32).bakeRoot().getChild("body");
		base = body.getChild("base");
	}

	@Override
	public void render(CartographerEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		base.yRot = e.eyeYaw;
		body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
		pose.translate(0, 0.25, 0);
		pose.mulPose(Axis.YP.rotation(e.eyeYaw + Mth.HALF_PI));
		pose.mulPose(Axis.XP.rotation(e.eyePitch));
		// o olho do original é ajustado para preencher um cubo de 3/16; a imagem ocupa 14 dos 16 pixels do item
		final float scale = 3F / 16 * 16 / 14;
		pose.scale(scale, scale, scale);
		items.renderStatic(EYE, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
		pose.popPose();
		updateEye(e);
	}

	/** Movimento errático do olho, igual ao original: um passo por quadro. */
	private static void updateEye(CartographerEntity e) {
		final float yaw = (e.targetYaw - e.eyeYaw) % Mth.PI;
		final float pitch = (e.targetPitch - e.eyePitch) % Mth.PI;
		if (Math.abs(yaw) + Math.abs(pitch) < 0.0001) {
			e.targetPitch = RANDOM.nextFloat() * Mth.TWO_PI;
			e.targetYaw = RANDOM.nextFloat() * Mth.TWO_PI;
		} else {
			e.eyeYaw -= yaw / 50;
			e.eyePitch -= pitch / 50;
		}
	}

	@Override
	public ResourceLocation getTextureLocation(CartographerEntity entity) {
		return TEXTURE;
	}

	// ---- holograma de quem está na mira

	private static final float EPS = 0.0001F;
	private static final float CONE_START = 0.075F;
	private static final float CONE_END = 0.3F;
	private static final float BASE = 0.125F;
	private static final float MAP = 0.08F;
	private static final float LENS_DIST = 2.5F / 16;
	private static final float LENS = BASE * (LENS_DIST - CONE_START) / (CONE_END - CONE_START);

	static void renderSelection(RenderLevelStageEvent evt) {
		if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof CartographerEntity e) || RANDOM.nextFloat() < 0.1F) return;
		final float partial = evt.getPartialTick();
		final Vec3 p = e.getPosition(partial).subtract(evt.getCamera().getPosition());
		final PoseStack pose = evt.getPoseStack();
		final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		pose.pushPose();
		pose.translate(p.x, p.y, p.z);
		pose.mulPose(Axis.YP.rotationDegrees(switch (mc.player.getDirection().getOpposite()) {
			case EAST -> -90;
			case WEST -> 90;
			case SOUTH -> 180;
			default -> 0;
		}));
		pose.translate(0, -0.03, 0);
		final Matrix4f m = pose.last().pose();
		rect(buffers.getBuffer(BuildingRenderTypes.SOLID_COLOR), m, -LENS, -LENS, LENS, LENS, -LENS_DIST - EPS, 0xFFFFFFFF);
		if (e.isMapping()) renderProgress(e, m, buffers.getBuffer(BuildingRenderTypes.SOLID_COLOR));
		else {
			final VertexConsumer buf = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
			baseVertex(buf, pose, -BASE, -BASE, 0, 1);
			baseVertex(buf, pose, BASE, -BASE, 0.5F, 1);
			baseVertex(buf, pose, BASE, BASE, 0.5F, 0.5F);
			baseVertex(buf, pose, -BASE, BASE, 0, 0.5F);
			renderText(e, pose, buffers, mc.font);
		}
		buffers.endBatch();
		renderCone(m, buffers.getBuffer(BuildingRenderTypes.GLASS_COLOR));
		buffers.endBatch();
		pose.popPose();
	}

	private static void baseVertex(VertexConsumer buf, PoseStack pose, float x, float y, float u, float v) {
		// normal para cima: brilho cheio, como o original sem iluminação
		buf.vertex(pose.last().pose(), x, y, -CONE_END).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
	}

	private static void rect(VertexConsumer buf, Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb) {
		buf.vertex(m, x0, y0, z).color(argb).endVertex();
		buf.vertex(m, x0, y1, z).color(argb).endVertex();
		buf.vertex(m, x1, y1, z).color(argb).endVertex();
		buf.vertex(m, x1, y0, z).color(argb).endVertex();
	}

	private static void renderCone(Matrix4f m, VertexConsumer buf) {
		final float[][] corners = { { -BASE, -BASE }, { BASE, -BASE }, { BASE, BASE }, { -BASE, BASE } };
		for (int i = 0; i < 4; i++) {
			final float[] a = corners[i], b = corners[(i + 1) % 4];
			buf.vertex(m, 0, 0, -CONE_START).color(0, 255, 255, 32).endVertex();
			buf.vertex(m, a[0], a[1], -CONE_END).color(0, 255, 255, 32).endVertex();
			buf.vertex(m, b[0], b[1], -CONE_END).color(0, 255, 255, 32).endVertex();
			buf.vertex(m, 0, 0, -CONE_START).color(0, 255, 255, 32).endVertex();
		}
	}

	private static void renderProgress(CartographerEntity e, Matrix4f m, VertexConsumer buf) {
		final int size = e.getProgressSize();
		if (size <= 0) return;
		final BitSet done = e.getProgress();
		final float cell = 2 * MAP / size;
		for (int row = 0; row < size; row++)
			for (int column = 0; column < size; column++) {
				final float x = MAP - column * cell, y = MAP - row * cell;
				rect(buf, m, x - cell, y - cell, x, y, -CONE_END, done.get(row * size + column)? 0xFF00FF19 : 0xFF00600B);
			}
	}

	private static void renderText(CartographerEntity e, PoseStack pose, MultiBufferSource buffers, Font font) {
		final String text = e.getNewMapCenterX() + "," + e.getNewMapCenterZ();
		pose.pushPose();
		pose.translate(BASE, BASE, -CONE_END - EPS);
		pose.scale(2 * BASE / 16, 2 * BASE / 16, 1);
		pose.translate(-2, -2, 0);
		final float scale = Math.min(0.5F, 12F / font.width(text));
		pose.scale(-scale, -scale, 1);
		font.drawInBatch(text, 0, 0, 0xFF000000, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		pose.popPose();
	}
}
