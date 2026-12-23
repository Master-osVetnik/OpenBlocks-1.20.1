package openblocks.building.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;

/** Tipos de desenho deste pacote; herda RenderType só para alcançar os estados protegidos. */
abstract class BuildingRenderTypes extends RenderType {
	private BuildingRenderTypes() {
		super("", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {});
	}

	/** Mistura do original para os marcadores: SRC_ALPHA, ONE. */
	private static final TransparencyStateShard ADDITIVE = new TransparencyStateShard("openblocks_additive", () -> {
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
	}, () -> {
		RenderSystem.disableBlend();
		RenderSystem.defaultBlendFunc();
	});

	static final RenderType MARKERS = create("openblocks_guide_markers", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder()
			.setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader)).setTextureState(BLOCK_SHEET).setTransparencyState(ADDITIVE).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

	/** Quadros de cor lisa, opacos. */
	static final RenderType SOLID_COLOR = create("openblocks_solid_color", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 12, false, false, CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).createCompositeState(false));

	/** Quadros de cor lisa, translúcidos. */
	static final RenderType GLASS_COLOR = create("openblocks_glass_color", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 12, false, false, CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).setTransparencyState(TRANSLUCENT_TRANSPARENCY).createCompositeState(false));

	static final RenderType THICK_LINES = lines("openblocks_thick_lines", 10);
	static final RenderType CABLE = lines("openblocks_cable", 2);

	private static RenderType lines(String name, double width) {
		return create(name, DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1 << 10, false, false, CompositeState.builder()
				.setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(OptionalDouble.of(width))).setCullState(NO_CULL).createCompositeState(false));
	}
}
