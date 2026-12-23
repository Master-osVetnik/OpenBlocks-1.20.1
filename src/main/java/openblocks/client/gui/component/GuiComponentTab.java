package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Aba lateral que se abre com animação. */
public class GuiComponentTab extends BaseComposite {
	private static final int FOLDED = 24;
	private static final BoxRenderer BOX = new BoxRenderer(0, 5, true);

	private final int color;
	private final ItemStack icon;
	private final int expandedWidth;
	private final int expandedHeight;
	private boolean active;
	private double dWidth = FOLDED;
	private double dHeight = FOLDED;

	public GuiComponentTab(int color, ItemStack icon, int expandedWidth, int expandedHeight) {
		super(-5, 0);
		this.color = color;
		this.icon = icon;
		this.expandedWidth = expandedWidth;
		this.expandedHeight = expandedHeight;
	}

	@Override
	public int getWidth() {
		return (int)Math.round(dWidth);
	}

	@Override
	public int getHeight() {
		return (int)Math.round(dHeight);
	}

	@Override
	protected boolean areChildrenActive() {
		return active && getWidth() == expandedWidth && getHeight() == expandedHeight;
	}

	@Override
	protected void renderComponentBackground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int targetWidth = active? expandedWidth : FOLDED;
		final int targetHeight = active? expandedHeight : FOLDED;
		if (getWidth() != targetWidth) dWidth += (targetWidth - dWidth) / 4;
		if (getHeight() != targetHeight) dHeight += (targetHeight - dHeight) / 4;
		BOX.render(g, offsetX + x, offsetY + y, getWidth(), getHeight(), color);
		drawItem(g, icon, offsetX + x + 3, offsetY + y + 3);
	}

	public boolean isOrigin(int x, int y) {
		return x < FOLDED && y < FOLDED;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
