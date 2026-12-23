package openblocks.curio.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.OpenBlocks;
import openblocks.curio.SonicGlassesItem;

/** Óculos sônicos: escurece o mundo e mostra cada som como um ícone onde ele tocou. */
final class SoundEventsManager {
	private SoundEventsManager() {}

	private static final ResourceLocation OVERLAY = OBRegistry.id("textures/misc/glasses_obsidian.png");

	private static final class Shown {
		final SoundInstance sound;
		final SoundIcons.Icon icon;
		final float size;
		final int timeToLive;
		boolean playing = true;
		int ticks;

		Shown(SoundInstance sound, SoundIcons.Icon icon, float size, float seconds) {
			this.sound = sound;
			this.icon = icon;
			this.size = size;
			this.timeToLive = Mth.floor(20 * seconds);
		}
	}

	/** Sons podem ser pedidos fora da thread de desenho. */
	private static final List<Shown> SHOWN = new ArrayList<>();

	static void onSound(PlaySoundEvent evt) {
		final Minecraft mc = Minecraft.getInstance();
		final SoundInstance sound = evt.getSound();
		// música e cliques de tela não têm lugar no mundo
		if (sound == null || sound.isRelative() || mc.level == null || !SonicGlassesItem.isWearing(mc.getCameraEntity())) return;
		try {
			// volume e tom só existem depois de resolver o som
			if (sound.resolve(mc.getSoundManager()) == null || sound.getSound() == null) return;
			final Shown shown = new Shown(sound, SoundIcons.get(sound.getLocation()), (float)Math.log(sound.getVolume() + 1), sound.getPitch());
			synchronized (SHOWN) {
				SHOWN.add(shown);
			}
		} catch (RuntimeException e) {
			OpenBlocks.LOG.debug("Can't show sound {}", sound.getLocation(), e);
		}
	}

	static void tick() {
		final Minecraft mc = Minecraft.getInstance();
		synchronized (SHOWN) {
			if (mc.level == null) SHOWN.clear();
			if (SHOWN.isEmpty() || mc.isPaused()) return;
			final SoundManager manager = mc.getSoundManager();
			for (Shown s : SHOWN)
				if (s.playing) s.playing = manager.isActive(s.sound);
				else s.ticks++;
			SHOWN.removeIf(s -> s.ticks > s.timeToLive);
		}
	}

	static void onRender(RenderLevelStageEvent evt) {
		if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
		final Minecraft mc = Minecraft.getInstance();
		if (!mc.options.getCameraType().isFirstPerson() || !SonicGlassesItem.isWearing(mc.getCameraEntity())) return;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		dimWorld(mc);
		drawIcons(evt.getCamera());
		RenderSystem.enableCull();
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.disableBlend();
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	private static void dimWorld(Minecraft mc) {
		final float level = (float)Math.min(1, Config.sonicGlassesOpacity);
		if (level <= 0) return;
		final boolean textured = Config.sonicGlassesUseTexture;
		final PoseStack modelView = RenderSystem.getModelViewStack();
		modelView.pushPose();
		modelView.setIdentity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.backupProjectionMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);

		RenderSystem.setShaderColor(1, 1, 1, level);
		final BufferBuilder buf = Tesselator.getInstance().getBuilder();
		if (textured) {
			RenderSystem.setShader(GameRenderer::getPositionTexShader);
			RenderSystem.setShaderTexture(0, OVERLAY);
			final float u = mc.getWindow().getWidth() / 1024f, v = mc.getWindow().getHeight() / 1024f;
			buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
			buf.vertex(-1, -1, 0).uv(0, 0).endVertex();
			buf.vertex(1, -1, 0).uv(u, 0).endVertex();
			buf.vertex(1, 1, 0).uv(u, v).endVertex();
			buf.vertex(-1, 1, 0).uv(0, v).endVertex();
		} else {
			final float r = level >= 1? 0 : 0.085f, g = level >= 1? 0 : 0.074f, b = level >= 1? 0 : 0.129f;
			RenderSystem.setShader(GameRenderer::getPositionColorShader);
			buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
			buf.vertex(-1, -1, 0).color(r, g, b, 1).endVertex();
			buf.vertex(1, -1, 0).color(r, g, b, 1).endVertex();
			buf.vertex(1, 1, 0).color(r, g, b, 1).endVertex();
			buf.vertex(-1, 1, 0).color(r, g, b, 1).endVertex();
		}
		BufferUploader.drawWithShader(buf.end());

		RenderSystem.restoreProjectionMatrix();
		modelView.popPose();
		RenderSystem.applyModelViewMatrix();
	}

	private static void drawIcons(Camera camera) {
		// nesta etapa o Forge manda a matriz de projeção no lugar da de visão, então ela é refeita aqui
		final PoseStack pose = new PoseStack();
		pose.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
		pose.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180));
		synchronized (SHOWN) {
			if (SHOWN.isEmpty()) return;
			RenderSystem.setShaderColor(1, 1, 1, 1);
			RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
			RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
			final BufferBuilder buf = Tesselator.getInstance().getBuilder();
			buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			final Vec3 eye = camera.getPosition();
			for (Shown s : SHOWN) {
				pose.pushPose();
				pose.translate(s.sound.getX() - eye.x, s.sound.getY() - eye.y, s.sound.getZ() - eye.z);
				pose.mulPose(camera.rotation());
				final Matrix4f matrix = pose.last().pose();
				for (SoundIcons.Layer layer : s.icon.layers()) {
					final TextureAtlasSprite sprite = layer.sprite();
					final float size = s.size * layer.scale();
					final int r = layer.color() >> 16 & 0xFF, g = layer.color() >> 8 & 0xFF, b = layer.color() & 0xFF;
					buf.vertex(matrix, size, size, 0).uv(sprite.getU0(), sprite.getV0()).color(r, g, b, 255).endVertex();
					buf.vertex(matrix, size, -size, 0).uv(sprite.getU0(), sprite.getV1()).color(r, g, b, 255).endVertex();
					buf.vertex(matrix, -size, -size, 0).uv(sprite.getU1(), sprite.getV1()).color(r, g, b, 255).endVertex();
					buf.vertex(matrix, -size, size, 0).uv(sprite.getU1(), sprite.getV0()).color(r, g, b, 255).endVertex();
				}
				pose.popPose();
			}
			BufferUploader.drawWithShader(buf.end());
		}
	}
}
