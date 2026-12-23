package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentSprite extends BaseComponent {
	protected Icon icon;
	protected int color = 0xFFFFFF;

	public GuiComponentSprite(int x, int y, Icon icon) {
		super(x, y);
		this.icon = icon;
	}

	public GuiComponentSprite setColor(int rgb) {
		color = rgb;
		return this;
	}

	public void setIcon(Icon icon) {
		this.icon = icon;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (icon == null) return;
		setColor(g, color);
		icon.draw(g, offsetX + x, offsetY + y);
		resetColor(g);
	}

	@Override
	public int getWidth() {
		return icon != null? icon.width() : 0;
	}

	@Override
	public int getHeight() {
		return icon != null? icon.height() : 0;
	}
}
