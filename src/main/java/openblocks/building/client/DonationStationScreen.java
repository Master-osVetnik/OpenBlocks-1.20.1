package openblocks.building.client;

import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModContainer;
import openblocks.building.DonationStationMenu;
import openblocks.building.DonationUrls;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.client.gui.component.GuiComponentTextButton;

public class DonationStationScreen extends OBScreen<DonationStationMenu> {
	private static final int AUTHORS_WIDTH = 115;
	private static final int AUTHORS_LINES = 4;
	private static final float AUTHORS_SCALE = 0.5F;

	public DonationStationScreen(DonationStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, 176, 172, "openblocks.gui.donationstation");
	}

	private ItemStack stack() {
		return menu.getSlot(0).getItem();
	}

	@Override
	protected void addComponents(BaseComposite panel) {
		final GuiComponentLabel name = new GuiComponentLabel(55, 31, 100, 10, Component.empty());
		final GuiComponentLabel authors = new GuiComponentLabel(55, 42, AUTHORS_WIDTH, 18, Component.empty()).setScale(AUTHORS_SCALE);
		final GuiComponentTextButton donate = new GuiComponentTextButton(31, 60, 115, 13, 0xFFFFFF, Component.literal("Donate to the author"));
		donate.onMouseDown((c, x, y, button) -> open(DonationUrls.getUrl(DonationUrls.findMod(stack()))));
		panel.addComponent(name).addComponent(authors).addComponent(donate);
		panel.bind(() -> {
			final ItemStack stack = stack();
			final ModContainer mod = DonationUrls.findMod(stack);
			final Component text = Component.literal(DonationUrls.getAuthors(mod));
			donate.setButtonEnabled(DonationUrls.getUrl(mod) != null);
			name.setText(stack.isEmpty()? Component.empty() : Component.literal(mod == null? "Vanilla / Unknown" : mod.getModInfo().getDisplayName()));
			authors.setText(text);
			authors.setTooltip(font.width(text) * AUTHORS_SCALE > AUTHORS_WIDTH * AUTHORS_LINES? List.of(text) : List.of());
		});
	}

	private void open(String url) {
		if (url == null) return;
		if (minecraft.options.chatLinksPrompt().get()) ConfirmLinkScreen.confirmLinkNow(url, this, false);
		else Util.getPlatform().openUri(url);
	}
}
