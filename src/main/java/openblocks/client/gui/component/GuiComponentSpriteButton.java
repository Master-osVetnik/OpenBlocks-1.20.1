package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentSpriteButton extends GuiComponentSprite {
	private final Icon hoverIcon;

	public GuiComponentSpriteButton(int x, int y, Icon icon, Icon hoverIcon) {
		super(x, y, icon);
		this.hoverIcon = hoverIcon;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (icon == null) return;
		final boolean over = isMouseOver(mouseX, mouseY);
		final int offset = over && isLeftDown()? 1 : 0;
		setColor(g, color);
		(hoverIcon != null && over? hoverIcon : icon).draw(g, offsetX + x + offset, offsetY + y + offset);
		resetColor(g);
	}
}
