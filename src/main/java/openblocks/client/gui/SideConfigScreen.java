package openblocks.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentCheckbox;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.client.gui.component.GuiComponentSideSelector;
import openblocks.client.gui.component.GuiComponentTab;
import openblocks.client.gui.component.GuiComponentTabWrapper;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBMenu;
import openblocks.core.SideConfig;

/** Tela com uma aba de lados por canal (GuiConfigurableSlots). */
public abstract class SideConfigScreen<T extends OBBlockEntity & SideConfig.Holder, M extends OBMenu<T>> extends OBScreen<M> {
	protected SideConfigScreen(M menu, Inventory inventory, int width, int height, String titleKey) {
		super(menu, inventory, width, height, titleKey);
	}

	/** Cor, ícone, largura e altura da aba e o texto da caixa "automático". */
	public record TabInfo(int color, ItemStack icon, int width, int height, Component label) {}

	protected abstract TabInfo getTab(int channel);

	@Override
	protected BaseComposite createRoot() {
		addComponents(panel);
		final T owner = menu.getOwner();
		final SideConfig config = owner.getSideConfig();
		final GuiComponentTabWrapper tabs = new GuiComponentTabWrapper(0, 0, panel);
		for (int i = 0; i < config.channels(); i++) {
			final int channel = i;
			final TabInfo info = getTab(channel);
			final GuiComponentTab tab = new GuiComponentTab(info.color, info.icon, info.width, info.height);
			final GuiComponentSideSelector selector = new GuiComponentSideSelector(15, 15, 40, owner.getBlockState(), owner, true);
			selector.bind(() -> selector.setValue(config.sides(channel)));
			selector.setListener((side, on) -> menu.sendToggleSide(channel, side));
			final GuiComponentCheckbox checkbox = new GuiComponentCheckbox(10, 82, false);
			checkbox.bind(() -> checkbox.setValue(config.auto(channel)));
			checkbox.setListener(v -> menu.sendAuto(channel, v));
			tab.addComponent(selector);
			tab.addComponent(checkbox);
			tab.addComponent(new GuiComponentLabel(22, 82, info.label));
			tabs.addComponent(tab);
		}
		return tabs;
	}
}
