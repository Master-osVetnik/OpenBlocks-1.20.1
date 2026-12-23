package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class GuiComponentTextButton extends GuiComponentButton {
	private Component text;

	public GuiComponentTextButton(int x, int y, int width, int height, int color, Component text) {
		super(x, y, width, height, color);
		this.text = text;
	}

	public GuiComponentTextButton setText(Component text) {
		this.text = text;
		return this;
	}

	@Override
	protected void renderContents(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY, boolean pressed) {
		final int d = buttonEnabled && pressed? 1 : 0;
		g.drawString(font(), text, offsetX + x + (width - font().width(text)) / 2 + 1 + d, offsetY + y + 3 + d, TEXT_COLOR, false);
	}
}
