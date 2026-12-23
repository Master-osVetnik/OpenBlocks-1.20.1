package openblocks.paint.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.OpenBlocks;
import openblocks.paint.SkyBlock;
import openblocks.paint.SkyBlockEntity;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Bloco de céu ligado. Logo depois de o jogo desenhar o céu, a imagem é copiada; as faces do bloco mostram essa cópia no
 * mesmo ponto da tela, tapando o que estiver atrás. Sem a cópia (opção desligada, shaders ativos, alcance de visão muito
 * curto), aparece a textura comum do bloco.
 */
public class SkyRenderer implements BlockEntityRenderer<SkyBlockEntity> {
	private static ShaderInstance shader;
	private static TextureTarget sky;
	private static int users;
	private static boolean captured;

	public SkyRenderer(BlockEntityRendererProvider.Context ctx) {}

	private static final class Types extends RenderType {
		static final RenderType SKY = create("openblocks_sky", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
				.setShaderState(new ShaderStateShard(() -> shader))
				.setTextureState(new EmptyTextureStateShard(() -> RenderSystem.setShaderTexture(0, sky.getColorTextureId()), () -> {}))
				.createCompositeState(false));

		private Types() {
			super("", null, null, 0, false, false, null, null);
		}
	}

	static void registerShaders(RegisterShadersEvent evt) {
		try {
			evt.registerShader(new ShaderInstance(evt.getResourceProvider(), OBRegistry.id("sky_block"), DefaultVertexFormat.POSITION), s -> shader = s);
		} catch (IOException e) {
			OpenBlocks.LOG.warn("Blocos de céu usarão a textura comum", e);
		}
	}

	// ---- shaders (Oculus)

	private static Object iris;
	private static Method shadersInUse;

	static {
		try {
			final Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			iris = api.getMethod("getInstance").invoke(null);
			shadersInUse = api.getMethod("isShaderPackInUse");
		} catch (ReflectiveOperationException | LinkageError e) {
			// Oculus não instalado
		}
	}

	private static boolean shaderPackActive() {
		if (shadersInUse == null) return false;
		try {
			return (boolean)shadersInUse.invoke(iris);
		} catch (ReflectiveOperationException e) {
			return true;
		}
	}

	private static boolean enabled() {
		return Config.renderSkyBlocks && shader != null && (Config.skyBlocksOptifineOverride || !shaderPackActive());
	}

	// ---- cópia do céu

	/** Só copia se algum bloco foi desenhado no quadro anterior: pode haver um único quadro com a textura comum. */
	static void onStage(RenderLevelStageEvent evt) {
		if (evt.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) captured = false;
		if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || users == 0) return;
		users = 0;
		if (!enabled()) return;
		final RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		if (sky == null) sky = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
		else if (sky.width != main.width || sky.height != main.height) sky.resize(main.width, main.height, Minecraft.ON_OSX);
		GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
		GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, sky.frameBufferId);
		GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
		main.bindWrite(false);
		captured = true;
	}

	/** O contorno de seleção denunciaria o bloco invisível. */
	static void onHighlight(RenderHighlightEvent.Block evt) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && SkyBlock.isActive(mc.level.getBlockState(evt.getTarget().getBlockPos()))) evt.setCanceled(true);
	}

	// ---- desenho

	@Override
	public void render(SkyBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final BlockState state = be.getBlockState();
		if (!SkyBlock.isActive(state) || be.getLevel() == null) return;
		users++;
		if (!captured) {
			// no estado oposto o bloco tem o modelo comum
			Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state.cycle(SkyBlock.POWERED), pose, buffers, LightTexture.FULL_BRIGHT, overlay);
			return;
		}
		final VertexConsumer out = buffers.getBuffer(Types.SKY);
		final Matrix4f matrix = pose.last().pose();
		for (Direction side : Direction.values())
			if (!be.getLevel().getBlockState(be.getBlockPos().relative(side)).isSolidRender(be.getLevel(), be.getBlockPos().relative(side))) face(out, matrix, side);
	}

	private static void face(VertexConsumer out, Matrix4f matrix, Direction side) {
		final float at = side.getAxisDirection() == Direction.AxisDirection.POSITIVE? 1 : 0;
		for (int i = 0; i < 4; i++) {
			// percorre o quadrado no sentido que deixa a frente para fora
			final int corner = at == 1? i : 3 - i;
			final float a = corner == 1 || corner == 2? 1 : 0;
			final float b = corner >= 2? 1 : 0;
			switch (side.getAxis()) {
				case X -> out.vertex(matrix, at, a, b);
				case Y -> out.vertex(matrix, b, at, a);
				default -> out.vertex(matrix, a, b, at);
			}
			out.endVertex();
		}
	}

	@Override
	public int getViewDistance() {
		return 256;
	}
}
