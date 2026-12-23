package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Barra vertical colorida (cores ARGB). */
public class GuiComponentLevel extends GuiComponentResizable {
	private final int levelColor;
	private final int backgroundColor;
	private final float min;
	private final float max;
	private float value;

	public GuiComponentLevel(int x, int y, int width, int height, int levelColor, int backgroundColor, float min, float max, float value) {
		super(x, y, width, height);
		this.levelColor = levelColor;
		this.backgroundColor = backgroundColor;
		this.min = min;
		this.max = max;
		this.value = value;
	}

	public void setValue(float value) {
		this.value = value;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int oX = x + offsetX;
		final int oY = y + offsetY;
		g.fill(oX, oY, oX + width, oY + height, backgroundColor);
		g.fill(oX, oY + height - (int)(Mth.clamp(value, min, max) / max * height), oX + width, oY + height, levelColor);
	}
}
