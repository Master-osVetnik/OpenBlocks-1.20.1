package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Agachado: clica no canhão para escolhê-lo e depois no alvo. */
public class PointerItem extends Item {
	private static final String TAG_POINT = "lastPoint";
	private static final double RANGE = 10;

	public PointerItem() {
		super(new Properties().stacksTo(1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
		if (!level.isClientSide) {
			// altura fixa do original, sem descontar o agachamento
			final Vec3 from = player.position().add(0, 1.62, 0);
			final BlockHitResult hit = level.clip(new ClipContext(from, from.add(player.getViewVector(1).scale(RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
			if (hit.getType() == HitResult.Type.BLOCK) point(level, player, stack, hit.getBlockPos());
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private static void point(Level level, Player player, ItemStack stack, BlockPos target) {
		if (level.getBlockEntity(target) instanceof IPointable pointable) {
			final CompoundTag link = NbtUtils.writeBlockPos(target);
			link.putString("Dimension", level.dimension().location().toString());
			stack.addTagElement(TAG_POINT, link);
			pointable.onPointingStart(stack, player);
			return;
		}
		final CompoundTag link = stack.getTagElement(TAG_POINT);
		if (link == null || !link.getString("Dimension").equals(level.dimension().location().toString())) return;
		final BlockPos source = NbtUtils.readBlockPos(link);
		if (level.isLoaded(source) && level.getBlockEntity(source) instanceof IPointable pointable) pointable.onPointingEnd(stack, player, target);
	}
}
