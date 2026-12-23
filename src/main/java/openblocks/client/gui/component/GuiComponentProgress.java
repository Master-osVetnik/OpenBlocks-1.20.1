package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

public class GuiComponentProgress extends BaseComponent {
	private int progress;
	private float scale;

	public GuiComponentProgress(int x, int y, int maxProgress) {
		super(x, y);
		setMaxProgress(maxProgress);
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		blit(g, offsetX + x, offsetY + y, 0, 38, getWidth(), getHeight());
		blit(g, offsetX + x, offsetY + y, 0, 50, Math.min(getWidth(), Math.round(progress * scale)), getHeight());
	}

	@Override
	public int getWidth() {
		return 29;
	}

	@Override
	public int getHeight() {
		return 12;
	}

	public void setProgress(int progress) {
		this.progress = progress;
	}

	public void setMaxProgress(int maxProgress) {
		scale = maxProgress <= 0? 0 : (float)getWidth() / maxProgress;
	}
}
