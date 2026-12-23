package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentRect extends GuiComponentResizable {
	private final int mask;
	private int color;

	public GuiComponentRect(int x, int y, int width, int height, int color) {
		this(x, y, width, height, color, 0xFF000000);
	}

	public GuiComponentRect(int x, int y, int width, int height, int color, int mask) {
		super(x, y, width, height);
		this.mask = mask;
		this.color = color | mask;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		g.fill(x + offsetX, y + offsetY, x + offsetX + width, y + offsetY + height, color);
	}

	public void setValue(int color) {
		this.color = color | mask;
	}
}
