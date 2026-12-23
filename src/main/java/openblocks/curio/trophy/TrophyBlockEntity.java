package openblocks.curio.trophy;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import openblocks.core.OBBlockEntity;
import openblocks.curio.CurioContent;

public class TrophyBlockEntity extends OBBlockEntity {
	private static final String TAG_COOLDOWN = "cooldown";

	private Trophy trophy = Trophy.byType(EntityType.ZOMBIFIED_PIGLIN);
	private int cooldown;

	public TrophyBlockEntity(BlockPos pos, BlockState state) {
		super(CurioContent.TROPHY_BE.get(), pos, state);
	}

	public Trophy getTrophy() {
		return trophy;
	}

	public int getCooldown() {
		return cooldown;
	}

	@Override
	public void tick() {
		if (level.isClientSide || cooldown <= 0) return;
		cooldown--;
		setChanged();
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
			trophy.playSound(level, worldPosition);
			if (cooldown <= 0) {
				cooldown = trophy.activate(this, sp);
				setChanged();
			}
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		readItem(stack.getTag());
		sync();
	}

	private void readItem(CompoundTag tag) {
		if (tag == null) return;
		final Trophy type = Trophy.byId(tag.getString(Trophy.TAG_ENTITY));
		if (type != null) trophy = type;
		cooldown = tag.getInt(TAG_COOLDOWN);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putString(Trophy.TAG_ENTITY, trophy.id());
		tag.putInt(TAG_COOLDOWN, cooldown);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		readItem(tag);
	}

	@Override
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		final ItemStack stack = trophy.toStack();
		if (cooldown > 0) stack.getOrCreateTag().putInt(TAG_COOLDOWN, cooldown);
		return List.of(stack);
	}

	@Override
	public ItemStack getPickItem(Player player) {
		return trophy.toStack();
	}
}
