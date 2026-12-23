package openblocks.machine.client;

import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import openblocks.Config;
import openblocks.client.gui.OBScreen;
import openblocks.client.gui.SideConfigScreen;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentCheckbox;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.client.gui.component.GuiComponentPanel;
import openblocks.client.gui.component.GuiComponentProgress;
import openblocks.client.gui.component.GuiComponentSideSelector;
import openblocks.client.gui.component.GuiComponentSlider;
import openblocks.client.gui.component.GuiComponentSprite;
import openblocks.client.gui.component.GuiComponentTab;
import openblocks.client.gui.component.GuiComponentTabWrapper;
import openblocks.client.gui.component.GuiComponentTankLevel;
import openblocks.client.gui.component.GuiComponentToggleButton;
import openblocks.client.gui.component.Icon;
import openblocks.core.ColorMeta;
import openblocks.core.OBMenu;
import openblocks.machine.AutoAnvilBlockEntity;
import openblocks.machine.AutoEnchantmentTableBlockEntity;
import openblocks.machine.FluidXpUtils;
import openblocks.machine.ItemDropperBlockEntity;
import openblocks.machine.MachineMenus;
import openblocks.machine.SidedMachineBlockEntity;
import openblocks.machine.VacuumHopperBlockEntity;
import openblocks.machine.XpBottlerBlockEntity;

final class MachineScreens {
	private MachineScreens() {}

	private static Component tr(String key, Object... args) {
		return Component.translatable("openblocks." + key, args);
	}

	private static ItemStack enchantedPickaxe() {
		final ItemStack result = new ItemStack(Items.DIAMOND_PICKAXE);
		result.enchant(Enchantments.BLOCK_FORTUNE, 1);
		return result;
	}

	private static GuiComponentTankLevel fluidLevel(int y, SidedMachineBlockEntity owner) {
		final GuiComponentTankLevel level = new GuiComponentTankLevel(140, y, 17, 37, owner.getTank().getCapacity());
		level.bind(() -> level.setFluid(owner.getTank().getFluid()));
		return level;
	}

	/** Tanque medido em níveis de experiência. */
	private static GuiComponentTankLevel xpLevel(int maxLevels, SidedMachineBlockEntity owner) {
		final GuiComponentTankLevel level = new GuiComponentTankLevel(140, 30, 17, 37, maxLevels);
		level.setDisplayFluidNameInTooltip(false);
		level.bind(() -> level.setFluid(FluidXpUtils.fluidToLevels(owner.getTank().getFluid())));
		return level;
	}

	private abstract static class Sided<T extends SidedMachineBlockEntity, M extends OBMenu<T>> extends SideConfigScreen<T, M> {
		Sided(M menu, Inventory inventory, int height, String titleKey) {
			super(menu, inventory, 176, height, titleKey);
		}

		static TabInfo tab(ColorMeta color, ItemStack icon, String label) {
			return new TabInfo(color.rgb, icon, 100, 100, tr(label));
		}

		static TabInfo tab(ColorMeta color, ItemLike icon, String label) {
			return tab(color, new ItemStack(icon), label);
		}
	}

	static class XpBottler extends Sided<XpBottlerBlockEntity, MachineMenus.XpBottler> {
		XpBottler(MachineMenus.XpBottler menu, Inventory inventory, Component title) {
			super(menu, inventory, 151, "openblocks.gui.xpbottler");
		}

		@Override
		protected void addComponents(BaseComposite panel) {
			final XpBottlerBlockEntity owner = menu.getOwner();
			panel.addComponent(fluidLevel(18, owner));
			final GuiComponentProgress progress = new GuiComponentProgress(72, 33, XpBottlerBlockEntity.PROGRESS_TICKS);
			progress.bind(() -> progress.setProgress(owner.getProgress()));
			panel.addComponent(progress);
		}

		@Override
		protected TabInfo getTab(int channel) {
			return switch (channel) {
				case XpBottlerBlockEntity.CHANNEL_INPUT -> tab(ColorMeta.BLUE, Items.GLASS_BOTTLE, "gui.autoextract");
				case XpBottlerBlockEntity.CHANNEL_XP -> tab(ColorMeta.GREEN, Items.BUCKET, "gui.autodrink");
				default -> tab(ColorMeta.LIGHT_BLUE, Items.EXPERIENCE_BOTTLE, "gui.autoeject");
			};
		}
	}

	static class AutoAnvil extends Sided<AutoAnvilBlockEntity, MachineMenus.AutoAnvil> {
		AutoAnvil(MachineMenus.AutoAnvil menu, Inventory inventory, Component title) {
			super(menu, inventory, 175, "openblocks.gui.autoanvil");
		}

		@Override
		protected void addComponents(BaseComposite panel) {
			panel.addComponent(new GuiComponentSprite(80, 34, Icon.HAMMER));
			panel.addComponent(new GuiComponentSprite(36, 41, Icon.PLUS));
			panel.addComponent(xpLevel(AutoAnvilBlockEntity.MAX_STORED_LEVELS, menu.getOwner()));
		}

		@Override
		protected TabInfo getTab(int channel) {
			return switch (channel) {
				case AutoAnvilBlockEntity.CHANNEL_TOOL -> tab(ColorMeta.BLUE, Items.DIAMOND_PICKAXE, "gui.autoextract");
				case AutoAnvilBlockEntity.CHANNEL_MODIFIER -> tab(ColorMeta.LIGHT_BLUE, Items.ENCHANTED_BOOK, "gui.autoextract");
				case AutoAnvilBlockEntity.CHANNEL_XP -> tab(ColorMeta.YELLOW, Items.BUCKET, "gui.autodrink");
				default -> tab(ColorMeta.GREEN, enchantedPickaxe(), "gui.autoeject");
			};
		}
	}

	static class AutoEnchantmentTable extends Sided<AutoEnchantmentTableBlockEntity, MachineMenus.AutoEnchantmentTable> {
		private static final ResourceLocation VANILLA = new ResourceLocation("textures/gui/container/enchanting_table.png");

		AutoEnchantmentTable(MachineMenus.AutoEnchantmentTable menu, Inventory inventory, Component title) {
			super(menu, inventory, 175, "openblocks.gui.autoenchantmenttable");
		}

		@Override
		protected void addComponents(BaseComposite root) {
			final AutoEnchantmentTableBlockEntity owner = menu.getOwner();
			panel.setSlotRenderer(MachineMenus.AutoEnchantmentTable.LAPIS_MENU_SLOT, GuiComponentPanel.iconSlot(Icon.sheet(VANILLA, 34, 46, 18, 18), -1, -1));

			final GuiComponentSlider limit = new GuiComponentSlider(44, 39, 45, 1, AutoEnchantmentTableBlockEntity.MAX_POWER, 1, AutoEnchantmentTableBlockEntity.MAX_POWER - 1, true, tr("gui.limit"));
			limit.bind(() -> limit.setValue(owner.getPowerLimit()));
			limit.setListener(v -> menu.sendValue(MachineMenus.AutoEnchantmentTable.ACTION_POWER, (int)Math.round(v)));
			root.addComponent(limit);

			final GuiComponentLabel power = new GuiComponentLabel(40, 25, Component.literal("0")).setMaxWidth(100);
			power.bind(() -> {
				final Component text = tr("gui.available_power", owner.getAvailablePower());
				if (text.equals(power.getText())) return;
				power.setText(text);
				// traduções compridas quebravam a linha e escondiam o número
				power.setScale(Math.min(1, 99f / font.width(text)));
			});
			root.addComponent(power);

			root.addComponent(xpLevel(AutoEnchantmentTableBlockEntity.MAX_STORED_LEVELS, owner));

			final GuiComponentToggleButton<Integer> level = new GuiComponentToggleButton<>(16, 60, 0xFFFFFF, Map.of(
					0, Icon.sheet(VANILLA, 0, 223, 16, 16), 1, Icon.sheet(VANILLA, 16, 223, 16, 16), 2, Icon.sheet(VANILLA, 32, 223, 16, 16)));
			level.bind(() -> level.setValue(owner.getSelectedLevel()));
			level.onMouseDown((c, x, y, button) -> menu.sendValue(MachineMenus.AutoEnchantmentTable.ACTION_LEVEL, (owner.getSelectedLevel() + 1) % 3));
			root.addComponent(level);
		}

		@Override
		protected TabInfo getTab(int channel) {
			return switch (channel) {
				case AutoEnchantmentTableBlockEntity.CHANNEL_TOOL -> tab(ColorMeta.BLUE, Items.DIAMOND_PICKAXE, "gui.autoextract");
				case AutoEnchantmentTableBlockEntity.CHANNEL_LAPIS -> tab(ColorMeta.BLUE, Items.LAPIS_LAZULI, "gui.autoextract");
				case AutoEnchantmentTableBlockEntity.CHANNEL_XP -> tab(ColorMeta.GREEN, Items.BUCKET, "gui.autodrink");
				default -> tab(ColorMeta.LIGHT_BLUE, enchantedPickaxe(), "gui.autoeject");
			};
		}
	}

	static class VacuumHopper extends OBScreen<MachineMenus.VacuumHopper> {
		VacuumHopper(MachineMenus.VacuumHopper menu, Inventory inventory, Component title) {
			super(menu, inventory, 176, 151, "openblocks.gui.vacuumhopper");
		}

		@Override
		protected void addComponents(BaseComposite panel) {
			panel.addComponent(fluidLevel(18, menu.getOwner()));
		}

		@Override
		protected BaseComposite createRoot() {
			final GuiComponentTabWrapper tabs = new GuiComponentTabWrapper(0, 0, super.createRoot());
			tabs.addComponent(tab(VacuumHopperBlockEntity.CHANNEL_ITEMS, ColorMeta.LIGHT_BLUE, Items.CHEST, "gui.item_outputs"));
			tabs.addComponent(tab(VacuumHopperBlockEntity.CHANNEL_XP, ColorMeta.BLUE, Items.EXPERIENCE_BOTTLE, "gui.xp_outputs"));
			return tabs;
		}

		private GuiComponentTab tab(int channel, ColorMeta color, ItemLike icon, String label) {
			final VacuumHopperBlockEntity owner = menu.getOwner();
			final GuiComponentTab tab = new GuiComponentTab(color.rgb, new ItemStack(icon), 100, 100);
			final GuiComponentSideSelector selector = new GuiComponentSideSelector(15, 15, 40, owner.getBlockState(), owner, false);
			selector.bind(() -> selector.setValue(owner.getSideConfig().sides(channel)));
			selector.setListener((side, on) -> menu.sendToggleSide(channel, side));
			tab.addComponent(new GuiComponentLabel(24, 10, tr(label)));
			tab.addComponent(selector);
			return tab;
		}
	}

	static class Sprinkler extends OBScreen<MachineMenus.Sprinkler> {
		Sprinkler(MachineMenus.Sprinkler menu, Inventory inventory, Component title) {
			super(menu, inventory, 176, 167, "openblocks.gui.sprinkler");
		}

		@Override
		protected void addComponents(BaseComposite panel) {}
	}

	static class BlockPlacer extends OBScreen<MachineMenus.BlockPlacer> {
		BlockPlacer(MachineMenus.BlockPlacer menu, Inventory inventory, Component title) {
			super(menu, inventory, 176, 167, "openblocks.gui.blockplacer");
		}

		@Override
		protected void addComponents(BaseComposite panel) {}
	}

	static class ItemDropper extends OBScreen<MachineMenus.ItemDropper> {
		ItemDropper(MachineMenus.ItemDropper menu, Inventory inventory, Component title) {
			super(menu, inventory, 300, 167, "openblocks.gui.itemdropper");
		}

		@Override
		protected void addComponents(BaseComposite panel) {
			final ItemDropperBlockEntity owner = menu.getOwner();
			panel.addComponent(new GuiComponentLabel(85, 50, tr("misc.dropper.use_redstone")));
			final double max = Config.maxItemDropSpeed;
			final GuiComponentSlider speed = new GuiComponentSlider(70, 20, 120, 0, max, owner.getItemSpeed(), Math.max(1, (int)max * 10), true, tr("misc.dropper.speed"));
			speed.setListener(menu::sendSpeed);
			panel.addComponent(speed);
			final GuiComponentCheckbox redstone = new GuiComponentCheckbox(70, 50, owner.getUseRedstoneStrength());
			redstone.bind(() -> redstone.setValue(owner.getUseRedstoneStrength()));
			redstone.setListener(menu::sendUseRedstone);
			panel.addComponent(redstone);
		}
	}
}
