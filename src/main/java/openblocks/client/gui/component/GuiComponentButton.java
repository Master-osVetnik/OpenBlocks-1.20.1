package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public abstract class GuiComponentButton extends GuiComponentResizable {
	private static final BoxRenderer NORMAL = new BoxRenderer(0, 10);
	private static final BoxRenderer PRESSED = new BoxRenderer(20, 10);
	private static final BoxRenderer DISABLED = new BoxRenderer(40, 10);

	private final int borderColor;
	protected boolean buttonEnabled = true;

	protected GuiComponentButton(int x, int y, int width, int height, int borderColor) {
		super(x, y, width, height);
		this.borderColor = borderColor;
	}

	public void setButtonEnabled(boolean enabled) {
		buttonEnabled = enabled;
	}

	public boolean isButtonEnabled() {
		return buttonEnabled;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final boolean pressed = isMouseOver(mouseX, mouseY) && isLeftDown();
		(buttonEnabled? pressed? PRESSED : NORMAL : DISABLED).render(g, x + offsetX, y + offsetY, width, height, borderColor);
		renderContents(g, offsetX, offsetY, mouseX, mouseY, pressed);
	}

	protected abstract void renderContents(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY, boolean pressed);
}
