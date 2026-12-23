package openblocks.client.gui.component;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** Fundo da janela mais os quadros dos slots. */
public class GuiComponentPanel extends BaseComposite {
	private static final BoxRenderer BOX = new BoxRenderer(0, 5);

	@FunctionalInterface
	public interface SlotRenderer {
		void render(GuiGraphics g, int x, int y, Slot slot);
	}

	public static final SlotRenderer NORMAL_SLOT = (g, x, y, slot) -> blit(g, x - 1, y - 1, 0, 20, 18, 18);
	public static final SlotRenderer BIG_SLOT = (g, x, y, slot) -> blit(g, x - 5, y - 5, 29, 20, 26, 26);
	public static final SlotRenderer NO_SLOT = (g, x, y, slot) -> {};

	public static SlotRenderer coloredSlot(int color) {
		return (g, x, y, slot) -> {
			setColor(g, color);
			blit(g, x - 1, y - 1, 0, 20, 18, 18);
			resetColor(g);
		};
	}

	public static SlotRenderer iconSlot(Icon icon, int dx, int dy) {
		return (g, x, y, slot) -> icon.draw(g, x + dx, y + dy);
	}

	private final Map<Integer, SlotRenderer> slotRenderers = new HashMap<>();
	private final AbstractContainerMenu container;
	private final int width;
	private final int height;

	public GuiComponentPanel(int x, int y, int width, int height, AbstractContainerMenu container) {
		super(x, y);
		this.width = width;
		this.height = height;
		this.container = container;
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return height;
	}

	public void setSlotRenderer(int slotId, SlotRenderer renderer) {
		slotRenderers.put(slotId, renderer);
	}

	@Override
	protected void renderComponentBackground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		BOX.render(g, x + offsetX, y + offsetY, width, height, 0xFFFFFF);
	}

	@Override
	protected void renderComponentForeground(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (container == null) return;
		for (Slot slot : container.slots)
			if (slot.isActive()) slotRenderers.getOrDefault(slot.index, NORMAL_SLOT).render(g, offsetX + x + slot.x, offsetY + y + slot.y, slot);
	}
}
