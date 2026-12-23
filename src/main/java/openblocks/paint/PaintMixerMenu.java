package openblocks.paint;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import openblocks.core.OBMenu;

public class PaintMixerMenu extends OBMenu<PaintMixerBlockEntity> {
	private static final int ACTION_MIX = 0;

	public PaintMixerMenu(int id, Inventory playerInventory, PaintMixerBlockEntity owner) {
		super(PaintContent.PAINT_MIXER_MENU.get(), id, playerInventory, owner, owner.inventory);
		addSlot(createSlot(PaintMixerBlockEntity.SLOT_PAINT, 133, 22));
		addSlot(createSlot(PaintMixerBlockEntity.Ink.CYAN.slot, 123, 76));
		addSlot(createSlot(PaintMixerBlockEntity.Ink.MAGENTA.slot, 143, 76));
		addSlot(createSlot(PaintMixerBlockEntity.Ink.YELLOW.slot, 123, 96));
		addSlot(createSlot(PaintMixerBlockEntity.Ink.BLACK.slot, 143, 96));
		inventorySize = 5;
		addPlayerInventorySlots(120);
	}

	public void mix(int rgb) {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("color", rgb);
		sendAction(ACTION_MIX, tag);
	}

	@Override
	protected void handleAction(ServerPlayer player, int action, CompoundTag data) {
		if (action == ACTION_MIX) owner.changeColor(data.getInt("color") & 0xFFFFFF);
	}
}
