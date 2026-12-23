package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentIconButton extends GuiComponentButton {
	private final Icon icon;

	public GuiComponentIconButton(int x, int y, int color, Icon icon) {
		super(x, y, icon.width() + 4, icon.height() + 4, color);
		this.icon = icon;
	}

	@Override
	protected void renderContents(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY, boolean pressed) {
		final int d = buttonEnabled && pressed? 3 : 2;
		icon.draw(g, offsetX + x + d, offsetY + y + d);
	}
}
