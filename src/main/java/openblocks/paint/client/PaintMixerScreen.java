package openblocks.paint.client;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentColorPicker;
import openblocks.client.gui.component.GuiComponentLevel;
import openblocks.client.gui.component.GuiComponentPalettePicker;
import openblocks.client.gui.component.GuiComponentProgress;
import openblocks.client.gui.component.GuiComponentRect;
import openblocks.client.gui.component.GuiComponentSlider;
import openblocks.client.gui.component.GuiComponentTextButton;
import openblocks.client.gui.component.GuiComponentTextbox;
import openblocks.core.ColorMeta;
import openblocks.paint.PaintMixerBlockEntity;
import openblocks.paint.PaintMixerBlockEntity.Ink;
import openblocks.paint.PaintMixerMenu;

public class PaintMixerScreen extends OBScreen<PaintMixerMenu> {
	private static final int CYAN = 0xFF4B9FC1;
	private static final int MAGENTA = 0xFFDB7AD5;
	private static final int YELLOW = 0xFFE7E72A;
	private static final int KEY = 0xFF000000;

	private int selected;
	private int shownRevision;
	private boolean shown;
	private GuiComponentColorPicker picker;
	private GuiComponentSlider slider;
	private GuiComponentTextbox textbox;
	private GuiComponentRect box;

	public PaintMixerScreen(PaintMixerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, 176, 200, "openblocks.gui.paintmixer");
	}

	private void addInk(BaseComposite panel, Ink ink, int x, int y, int levelX, int color) {
		panel.addComponent(new GuiComponentRect(x, y, 20, 20, color));
		final GuiComponentLevel level = new GuiComponentLevel(levelX, y + 6, 2, 14, color, 0xFF888888, 0, 2, 0);
		level.bind(() -> level.setValue(menu.getOwner().getInk(ink)));
		panel.addComponent(level);
	}

	@Override
	protected void addComponents(BaseComposite panel) {
		final PaintMixerBlockEntity mixer = menu.getOwner();
		addInk(panel, Ink.CYAN, 121, 74, 118, CYAN);
		addInk(panel, Ink.MAGENTA, 141, 74, 162, MAGENTA);
		addInk(panel, Ink.YELLOW, 121, 94, 118, YELLOW);
		addInk(panel, Ink.BLACK, 141, 94, 162, KEY);

		final GuiComponentProgress progress = new GuiComponentProgress(125, 43, PaintMixerBlockEntity.PROGRESS_TICKS);
		progress.bind(() -> progress.setProgress(mixer.getProgress()));
		panel.addComponent(progress);

		final GuiComponentTextButton mix = new GuiComponentTextButton(125, 57, 30, 13, 0xFFFFFF, Component.literal("Mix"));
		mix.onMouseDown((c, x, y, button) -> menu.mix(selected));
		panel.addComponent(mix);

		textbox = new GuiComponentTextbox(65, 90, 44, 10);
		picker = new GuiComponentColorPicker(10, 20);
		slider = new GuiComponentSlider(10, 75, 100, 0, 255, 0, 255, false, null);
		box = new GuiComponentRect(10, 90, 45, 10, 0xFFFFFF);
		final GuiComponentPalettePicker palette = new GuiComponentPalettePicker(112, 25);
		palette.setAreaSize(5);
		palette.setDrawTooltip(true);
		palette.setPalette(Arrays.stream(ColorMeta.values()).map(c -> new GuiComponentPalettePicker.Entry(c.bitmask, c.rgb, Component.translatable(c.unlocalizedName))).toList());

		palette.setListener(e -> show(e.rgb()));
		textbox.setListener(value -> {
			try {
				final int rgb = Integer.parseInt(value, 16);
				selected = rgb;
				picker.setFromColor(rgb);
				slider.setValue(picker.getTone());
				box.setValue(rgb);
			} catch (NumberFormatException e) {
				// ainda digitando
			}
		});
		picker.setListener(this::picked);
		slider.setListener(value -> {
			picker.setTone((int)value);
			picked(picker.getColor());
		});
		for (var c : List.of(textbox, picker, slider, box, palette))
			panel.addComponent(c);
		box.bind(() -> {
			if (shown && shownRevision == mixer.getColorRevision()) return;
			shown = true;
			shownRevision = mixer.getColorRevision();
			show(mixer.getColor());
		});
	}

	private void picked(int rgb) {
		selected = rgb;
		textbox.setText(hex(rgb));
		box.setValue(rgb);
	}

	private void show(int rgb) {
		picked(rgb);
		picker.setFromColor(rgb);
		slider.setValue(picker.getTone());
	}

	private static String hex(int rgb) {
		return String.format(Locale.ROOT, "%06X", rgb);
	}
}
