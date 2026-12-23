package openblocks.client.gui.component;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** Texto com quebra de linha, escala e dica opcional. */
public class GuiComponentLabel extends BaseComponent {
	private Component text;
	private float scale = 1;
	private int maxWidth;
	private int maxHeight;
	private int additionalLineHeight;
	private List<FormattedCharSequence> lines;
	private List<Component> tooltip = List.of();

	public GuiComponentLabel(int x, int y, Component text) {
		this(x, y, -1, -1, text);
	}

	/** Largura/altura -1: do tamanho do texto / uma linha. */
	public GuiComponentLabel(int x, int y, int width, int height, Component text) {
		super(x, y);
		this.text = text;
		this.maxWidth = width;
		this.maxHeight = height;
	}

	private List<FormattedCharSequence> lines() {
		if (lines == null) lines = font().split((FormattedText)text, getMaxTextWidth());
		return lines;
	}

	private int getMaxTextWidth() {
		return maxWidth < 0? Integer.MAX_VALUE : (int)(maxWidth / scale);
	}

	private int lineHeight() {
		return font().lineHeight + additionalLineHeight;
	}

	private int visibleLines() {
		final int height = maxHeight < 0? font().lineHeight : maxHeight;
		return Math.min(lines().size(), (int)Math.floor(height / scale / lineHeight()));
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		g.pose().pushPose();
		g.pose().translate(offsetX + x, offsetY + y, 1);
		g.pose().scale(scale, scale, 1);
		for (int i = 0; i < visibleLines(); i++)
			g.drawString(font(), lines().get(i), 0, i * lineHeight(), TEXT_COLOR, false);
		g.pose().popPose();
	}

	@Override
	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (!tooltip.isEmpty() && isMouseOver(mouseX, mouseY)) drawTooltip(g, tooltip, offsetX + mouseX, offsetY + mouseY);
	}

	public GuiComponentLabel setScale(float scale) {
		this.scale = scale;
		lines = null;
		return this;
	}

	public GuiComponentLabel setMaxHeight(int maxHeight) {
		this.maxHeight = maxHeight;
		return this;
	}

	public GuiComponentLabel setMaxWidth(int maxWidth) {
		this.maxWidth = maxWidth;
		lines = null;
		return this;
	}

	public GuiComponentLabel setAdditionalLineHeight(int lh) {
		additionalLineHeight = lh;
		return this;
	}

	public GuiComponentLabel setTooltip(List<Component> tooltip) {
		this.tooltip = tooltip;
		return this;
	}

	public void setText(Component text) {
		if (text.equals(this.text)) return;
		this.text = text;
		lines = null;
	}

	public Component getText() {
		return text;
	}

	@Override
	public int getWidth() {
		return (int)Math.ceil(lines().stream().mapToInt(font()::width).max().orElse(0) * scale);
	}

	@Override
	public int getHeight() {
		return (int)Math.ceil(visibleLines() * lineHeight() * scale);
	}
}
