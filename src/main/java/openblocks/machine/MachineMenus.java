package openblocks.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import openblocks.Config;
import openblocks.core.OBMenu;

/** Menus das máquinas; as posições dos slots são as dos Containers originais. */
public final class MachineMenus {
	private MachineMenus() {}

	public static class XpBottler extends OBMenu<XpBottlerBlockEntity> {
		public XpBottler(int id, Inventory inv, XpBottlerBlockEntity owner) {
			super(MachineContent.XP_BOTTLER_MENU.get(), id, inv, owner, owner.inventory);
			addSlot(createSlot(XpBottlerBlockEntity.SLOT_INPUT, 48, 30));
			addSlot(createSlot(XpBottlerBlockEntity.SLOT_OUTPUT, 110, 30));
			addPlayerInventorySlots(69);
		}
	}

	public static class VacuumHopper extends OBMenu<VacuumHopperBlockEntity> {
		public VacuumHopper(int id, Inventory inv, VacuumHopperBlockEntity owner) {
			super(MachineContent.VACUUM_HOPPER_MENU.get(), id, inv, owner, owner.inventory);
			addInventoryGrid(44, 20, 5);
			addPlayerInventorySlots(69);
		}
	}

	public static class Sprinkler extends OBMenu<SprinklerBlockEntity> {
		public Sprinkler(int id, Inventory inv, SprinklerBlockEntity owner) {
			super(MachineContent.SPRINKLER_MENU.get(), id, inv, owner, owner.inventory);
			addInventoryGrid(62, 18, 3);
			addPlayerInventorySlots(85);
		}
	}

	public static class AutoAnvil extends OBMenu<AutoAnvilBlockEntity> {
		public AutoAnvil(int id, Inventory inv, AutoAnvilBlockEntity owner) {
			super(MachineContent.AUTO_ANVIL_MENU.get(), id, inv, owner, owner.inventory);
			addSlot(createSlot(AutoAnvilBlockEntity.SLOT_TOOL, 14, 40));
			addSlot(createSlot(AutoAnvilBlockEntity.SLOT_MODIFIER, 56, 40));
			addSlot(createSlot(AutoAnvilBlockEntity.SLOT_OUTPUT, 110, 40));
			addPlayerInventorySlots(93);
		}
	}

	public static class AutoEnchantmentTable extends OBMenu<AutoEnchantmentTableBlockEntity> {
		public static final int ACTION_POWER = 0;
		public static final int ACTION_LEVEL = 1;
		/** Posição do slot de lápis no menu (tem fundo próprio na tela). */
		public static final int LAPIS_MENU_SLOT = 1;

		public AutoEnchantmentTable(int id, Inventory inv, AutoEnchantmentTableBlockEntity owner) {
			super(MachineContent.AUTO_ENCHANTMENT_TABLE_MENU.get(), id, inv, owner, owner.inventory);
			addSlot(createSlot(AutoEnchantmentTableBlockEntity.SLOT_TOOL, 18, 20));
			addSlot(createSlot(AutoEnchantmentTableBlockEntity.SLOT_LAPIS, 18, 40));
			addSlot(createSlot(AutoEnchantmentTableBlockEntity.SLOT_OUTPUT, 100, 40));
			addPlayerInventorySlots(93);
		}

		public void sendValue(int action, int value) {
			final CompoundTag tag = new CompoundTag();
			tag.putInt("v", value);
			sendAction(action, tag);
		}

		@Override
		protected void handleAction(ServerPlayer player, int action, CompoundTag data) {
			final int value = data.getInt("v");
			if (action == ACTION_POWER) owner.setPowerLimit(value);
			else if (action == ACTION_LEVEL) owner.setSelectedLevel(value);
		}
	}

	public static class BlockPlacer extends OBMenu<BlockPlacerBlockEntity> {
		public BlockPlacer(int id, Inventory inv, BlockPlacerBlockEntity owner) {
			super(MachineContent.BLOCK_PLACER_MENU.get(), id, inv, owner, owner.inventory);
			addInventoryGrid(62, 18, 3);
			addPlayerInventorySlots(85);
		}
	}

	public static class ItemDropper extends OBMenu<ItemDropperBlockEntity> {
		public static final int ACTION_SPEED = 0;
		public static final int ACTION_REDSTONE = 1;

		public ItemDropper(int id, Inventory inv, ItemDropperBlockEntity owner) {
			super(MachineContent.ITEM_DROPPER_MENU.get(), id, inv, owner, owner.inventory);
			addInventoryGrid(8, 18, 3);
			addPlayerInventorySlots(300 / 2 - (9 * 18 + 9) / 2, 85);
		}

		public void sendSpeed(double speed) {
			final CompoundTag tag = new CompoundTag();
			tag.putDouble("v", speed);
			sendAction(ACTION_SPEED, tag);
		}

		public void sendUseRedstone(boolean value) {
			final CompoundTag tag = new CompoundTag();
			tag.putBoolean("v", value);
			sendAction(ACTION_REDSTONE, tag);
		}

		@Override
		protected void handleAction(ServerPlayer player, int action, CompoundTag data) {
			if (action == ACTION_SPEED) {
				final double speed = data.getDouble("v");
				if (Double.isFinite(speed)) owner.setItemSpeed(Mth.clamp(speed, 0, Math.max(0, Config.maxItemDropSpeed)));
			} else if (action == ACTION_REDSTONE) owner.setUseRedstoneStrength(data.getBoolean("v"));
		}
	}
}
