package openblocks.curio;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.network.NetworkHooks;
import openblocks.core.BlockUtils;

/** Bloco (com BlockEntity e tudo) arrancado do mundo, que volta a ser bloco ao pousar (EntityBlock do OpenModsLib). */
public class FlyingBlockEntity extends Entity implements IEntityAdditionalSpawnData {
	private static final Direction[] PLACE_DIRECTIONS = { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP };

	private BlockState state = Blocks.STONE.defaultBlockState();
	private CompoundTag blockEntity;
	private boolean falls;
	private boolean airResistance = true;

	public FlyingBlockEntity(EntityType<? extends FlyingBlockEntity> type, Level level) {
		super(type, level);
		blocksBuilding = true;
	}

	/** Tira o bloco do mundo. Devolve null se alguém impedir; a entidade ainda precisa ser adicionada. */
	public static FlyingBlockEntity pickUp(ServerLevel level, BlockPos pos) {
		final BlockState state = level.getBlockState(pos);
		if (state.isAir()) return null;
		return BlockUtils.withFakePlayer(level, player -> {
			if (!level.mayInteract(player, pos) || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) return null;
			final FlyingBlockEntity entity = new FlyingBlockEntity(CurioContent.FLYING_BLOCK.get(), level);
			entity.state = state;
			final BlockEntity be = level.getBlockEntity(pos);
			if (be != null) {
				entity.blockEntity = be.saveWithId();
				// sem o BlockEntity, o bloco não derruba o conteúdo ao ser removido
				level.removeBlockEntity(pos);
			}
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
			return entity;
		});
	}

	public BlockState getBlockState() {
		return state;
	}

	public void setFalls(boolean falls) {
		this.falls = falls;
	}

	public void setAirResistance(boolean airResistance) {
		this.airResistance = airResistance;
	}

	@Override
	protected void defineSynchedData() {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put("BlockState", NbtUtils.writeBlockState(state));
		if (blockEntity != null) tag.put("TileEntity", blockEntity.copy());
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		state = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("BlockState"));
		blockEntity = tag.contains("TileEntity", Tag.TAG_COMPOUND)? tag.getCompound("TileEntity") : null;
		// quem o segurava no ar não sabe mais dele depois de recarregar
		falls = true;
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buf) {
		buf.writeVarInt(Block.getId(state));
		buf.writeBoolean(falls);
	}

	@Override
	public void readSpawnData(FriendlyByteBuf buf) {
		state = Block.stateById(buf.readVarInt());
		falls = buf.readBoolean();
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	public void tick() {
		if (getY() < level().getMinBuildHeight() - 500) {
			discard();
			return;
		}
		if (falls) setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
		if (airResistance) setDeltaMovement(getDeltaMovement().scale(0.98));
		setOldPosAndRot();
		clearFire();
		move(MoverType.SELF, getDeltaMovement());
		if (level() instanceof ServerLevel server && onGround()) settle(server);
	}

	/** Vira bloco de novo, ou itens se não houver lugar. */
	void settle(ServerLevel server) {
		if (isRemoved()) return;
		discard();
		if (!placeNear(server, BlockPos.containing(getBoundingBox().getCenter()))) dropBlock(server);
	}

	private boolean placeNear(ServerLevel level, BlockPos pos) {
		return BlockUtils.withFakePlayer(level, player -> {
			if (place(level, player, pos, Direction.UP)) return true;
			for (Direction dir : PLACE_DIRECTIONS)
				if (place(level, player, pos.relative(dir), dir)) return true;
			return false;
		});
	}

	private boolean place(ServerLevel level, FakePlayer player, BlockPos pos, Direction side) {
		if (!level.isEmptyBlock(pos) || level.isOutsideBuildHeight(pos) || !state.canSurvive(level, pos) || !level.mayInteract(player, pos)) return false;
		final BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
		if (!level.setBlock(pos, state, Block.UPDATE_ALL)) return false;
		if (ForgeEventFactory.onBlockPlace(player, before, side)) {
			level.removeBlockEntity(pos);
			before.restore(true, false);
			return false;
		}
		final BlockEntity be = level.getBlockEntity(pos);
		if (be != null && blockEntity != null) {
			be.load(blockEntity);
			be.setChanged();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
		final BlockState updated = Block.updateFromNeighbourShapes(state, level, pos);
		if (updated != state) level.setBlock(pos, updated, Block.UPDATE_ALL);
		return true;
	}

	/** Sem lugar para o bloco: derruba o item dele e o que houver dentro. */
	private void dropBlock(ServerLevel level) {
		final BlockPos pos = blockPosition();
		final BlockEntity be = blockEntity == null? null : BlockEntity.loadStatic(pos, state, blockEntity);
		if (be != null) be.setLevel(level);
		final List<ItemStack> drops = new java.util.ArrayList<>(Block.getDrops(state, level, pos, be));
		// a caixa de shulker já leva o conteúdo dentro do próprio item
		if (be instanceof Container inv && !(be instanceof ShulkerBoxBlockEntity)) for (int i = 0; i < inv.getContainerSize(); i++)
			drops.add(inv.getItem(i));
		for (ItemStack stack : drops)
			if (!stack.isEmpty()) spawnAtLocation(stack, 0.1F);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level() instanceof ServerLevel server && !isRemoved()) {
			discard();
			dropBlock(server);
		}
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public void lavaHurt() {}

	@Override
	public boolean displayFireAnimation() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return !isRemoved();
	}
}
