package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public class GuiComponentItemStack extends BaseComponent {
	private ItemStack stack;
	private final boolean drawTooltip;
	private final float scale;

	public GuiComponentItemStack(int x, int y, ItemStack stack, boolean drawTooltip, float scale) {
		super(x, y);
		this.stack = stack;
		this.drawTooltip = drawTooltip;
		this.scale = scale;
	}

	public void setStack(ItemStack stack) {
		this.stack = stack;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		g.pose().pushPose();
		g.pose().translate(offsetX + x, offsetY + y, 0);
		g.pose().scale(scale, scale, 1);
		drawItem(g, stack, 0, 0);
		g.pose().popPose();
	}

	@Override
	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (drawTooltip && !stack.isEmpty() && isMouseOver(mouseX, mouseY)) g.renderTooltip(font(), stack, offsetX + mouseX, offsetY + mouseY);
	}

	@Override
	public int getWidth() {
		return (int)(16 * scale);
	}

	@Override
	public int getHeight() {
		return (int)(16 * scale);
	}
}
