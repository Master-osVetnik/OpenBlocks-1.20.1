package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Recorte de uma folha de 256x256; largura/altura negativas espelham. */
public record Icon(ResourceLocation texture, int u, int v, int width, int height, boolean mirrorX, boolean mirrorY) {
	public static final Icon HAMMER = sheet(BaseComponent.WIDGETS, 0, 233, 23, 23);
	public static final Icon PLUS = sheet(BaseComponent.WIDGETS, 23, 242, 13, 13);
	public static final Icon RESULT = sheet(BaseComponent.WIDGETS, 36, 241, 22, 15);

	public static Icon sheet(ResourceLocation texture, int u, int v, int width, int height) {
		return new Icon(texture, width < 0? u + width : u, height < 0? v + height : v, Math.abs(width), Math.abs(height), width < 0, height < 0);
	}

	public Icon mirrorVertical() {
		return new Icon(texture, u, v, width, height, !mirrorX, mirrorY);
	}

	public Icon mirrorHorizontal() {
		return new Icon(texture, u, v, width, height, mirrorX, !mirrorY);
	}

	public void draw(GuiGraphics g, int x, int y) {
		draw(g, x, y, width, height);
	}

	public void draw(GuiGraphics g, int x, int y, int w, int h) {
		// larguras de textura negativas invertem o sentido da amostragem
		g.blit(texture, x, y, w, h, mirrorX? u + width : u, mirrorY? v + height : v, mirrorX? -width : width, mirrorY? -height : height, 256, 256);
	}
}
