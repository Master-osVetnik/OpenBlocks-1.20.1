package openblocks.client.gui.component;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import openblocks.OBRegistry;

/** Componente de tela do OpenModsLib. Posições são relativas ao pai; offset é a posição do pai na tela. */
public abstract class BaseComponent {
	public static final ResourceLocation WIDGETS = OBRegistry.id("textures/gui/components.png");
	public static final int TEXT_COLOR = 4210752;

	@FunctionalInterface
	public interface MouseListener {
		void onMouse(BaseComponent component, int x, int y, int button);
	}

	protected int x;
	protected int y;
	private boolean enabled = true;
	private MouseListener mouseDownListener;
	private MouseListener mouseUpListener;
	private MouseListener mouseDragListener;
	private List<Runnable> updaters;

	protected BaseComponent(int x, int y) {
		this.x = x;
		this.y = y;
	}

	public void setX(int x) {
		this.x = x;
	}

	public void setY(int y) {
		this.y = y;
	}

	public int getX() {
		return x;
	}

	public int getY() {
		return y;
	}

	public abstract int getWidth();

	public abstract int getHeight();

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean isMouseOver(int mouseX, int mouseY) {
		return mouseX >= x && mouseX < x + getWidth() && mouseY >= y && mouseY < y + getHeight();
	}

	public void onMouseDown(MouseListener l) {
		mouseDownListener = l;
	}

	public void onMouseUp(MouseListener l) {
		mouseUpListener = l;
	}

	public void onMouseDrag(MouseListener l) {
		mouseDragListener = l;
	}

	/** Copia valores da máquina para o componente antes de cada quadro (substitui os listeners de sincronização). */
	public void bind(Runnable updater) {
		if (updaters == null) updaters = new ArrayList<>();
		updaters.add(updater);
	}

	/** Chamado uma vez por quadro, inclusive para componentes invisíveis. */
	public void update() {
		if (updaters != null) updaters.forEach(Runnable::run);
	}

	/** Chamado quando a tela é (re)inicializada. */
	public void init() {}

	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {}

	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {}

	public boolean charTyped(char c, int modifiers) {
		return false;
	}

	public boolean keyPressed(int key, int scan, int modifiers) {
		return false;
	}

	public void mouseDown(int mouseX, int mouseY, int button) {
		if (mouseDownListener != null) mouseDownListener.onMouse(this, mouseX, mouseY, button);
	}

	public void mouseUp(int mouseX, int mouseY, int button) {
		if (mouseUpListener != null) mouseUpListener.onMouse(this, mouseX, mouseY, button);
	}

	public void mouseDrag(int mouseX, int mouseY, int button) {
		if (mouseDragListener != null) mouseDragListener.onMouse(this, mouseX, mouseY, button);
	}

	public void tick() {}

	// ---- utilitários

	protected static Font font() {
		return Minecraft.getInstance().font;
	}

	protected static boolean isLeftDown() {
		return Minecraft.getInstance().mouseHandler.isLeftPressed();
	}

	protected static void blit(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
		g.blit(WIDGETS, x, y, u, v, w, h);
	}

	protected static void setColor(GuiGraphics g, int rgb) {
		g.setColor((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1);
	}

	protected static void resetColor(GuiGraphics g) {
		g.setColor(1, 1, 1, 1);
	}

	protected static void drawItem(GuiGraphics g, ItemStack stack, int x, int y) {
		if (!stack.isEmpty()) g.renderItem(stack, x, y);
	}

	protected static void drawTooltip(GuiGraphics g, List<Component> lines, int x, int y) {
		if (!lines.isEmpty()) g.renderComponentTooltip(font(), lines, x, y);
	}
}
