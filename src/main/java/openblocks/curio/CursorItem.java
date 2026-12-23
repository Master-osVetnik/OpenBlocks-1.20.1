package openblocks.curio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import openblocks.Config;
import openblocks.core.XpUtils;

/** Clica à distância no bloco gravado, cobrando experiência pela lonjura. */
public class CursorItem extends Item {
	public CursorItem() {
		super(new Properties().stacksTo(1));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		if (ctx.getPlayer() == null) return InteractionResult.PASS;
		final CompoundTag tag = ctx.getItemInHand().getOrCreateTag();
		tag.putString("dimension", ctx.getLevel().dimension().location().toString());
		tag.put("pos", NbtUtils.writeBlockPos(ctx.getClickedPos()));
		tag.putInt("side", ctx.getClickedFace().get3DDataValue());
		return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		final CompoundTag tag = stack.getTag();
		if (!level.isClientSide && tag != null && tag.contains("pos") && tag.getString("dimension").equals(level.dimension().location().toString())) {
			final BlockPos pos = NbtUtils.readBlockPos(tag.getCompound("pos"));
			if (level.isLoaded(pos)) click(level, player, hand, pos, Direction.from3DDataValue(tag.getInt("side")));
		}
		return InteractionResultHolder.success(stack);
	}

	private static void click(Level level, Player player, InteractionHand hand, BlockPos pos, Direction side) {
		final BlockState state = level.getBlockState(pos);
		if (state.isAir() || !level.mayInteract(player, pos)) return;
		final double distance = player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
		if (distance >= Config.cursorDistanceLimit) return;
		final int cost = player.isCreative()? 0 : (int)Math.max(0, distance - 10);
		if (cost > XpUtils.getPlayerXP(player)) return;
		state.use(level, player, hand, new BlockHitResult(Vec3.atLowerCornerOf(pos), side, pos, false));
		if (cost > 0) XpUtils.addPlayerXP(player, -cost);
	}
}
