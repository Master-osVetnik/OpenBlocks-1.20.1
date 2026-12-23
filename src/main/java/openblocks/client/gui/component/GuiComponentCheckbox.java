package openblocks.client.gui.component;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentCheckbox extends BaseComponent {
	private boolean value;
	private Consumer<Boolean> listener;

	public GuiComponentCheckbox(int x, int y, boolean value) {
		super(x, y);
		this.value = value;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		blit(g, offsetX + x, offsetY + y, value? 16 : 0, 62, 8, 8);
	}

	@Override
	public void mouseDown(int x, int y, int button) {
		super.mouseDown(x, y, button);
		value = !value;
		if (listener != null) listener.accept(value);
	}

	@Override
	public int getWidth() {
		return 8;
	}

	@Override
	public int getHeight() {
		return 8;
	}

	public void setValue(boolean value) {
		this.value = value;
	}

	public void setListener(Consumer<Boolean> listener) {
		this.listener = listener;
	}
}
