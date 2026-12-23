package openblocks.utility.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.utility.BigButtonMenu;

public class BigButtonScreen extends OBScreen<BigButtonMenu> {
	public BigButtonScreen(BigButtonMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, 176, 182, "openblocks.gui.bigbutton");
	}

	@Override
	protected void addComponents(BaseComposite panel) {
		final GuiComponentLabel ticks = new GuiComponentLabel(7, 75, 162, -1, Component.empty());
		ticks.bind(() -> {
			final int total = menu.getOwner().getTickTime();
			ticks.setText(Component.translatable("openblocks.misc.total_ticks", total, String.format(Locale.ROOT, "%.2f", total / 20.0)));
		});
		panel.addComponent(ticks);
	}
}
