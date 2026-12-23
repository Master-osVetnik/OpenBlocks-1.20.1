package openblocks.building;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import openblocks.core.OBMenu;

public class ProjectorMenu extends OBMenu<ProjectorBlockEntity> {
	public static final int ACTION_ROTATE = 0;

	public ProjectorMenu(int id, Inventory playerInventory, ProjectorBlockEntity owner) {
		super(BuildingContent.PROJECTOR_MENU.get(), id, playerInventory, owner, owner.inventory);
		addSlot(createSlot(0, 79, 130));
		addPlayerInventorySlots(8, 152);
	}

	public int getMapId() {
		return HeightMapItem.getMapId(getSlot(0).getItem());
	}

	public void sendRotate(int direction) {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("d", direction);
		sendAction(ACTION_ROTATE, tag);
	}

	@Override
	protected void handleAction(ServerPlayer player, int action, CompoundTag data) {
		if (action == ACTION_ROTATE) owner.rotate(Integer.signum(data.getInt("d")));
	}
}
