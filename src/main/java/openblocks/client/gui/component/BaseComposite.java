package openblocks.client.gui.component;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class BaseComposite extends BaseComponent {
	protected final List<BaseComponent> components = new ArrayList<>();

	public BaseComposite(int x, int y) {
		super(x, y);
	}

	protected boolean areChildrenActive() {
		return true;
	}

	@Override
	public void init() {
		components.forEach(BaseComponent::init);
	}

	@Override
	public void update() {
		super.update();
		components.forEach(BaseComponent::update);
	}

	@Override
	public int getWidth() {
		return 0;
	}

	@Override
	public int getHeight() {
		return 0;
	}

	public BaseComposite addComponent(BaseComponent component) {
		components.add(component);
		return this;
	}

	public void clearComponents() {
		components.clear();
	}

	protected void renderComponentBackground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {}

	protected void renderComponentForeground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		renderComponentBackground(g, offsetX, offsetY, mouseX, mouseY);
		if (!areChildrenActive()) return;
		for (BaseComponent c : List.copyOf(components))
			if (c.isEnabled()) c.render(g, offsetX + x, offsetY + y, mouseX - x, mouseY - y);
		renderComponentForeground(g, offsetX, offsetY, mouseX, mouseY);
	}

	@Override
	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (!areChildrenActive()) return;
		for (BaseComponent c : List.copyOf(components))
			if (c.isEnabled()) c.renderOverlay(g, offsetX + x, offsetY + y, mouseX - x, mouseY - y);
	}

	@Override
	public boolean charTyped(char ch, int modifiers) {
		if (areChildrenActive()) for (BaseComponent c : List.copyOf(components))
			if (c.isEnabled() && c.charTyped(ch, modifiers)) return true;
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (areChildrenActive()) for (BaseComponent c : List.copyOf(components))
			if (c.isEnabled() && c.keyPressed(key, scan, modifiers)) return true;
		return false;
	}

	/** Lista congelada: os listeners podem mudar o layout durante a execução. */
	private List<BaseComponent> under(int mouseX, int mouseY) {
		if (!areChildrenActive()) return List.of();
		return components.stream().filter(c -> c.isEnabled() && c.isMouseOver(mouseX, mouseY)).toList();
	}

	@Override
	public void mouseDown(int mouseX, int mouseY, int button) {
		super.mouseDown(mouseX, mouseY, button);
		for (BaseComponent c : under(mouseX, mouseY))
			c.mouseDown(mouseX - c.x, mouseY - c.y, button);
	}

	@Override
	public void mouseUp(int mouseX, int mouseY, int button) {
		super.mouseUp(mouseX, mouseY, button);
		for (BaseComponent c : under(mouseX, mouseY))
			c.mouseUp(mouseX - c.x, mouseY - c.y, button);
	}

	@Override
	public void mouseDrag(int mouseX, int mouseY, int button) {
		super.mouseDrag(mouseX, mouseY, button);
		for (BaseComponent c : under(mouseX, mouseY))
			c.mouseDrag(mouseX - c.x, mouseY - c.y, button);
	}

	@Override
	public void tick() {
		components.forEach(BaseComponent::tick);
	}
}
