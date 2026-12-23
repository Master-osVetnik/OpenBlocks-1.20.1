package openblocks.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

/** Projetor: mostra em 3D o mapa de relevo que está no único slot. */
public class ProjectorBlockEntity extends OBBlockEntity implements MenuProvider {
	/** Duração da volta do projetor, em segundos. */
	private static final float CYCLE = 4;

	public final OBInventory inventory = new OBInventory(this, 1) {
		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}
	}.valid((slot, stack) -> stack.getItem() instanceof HeightMapItem || stack.getItem() instanceof EmptyMapItem);
	private final LazyOptional<IItemHandler> capability = LazyOptional.of(() -> inventory);
	private int rotation;
	private boolean upgrading;

	/** Animação no cliente: o giro só começa ou para no fim de uma volta. */
	private boolean wasActive;
	private float transitionTime = Float.NEGATIVE_INFINITY;

	public ProjectorBlockEntity(BlockPos pos, BlockState state) {
		super(BuildingContent.PROJECTOR_BE.get(), pos, state);
	}

	public int getMapId() {
		return HeightMapItem.getMapId(inventory.getStackInSlot(0));
	}

	/** 0 a 3 quartos de volta. */
	public int getRotation() {
		return rotation;
	}

	public void rotate(int delta) {
		rotation = rotation + delta & 3;
		sync();
	}

	@Override
	protected void onInventoryChanged(int slot) {
		super.onInventoryChanged(slot);
		if (upgrading || !(level instanceof ServerLevel server) || isRemoved()) return;
		final ItemStack stack = inventory.getStackInSlot(0);
		if (stack.getItem() instanceof EmptyMapItem) {
			upgrading = true;
			try {
				inventory.setStackInSlot(0, MapDataBuilder.upgradeToMap(server, stack));
			} finally {
				upgrading = false;
			}
		}
		final BlockState state = level.getBlockState(worldPosition);
		// ao quebrar o bloco o conteúdo sai quando ele já não está mais aqui
		if (!state.is(BuildingContent.PROJECTOR.get())) return;
		final boolean active = getMapId() >= 0;
		if (state.getValue(ProjectorBlock.ACTIVE) != active) level.setBlockAndUpdate(worldPosition, state.setValue(ProjectorBlock.ACTIVE, active));
		sync();
	}

	@Override
	protected IItemHandler droppedInventory() {
		return inventory;
	}

	// ---- animação (asms/block/projector.json e armatures/block/projector_spinner.json)

	/** Fração da volta atual, de 0 a 1; parado devolve 0. */
	public float getSpin(float partial) {
		if (level == null) return 0;
		final float now = (level.getGameTime() % 1728000 + partial) / 20;
		final boolean active = getBlockState().getValue(ProjectorBlock.ACTIVE);
		if (active != wasActive || transitionTime > now + CYCLE) {
			wasActive = active;
			transitionTime = (float)Math.ceil(now / CYCLE) * CYCLE;
		}
		return active == now >= transitionTime? now / CYCLE % 1 : 0;
	}

	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(worldPosition).expandTowards(0, 7, 0);
	}

	// ---- dados e tela

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Items", inventory.serializeNBT());
		tag.putByte("Rotation", (byte)rotation);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("Items"));
		rotation = tag.getByte("Rotation") & 3;
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		return cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved()? capability.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		capability.invalidate();
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
		return new ProjectorMenu(id, playerInventory, this);
	}
}
