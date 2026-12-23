package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

/** Desenha uma caixa redimensionável a partir dos cantos e bordas de components.png. */
public class BoxRenderer {
	private final int u;
	private final int v;
	private final boolean openLeft;

	public BoxRenderer(int u, int v) {
		this(u, v, false);
	}

	/** openLeft: sem a borda esquerda (abas laterais). */
	public BoxRenderer(int u, int v, boolean openLeft) {
		this.u = u;
		this.v = v;
		this.openLeft = openLeft;
	}

	private static void stretch(GuiGraphics g, int x, int y, int w, int h, int u, int v, int uw, int vh) {
		if (w > 0 && h > 0) g.blit(BaseComponent.WIDGETS, x, y, w, h, u, v, uw, vh, 256, 256);
	}

	public void render(GuiGraphics g, int x, int y, int width, int height, int color) {
		BaseComponent.setColor(g, color);
		stretch(g, x + 2, y + 2, width - 4, height - 4, u + 19, v, 1, 1);
		stretch(g, x + 4, y, width - 7, 3, u + 4, v, 1, 3);
		stretch(g, x + 3, y + height - 3, width - 7, 3, u + 14, v, 1, 3);
		if (!openLeft) stretch(g, x, y + 4, 3, height - 7, u, v + 4, 3, 1);
		stretch(g, x + width - 3, y + 3, 3, height - 7, u + 8, v, 3, 1);
		if (!openLeft) BaseComponent.blit(g, x, y, u, v, 4, 4);
		BaseComponent.blit(g, x + width - 3, y, u + 5, v, 3, 3);
		if (!openLeft) BaseComponent.blit(g, x, y + height - 3, u + 11, v, 3, 3);
		BaseComponent.blit(g, x + width - 4, y + height - 4, u + 15, v, 4, 4);
		BaseComponent.resetColor(g);
	}
}
