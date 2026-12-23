package openblocks.client.gui.component;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class GuiComponentPalettePicker extends BaseComponent {
	public record Entry(int callback, int rgb, Component name) {}

	private List<Entry> palette = List.of();
	private int rowSize = 2;
	private int areaSize = 4;
	private boolean drawTooltip;
	private Consumer<Entry> listener;

	public GuiComponentPalettePicker(int x, int y) {
		super(x, y);
	}

	private int columnCount() {
		return (palette.size() + rowSize - 1) / rowSize;
	}

	@Override
	public int getWidth() {
		return rowSize * areaSize;
	}

	@Override
	public int getHeight() {
		return columnCount() * areaSize;
	}

	public void setPalette(List<Entry> palette) {
		this.palette = List.copyOf(palette);
	}

	public void setRowSize(int rowSize) {
		this.rowSize = rowSize;
	}

	public void setAreaSize(int areaSize) {
		this.areaSize = areaSize;
	}

	public void setDrawTooltip(boolean drawTooltip) {
		this.drawTooltip = drawTooltip;
	}

	public void setListener(Consumer<Entry> listener) {
		this.listener = listener;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		for (int i = 0; i < palette.size(); i++) {
			final int rx = x + offsetX + i % rowSize * areaSize;
			final int ry = y + offsetY + i / rowSize * areaSize;
			g.fill(rx, ry, rx + areaSize, ry + areaSize, 0xFF000000 | palette.get(i).rgb);
		}
	}

	@Override
	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (!drawTooltip || !isMouseOver(mouseX, mouseY)) return;
		final Entry entry = find(mouseX - x, mouseY - y);
		if (entry != null) drawTooltip(g, List.of(entry.name), offsetX + mouseX, offsetY + mouseY);
	}

	@Override
	public void mouseDown(int mouseX, int mouseY, int button) {
		super.mouseDown(mouseX, mouseY, button);
		final Entry entry = find(mouseX, mouseY);
		if (listener != null && entry != null) listener.accept(entry);
	}

	private Entry find(int mouseX, int mouseY) {
		final int row = mouseX / areaSize;
		final int index = mouseY / areaSize * rowSize + row;
		return row < rowSize && index >= 0 && index < palette.size()? palette.get(index) : null;
	}
}
