package openblocks.client.gui.component;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

/** Botão cujo ícone depende do valor atual. */
public class GuiComponentToggleButton<T> extends GuiComponentButton {
	private final Map<T, Icon> icons;
	private T value;

	public GuiComponentToggleButton(int x, int y, int borderColor, Map<T, Icon> icons) {
		super(x, y, icons.values().stream().mapToInt(Icon::width).max().orElse(0) + 4, icons.values().stream().mapToInt(Icon::height).max().orElse(0) + 4, borderColor);
		this.icons = icons;
	}

	@Override
	protected void renderContents(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY, boolean pressed) {
		final Icon icon = icons.get(value);
		if (icon == null) return;
		final int d = buttonEnabled && pressed? 3 : 2;
		icon.draw(g, offsetX + x + d + (width - 4 - icon.width()) / 2, offsetY + y + d + (height - 4 - icon.height()) / 2);
	}

	public void setValue(T value) {
		this.value = value;
	}
}
