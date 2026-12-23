package openblocks.paint.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComponent;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentIconButton;
import openblocks.client.gui.component.GuiComponentSprite;
import openblocks.client.gui.component.GuiComponentTextButton;
import openblocks.client.gui.component.GuiComponentTextbox;
import openblocks.client.gui.component.Icon;
import openblocks.paint.DrawingTableBlockEntity;
import openblocks.paint.DrawingTableMenu;

public class DrawingTableScreen extends OBScreen<DrawingTableMenu> {
	private static final Icon ARROW_LEFT = Icon.sheet(BaseComponent.WIDGETS, 0, 82, 16, 16);
	private static final Icon ARROW_UP = Icon.sheet(BaseComponent.WIDGETS, 16, 82, 16, 16);

	private int shownRevision = -1;

	public DrawingTableScreen(DrawingTableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, 176, 204, "openblocks.gui.drawingtable");
	}

	@Override
	protected void addComponents(BaseComposite panel) {
		final DrawingTableBlockEntity table = menu.getOwner();
		final GuiComponentTextButton mode = new GuiComponentTextButton(8, 35, 50, 14, 0xFFFFFF, Component.empty());
		mode.onMouseDown((c, x, y, button) -> menu.send(DrawingTableMenu.ACTION_MODE));
		final GuiComponentIconButton down = new GuiComponentIconButton(116, 43, 0xFFFFFF, ARROW_UP.mirrorHorizontal());
		down.onMouseDown((c, x, y, button) -> menu.send(DrawingTableMenu.ACTION_DOWN));
		final GuiComponentIconButton up = new GuiComponentIconButton(116, 43 - down.getHeight(), 0xFFFFFF, ARROW_UP);
		up.onMouseDown((c, x, y, button) -> menu.send(DrawingTableMenu.ACTION_UP));
		final GuiComponentTextbox text = new GuiComponentTextbox(8, 90, 120, 14);
		text.setMaxLength(DrawingTableMenu.MAX_TEXT);
		final GuiComponentTextButton print = new GuiComponentTextButton(130, 90, 40, 14, 0xFFFFFF, Component.translatable("openblocks.gui.drawingtable.print"));
		print.onMouseDown((c, x, y, button) -> menu.print(text.getText()));

		panel.addComponent(new GuiComponentSprite(80, 34, ARROW_LEFT.mirrorVertical()));
		panel.addComponent(up);
		panel.addComponent(down);
		panel.addComponent(mode);
		panel.addComponent(text);
		panel.addComponent(print);
		mode.bind(() -> {
			final boolean glyphs = table.isGlyphMode();
			mode.setText(Component.translatable(glyphs? "openblocks.gui.drawingtable.glyphs" : "openblocks.gui.drawingtable.stencils"));
			text.setEnabled(glyphs);
			print.setEnabled(glyphs);
			if (shownRevision != table.getTextRevision()) {
				shownRevision = table.getTextRevision();
				text.setText(table.getText());
			}
		});
	}
}
