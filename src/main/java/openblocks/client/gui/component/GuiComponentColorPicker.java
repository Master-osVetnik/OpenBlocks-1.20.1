package openblocks.client.gui.component;

import java.awt.Color;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;

/** Seletor de matiz/brilho; "tone" (saturação) vem de um controle separado. */
public class GuiComponentColorPicker extends BaseComponent {
	private int pointX;
	private int pointY;
	private int tone;
	private IntConsumer listener;

	public GuiComponentColorPicker(int x, int y) {
		super(x, y);
	}

	public int getColor() {
		return Color.HSBtoRGB(pointX * 0.01f, 1.0f - tone / 255f, 1.0f - pointY * 0.02f) & 0xFFFFFF;
	}

	public void setFromColor(int col) {
		final float[] hsb = Color.RGBtoHSB(col >> 16 & 0xFF, col >> 8 & 0xFF, col & 0xFF, null);
		pointX = (int)(hsb[0] * 100);
		pointY = (int)((1.0f - hsb[2]) * 50);
		tone = 255 - (int)(hsb[1] * 255);
	}

	public int getTone() {
		return tone;
	}

	public void setTone(int tone) {
		this.tone = tone;
	}

	@Override
	public int getWidth() {
		return 100;
	}

	@Override
	public int getHeight() {
		return 70;
	}

	public int getColorsHeight() {
		return getHeight() - 20;
	}

	private void select(int mouseX, int mouseY) {
		if (mouseY > getColorsHeight()) return;
		pointX = mouseX;
		pointY = mouseY;
		if (listener != null) listener.accept(getColor());
	}

	@Override
	public void mouseDown(int mouseX, int mouseY, int button) {
		super.mouseDown(mouseX, mouseY, button);
		select(mouseX, mouseY);
	}

	@Override
	public void mouseDrag(int mouseX, int mouseY, int button) {
		super.mouseDrag(mouseX, mouseY, button);
		select(mouseX, mouseY);
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int rx = offsetX + x;
		final int ry = offsetY + y;
		blit(g, rx, ry, 156, 206, getWidth(), getColorsHeight());
		g.fill(rx, ry, rx + getWidth(), ry + getColorsHeight(), tone << 24 | 0xFFFFFF);
		g.fillGradient(rx, ry, rx + getWidth(), ry + getColorsHeight(), 0x00000000, 0xFF000000);
		g.fill(rx + pointX - 1, ry + pointY - 1, rx + pointX + 1, ry + pointY + 1, 0xCCCC0000);
	}

	public void setListener(IntConsumer listener) {
		this.listener = listener;
	}
}
