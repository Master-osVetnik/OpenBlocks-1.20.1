package openblocks.paint;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlockEntity;

public class PaintCanBlockEntity extends OBBlockEntity {
	private int color = 0xFFFFFF;
	private int amount;

	public PaintCanBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.PAINT_CAN_BE.get(), pos, state);
	}

	public int getColor() {
		return color;
	}

	public int getAmount() {
		return amount;
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || amount <= 0) return InteractionResult.PASS;
		final ItemStack held = player.getMainHandItem();
		if (!(held.getItem() instanceof PaintBrushItem)) return InteractionResult.PASS;
		if (!level.isClientSide) {
			PaintBrushItem.dip(held, color);
			level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.1F, 1.2F);
			if (--amount <= 0) {
				BlockUtils.dropItem(level, worldPosition, new ItemStack(Items.BUCKET));
				level.removeBlock(worldPosition, false);
			} else sync();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		color = PaintCanItem.getColor(stack);
		amount = PaintCanItem.getAmount(stack);
		sync();
	}

	@Override
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		return List.of(PaintCanItem.create(color, amount));
	}

	@Override
	public ItemStack getPickItem(Player player) {
		return PaintCanItem.create(color, amount);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putInt("color", color);
		tag.putInt("amount", amount);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		color = tag.getInt("color");
		amount = tag.getInt("amount");
	}

	@Override
	protected void readSync(CompoundTag tag) {
		super.readSync(tag);
		refreshModel();
	}
}
