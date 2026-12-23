package openblocks.client.gui.component;

/** Centraliza os filhos na horizontal. */
public class GuiComponentHCenter extends BaseComposite {
	private final int width;

	public GuiComponentHCenter(int x, int y, int width) {
		super(x, y);
		this.width = width;
	}

	@Override
	public void init() {
		super.init();
		for (BaseComponent c : components)
			c.setX((width - c.getWidth()) / 2);
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return components.stream().mapToInt(c -> c.getY() + c.getHeight()).max().orElse(0);
	}

	public static BaseComposite wrap(int x, int y, int width, BaseComponent component) {
		return new GuiComponentHCenter(x, y, width).addComponent(component);
	}
}
