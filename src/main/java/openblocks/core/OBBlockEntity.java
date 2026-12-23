package openblocks.core;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.IItemHandler;

/**
 * Base dos BlockEntities. Subclasses gravam tudo em saveAdditional/load; por padrão os mesmos dados vão ao cliente
 * quando {@link #sync()} é chamado (sobrescreva writeSync/readSync para mandar menos).
 */
public abstract class OBBlockEntity extends BlockEntity {
	public OBBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Chamado nos dois lados, só em blocos registrados com tick. */
	public void tick() {}

	// ---- sincronização

	protected void writeSync(CompoundTag tag) {
		saveAdditional(tag);
	}

	protected void readSync(CompoundTag tag) {
		load(tag);
	}

	/** Marca para salvar e envia o estado aos clientes próximos. */
	public void sync() {
		setChanged();
		if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** No cliente: refaz os dados de modelo e redesenha o bloco. */
	protected void refreshModel() {
		if (level != null && level.isClientSide) {
			requestModelDataUpdate();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
		}
	}

	@Override
	public CompoundTag getUpdateTag() {
		final CompoundTag tag = new CompoundTag();
		writeSync(tag);
		return tag;
	}

	@Override
	public void handleUpdateTag(CompoundTag tag) {
		readSync(tag);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
		final CompoundTag tag = pkt.getTag();
		readSync(tag == null? new CompoundTag() : tag);
	}

	// ---- ganchos usados por OBBlock

	/** Só consultado se a classe implementa MenuProvider. */
	public boolean canOpenGui(Player player) {
		return true;
	}

	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		return InteractionResult.PASS;
	}

	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {}

	public void onNeighbourChanged(BlockPos from) {}

	public void onBroken() {}

	/** Inventário que cai no chão quando o bloco é removido. */
	protected IItemHandler droppedInventory() {
		return null;
	}

	public void dropContents() {
		final IItemHandler inv = droppedInventory();
		if (inv == null) return;
		for (int i = 0; i < inv.getSlots(); i++) {
			final ItemStack stack = inv.getStackInSlot(i);
			if (stack.isEmpty()) continue;
			BlockUtils.dropItem(level, worldPosition, stack);
			if (inv instanceof OBInventory ob) ob.setStackInSlot(i, ItemStack.EMPTY);
		}
	}

	/** Itens obtidos ao quebrar o bloco; recebe os da loot table. */
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		return drops;
	}

	/** Item do botão do meio, ou null para o padrão. */
	public ItemStack getPickItem(Player player) {
		return null;
	}

	/** Um slot do {@link OBInventory} mudou. */
	protected void onInventoryChanged(int slot) {
		setChanged();
	}

	public Direction getFront() {
		return getBlockState().getBlock() instanceof OBBlock b? b.getFront(getBlockState()) : Direction.NORTH;
	}

	public boolean isUsableBy(Player player) {
		return !isRemoved() && level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
	}
}
