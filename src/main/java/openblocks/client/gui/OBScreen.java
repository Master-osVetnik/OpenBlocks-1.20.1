package openblocks.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentPanel;

/** Tela montada com componentes do OpenModsLib (BaseGuiContainer/SyncedGuiContainer). */
public abstract class OBScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
	/** Painel principal; adicione os componentes em {@link #addComponents}. */
	protected GuiComponentPanel panel;
	protected BaseComposite root;

	protected OBScreen(M menu, Inventory inventory, int width, int height, String titleKey) {
		super(menu, inventory, Component.translatable(titleKey));
		this.imageWidth = width;
		this.imageHeight = height;
	}

	/** Raiz da tela; as telas com abas embrulham o painel aqui. */
	protected BaseComposite createRoot() {
		addComponents(panel);
		return panel;
	}

	protected abstract void addComponents(BaseComposite panel);

	@Override
	protected void init() {
		super.init();
		if (root == null) {
			panel = new GuiComponentPanel(0, 0, imageWidth, imageHeight, menu);
			root = createRoot();
		}
		root.init();
		titleLabelX = (imageWidth - font.width(title)) / 2;
		titleLabelY = 6;
		inventoryLabelY = imageHeight - 96 + 2;
	}

	@Override
	protected void containerTick() {
		root.tick();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		renderBackground(g);
		super.render(g, mouseX, mouseY, partial);
		g.pose().pushPose();
		g.pose().translate(0, 0, 300);
		root.renderOverlay(g, leftPos, topPos, mouseX - leftPos, mouseY - topPos);
		g.pose().popPose();
		renderTooltip(g, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
		root.update();
		root.render(g, leftPos, topPos, mouseX - leftPos, mouseY - topPos);
	}

	private boolean over(double x, double y) {
		return root.isMouseOver((int)x - leftPos, (int)y - topPos);
	}

	@Override
	protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
		// clicar numa aba não pode jogar fora o item do cursor
		return !over(x, y) && super.hasClickedOutside(x, y, left, top, button);
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		final boolean result = super.mouseClicked(x, y, button);
		if (!over(x, y)) return result;
		root.mouseDown((int)x - leftPos, (int)y - topPos, button);
		return true;
	}

	@Override
	public boolean mouseReleased(double x, double y, int button) {
		final boolean result = super.mouseReleased(x, y, button);
		if (!over(x, y)) return result;
		root.mouseUp((int)x - leftPos, (int)y - topPos, button);
		return true;
	}

	@Override
	public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
		final boolean result = super.mouseDragged(x, y, button, dx, dy);
		if (!over(x, y)) return result;
		root.mouseDrag((int)x - leftPos, (int)y - topPos, button);
		return true;
	}

	@Override
	public boolean charTyped(char c, int modifiers) {
		return root.charTyped(c, modifiers) || super.charTyped(c, modifiers);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		return root.keyPressed(key, scan, modifiers) || super.keyPressed(key, scan, modifiers);
	}
}
