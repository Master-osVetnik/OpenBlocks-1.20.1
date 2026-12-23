package openblocks.client.gui.component;

public abstract class GuiComponentResizable extends BaseComponent {
	protected int width;
	protected int height;

	protected GuiComponentResizable(int x, int y, int width, int height) {
		super(x, y);
		this.width = width;
		this.height = height;
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return height;
	}

	public void setSize(int width, int height) {
		this.width = width;
		this.height = height;
	}
}
