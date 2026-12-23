package openblocks.client.gui.component;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

public class GuiComponentTankLevel extends GuiComponentResizable {
	private static final BoxRenderer BOX = new BoxRenderer(0, 0);

	private FluidStack fluid = FluidStack.EMPTY;
	private int capacity;
	private boolean displayFluidName = true;

	public GuiComponentTankLevel(int x, int y, int width, int height, int capacity) {
		super(x, y, width, height);
		this.capacity = capacity;
	}

	@Override
	public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		final int px = offsetX + x;
		final int py = offsetY + y;
		BOX.render(g, px, py, width, height, 0xC6C6C6);
		if (fluid.isEmpty() || capacity <= 0) return;
		final IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
		final TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
		final int tint = ext.getTintColor(fluid);
		final int fluidHeight = (int)((height - 3) * Mth.clamp((double)fluid.getAmount() / capacity, 0, 1));
		// ladrilha o ícone em vez de esticá-lo pela altura toda
		RenderSystem.enableBlend();
		g.enableScissor(px + 3, py + height - fluidHeight, px + width - 3, py + height - 3);
		g.setColor((tint >> 16 & 0xFF) / 255f, (tint >> 8 & 0xFF) / 255f, (tint & 0xFF) / 255f, 1);
		for (int dy = 16; dy < fluidHeight + 16; dy += 16)
			for (int dx = 0; dx < width - 6; dx += 16)
				g.blit(px + 3 + dx, py + height - 3 - dy, 0, 16, 16, sprite);
		resetColor(g);
		g.disableScissor();
	}

	@Override
	public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
		if (fluid.isEmpty() || !isMouseOver(mouseX, mouseY)) return;
		final Component amount = Component.literal(fluid.getAmount() + "/" + capacity);
		drawTooltip(g, displayFluidName? List.of(fluid.getDisplayName(), amount) : List.of(amount), offsetX + mouseX, offsetY + mouseY);
	}

	public void setDisplayFluidNameInTooltip(boolean enabled) {
		displayFluidName = enabled;
	}

	public void setFluid(FluidStack fluid) {
		this.fluid = fluid;
	}

	public void setCapacity(int capacity) {
		this.capacity = capacity;
	}
}
