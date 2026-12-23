package openblocks.utility;

import net.minecraft.world.entity.player.Inventory;
import openblocks.core.OBMenu;

public class BigButtonMenu extends OBMenu<BigButtonBlockEntity> {
	public BigButtonMenu(int id, Inventory playerInventory, BigButtonBlockEntity owner) {
		super(UtilityContent.BIG_BUTTON_MENU.get(), id, playerInventory, owner, owner.inventory);
		addInventoryGrid(53, 30, 4);
		addPlayerInventorySlots(100);
	}
}
