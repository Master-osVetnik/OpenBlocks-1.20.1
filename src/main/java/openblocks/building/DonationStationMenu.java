package openblocks.building;

import net.minecraft.world.entity.player.Inventory;
import openblocks.core.OBMenu;

public class DonationStationMenu extends OBMenu<DonationStationBlockEntity> {
	public DonationStationMenu(int id, Inventory playerInventory, DonationStationBlockEntity owner) {
		super(BuildingContent.DONATION_STATION_MENU.get(), id, playerInventory, owner, owner.inventory);
		addInventoryGrid(30, 30, 1);
		addPlayerInventorySlots(90);
	}
}
