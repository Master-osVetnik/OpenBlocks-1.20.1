package openblocks.core;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import openblocks.network.MenuActionPacket;
import openblocks.network.OBNetwork;

/**
 * Base dos menus (ContainerBase do OpenModsLib). Os slots da máquina vêm primeiro, depois os do jogador.
 * O estado da máquina chega à tela pelo próprio BlockEntity sincronizado; ações da tela usam {@link #sendAction}.
 */
public abstract class OBMenu<T extends OBBlockEntity> extends AbstractContainerMenu {
	public static final int ACTION_TOGGLE_SIDE = -1;
	public static final int ACTION_SET_AUTO = -2;

	protected final T owner;
	protected final IItemHandler inventory;
	protected final Inventory playerInventory;
	protected int inventorySize;

	protected OBMenu(MenuType<?> type, int id, Inventory playerInventory, T owner, IItemHandler inventory) {
		super(type, id);
		this.owner = owner;
		this.inventory = inventory;
		this.playerInventory = playerInventory;
		this.inventorySize = inventory == null? 0 : inventory.getSlots();
	}

	public T getOwner() {
		return owner;
	}

	protected Slot createSlot(int index, int x, int y) {
		return new SlotItemHandler(inventory, index, x, y);
	}

	protected void addInventoryGrid(int xOffset, int yOffset, int width) {
		for (int i = 0; i < inventorySize; i++)
			addSlot(createSlot(i, xOffset + i % width * 18, yOffset + i / width * 18));
	}

	protected void addInventoryLine(int xOffset, int yOffset, int start, int count) {
		addInventoryLine(xOffset, yOffset, start, count, 0);
	}

	protected void addInventoryLine(int xOffset, int yOffset, int start, int count, int margin) {
		for (int x = 0; x < count; x++)
			addSlot(createSlot(start + x, xOffset + x * (18 + margin), yOffset));
	}

	protected void addPlayerInventorySlots(int offsetY) {
		addPlayerInventorySlots(8, offsetY);
	}

	protected void addPlayerInventorySlots(int offsetX, int offsetY) {
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(new Slot(playerInventory, column + row * 9 + 9, offsetX + column * 18, offsetY + row * 18));
		for (int slot = 0; slot < 9; slot++)
			addSlot(new Slot(playerInventory, slot, offsetX + slot * 18, offsetY + 58));
	}

	@Override
	public boolean stillValid(Player player) {
		return owner.isUsableBy(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotId) {
		final Slot slot = slots.get(slotId);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		final ItemStack stack = slot.getItem();
		final ItemStack before = stack.copy();
		if (slotId < inventorySize) {
			if (!moveItemStackTo(stack, inventorySize, slots.size(), true)) return ItemStack.EMPTY;
		} else if (inventorySize == 0 || !moveItemStackTo(stack, 0, inventorySize, false)) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return before;
	}

	// ---- ações enviadas pela tela

	/** Cliente: envia uma ação ao servidor. */
	public void sendAction(int action, CompoundTag data) {
		OBNetwork.sendToServer(new MenuActionPacket(containerId, action, data));
	}

	public void sendToggleSide(int channel, Direction side) {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("c", channel);
		tag.putInt("s", side.ordinal());
		sendAction(ACTION_TOGGLE_SIDE, tag);
	}

	public void sendAuto(int channel, boolean value) {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("c", channel);
		tag.putBoolean("v", value);
		sendAction(ACTION_SET_AUTO, tag);
	}

	/** Servidor: ponto de entrada do pacote; o menu já foi validado como o menu aberto do jogador. */
	public final void receiveAction(ServerPlayer player, int action, CompoundTag data) {
		if (action < 0) {
			if (!(owner instanceof SideConfig.Holder holder)) return;
			final SideConfig config = holder.getSideConfig();
			final int channel = data.getInt("c");
			if (channel < 0 || channel >= config.channels()) return;
			if (action == ACTION_TOGGLE_SIDE) config.toggle(channel, Direction.from3DDataValue(data.getInt("s")));
			else if (action == ACTION_SET_AUTO) config.setAuto(channel, data.getBoolean("v"));
			else return;
			holder.onSideConfigChanged();
		} else handleAction(player, action, data);
	}

	/** Servidor: ações próprias da máquina (ids >= 0). Valide todos os valores recebidos. */
	protected void handleAction(ServerPlayer player, int action, CompoundTag data) {}
}
