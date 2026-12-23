package openblocks.client.gui.component;

import net.minecraft.client.gui.GuiGraphics;

/** Componente principal com abas à direita; só uma fica aberta. */
public class GuiComponentTabWrapper extends BaseComposite {
	private final BaseComponent main;
	private GuiComponentTab activeTab;

	public GuiComponentTabWrapper(int x, int y, BaseComponent main) {
		super(x, y);
		this.main = main;
		addComponent(main);
	}

	@Override
	public BaseComposite addComponent(BaseComponent component) {
		super.addComponent(component);
		if (component instanceof GuiComponentTab tab) {
			tab.setX(tab.getX() + main.getWidth());
			tab.onMouseDown((self, x, y, button) -> {
				if (activeTab != tab) {
					if (activeTab != null) activeTab.setActive(false);
					activeTab = tab;
					tab.setActive(true);
				} else if (tab.isOrigin(x, y)) {
					tab.setActive(false);
					activeTab = null;
				}
			});
		}
		return this;
	}

	@Override
	protected void renderComponentBackground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		int oY = main.getY() + 4;
		for (BaseComponent c : components)
			if (c instanceof GuiComponentTab) {
				c.setY(oY);
				oY += c.getHeight() - 1;
			}
	}

	@Override
	public boolean isMouseOver(int mouseX, int mouseY) {
		return components.stream().anyMatch(c -> c.isEnabled() && c.isMouseOver(mouseX - x, mouseY - y));
	}

	@Override
	public int getWidth() {
		return components.stream().mapToInt(c -> c.getX() + c.getWidth()).max().orElse(0);
	}

	@Override
	public int getHeight() {
		return components.stream().mapToInt(c -> c.getY() + c.getHeight()).max().orElse(0);
	}
}
