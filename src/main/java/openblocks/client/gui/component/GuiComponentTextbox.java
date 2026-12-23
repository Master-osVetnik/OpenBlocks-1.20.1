package openblocks.client.gui.component;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class GuiComponentTextbox extends GuiComponentResizable {
	private final EditBox field;
	private Consumer<String> listener;

	public GuiComponentTextbox(int x, int y, int width, int height) {
		super(x, y, width, height);
		field = new EditBox(font(), x, y, width, height, Component.empty());
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		field.setX(offsetX + x);
		field.setY(offsetY + y);
		field.render(g, offsetX + mouseX, offsetY + mouseY, 0);
	}

	@Override
	public void tick() {
		field.tick();
	}

	@Override
	public void mouseDown(int mouseX, int mouseY, int button) {
		super.mouseDown(mouseX, mouseY, button);
		field.setFocused(true);
		field.mouseClicked(field.getX() + mouseX, field.getY() + mouseY, button);
	}

	@Override
	public boolean charTyped(char c, int modifiers) {
		final boolean used = field.charTyped(c, modifiers);
		if (used) changed();
		return used;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (!field.isFocused() || key == 256) return false;
		final String before = field.getValue();
		field.keyPressed(key, scan, modifiers);
		if (!before.equals(field.getValue())) changed();
		// com foco no campo, as teclas não podem fechar a tela
		return true;
	}

	private void changed() {
		if (listener != null) listener.accept(field.getValue());
	}

	public void setFocused(boolean focused) {
		field.setFocused(focused);
	}

	public String getText() {
		return field.getValue();
	}

	public GuiComponentTextbox setText(String text) {
		field.setValue(text);
		return this;
	}

	public GuiComponentTextbox setMaxLength(int length) {
		field.setMaxLength(length);
		return this;
	}

	public void setListener(Consumer<String> listener) {
		this.listener = listener;
	}
}
