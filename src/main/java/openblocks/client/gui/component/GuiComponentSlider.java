package openblocks.client.gui.component;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class GuiComponentSlider extends BaseComponent {
	private static final int HANDLE_SIZE = 8;

	private final int width;
	private final double min;
	private final double max;
	private final int steps;
	private final double stepSize;
	private final boolean showValue;
	private final Component label;
	private int step;
	private DoubleConsumer listener;

	public GuiComponentSlider(int x, int y, int width, double min, double max, double value, int steps, boolean showValue, Component label) {
		super(x, y);
		this.width = width;
		this.min = min;
		this.max = max;
		this.steps = steps;
		this.showValue = showValue;
		this.label = label;
		this.stepSize = (double)(width - HANDLE_SIZE - 2) / steps;
		setValue(value);
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int left = offsetX + x;
		final int top = offsetY + y;
		blit(g, left, top, 0, 70, 1, getHeight());
		g.blit(WIDGETS, left + 1, top, width - 2, getHeight(), 1, 70, 1, getHeight(), 256, 256);
		blit(g, left + width - 1, top, 2, 70, 1, getHeight());
		if (label != null) g.drawString(font(), label, left + (width - font().width(label)) / 2, top + 2, TEXT_COLOR, false);
		final int handleX = (int)Math.floor(left + 1 + stepSize * step);
		blit(g, handleX, top + 1, 3, 70, 9, 10);
		if (showValue) {
			final String value = formatValue(getValue());
			g.drawString(font(), value, handleX + 4 - font().width(value) / 2, top + 15, TEXT_COLOR, false);
		}
	}

	protected String formatValue(double value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}

	@Override
	public void mouseDown(int mouseX, int mouseY, int button) {
		super.mouseDown(mouseX, mouseY, button);
		moveTo(mouseX, button);
	}

	@Override
	public void mouseDrag(int mouseX, int mouseY, int button) {
		super.mouseDrag(mouseX, mouseY, button);
		moveTo(mouseX, button);
	}

	private void moveTo(int mouseX, int button) {
		if (button != 0) return;
		final int newStep = Mth.clamp((int)Math.round((mouseX - HANDLE_SIZE / 2) / stepSize), 0, steps);
		if (newStep == step) return;
		step = newStep;
		if (listener != null) listener.accept(getValue());
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return 12;
	}

	public double getValue() {
		return (double)step / steps * (max - min) + min;
	}

	public void setValue(double value) {
		step = Mth.clamp((int)Math.round(steps * (value - min) / (max - min)), 0, steps);
	}

	public void setListener(DoubleConsumer listener) {
		this.listener = listener;
	}
}
