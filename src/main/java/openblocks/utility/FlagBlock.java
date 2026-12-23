package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlock;

public class FlagBlock extends OBBlock.Six {
	private static final VoxelShape MIDDLE = Block.box(7, 0, 7, 9, 16, 9);
	private static final VoxelShape NORTH_SOUTH = Block.box(7, 0, 3, 9, 16, 13);
	private static final VoxelShape WEST_EAST = Block.box(3, 0, 7, 13, 16, 9);

	public final DyeColor color;

	public FlagBlock(DyeColor color) {
		super(soft(color.getMapColor()).strength(0).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY));
		this.color = color;
		placeOnSurface = true;
	}

	@Override
	public boolean canRotateWithTool() {
		return false;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return switch (state.getValue(FACING).getAxis()) {
			case X -> WEST_EAST;
			case Z -> NORTH_SOUTH;
			case Y -> MIDDLE;
		};
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		final Direction front = state.getValue(FACING);
		if (front == Direction.DOWN) return false;
		if (front == Direction.UP) {
			final BlockState below = level.getBlockState(pos.below());
			if (below.getBlock() instanceof FenceBlock) return true;
			if (below.getBlock() instanceof FlagBlock && below.getValue(FACING) == Direction.UP) return true;
		}
		return BlockUtils.isNeighborSolid(level, pos, front.getOpposite());
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer != null && state.getValue(FACING) == Direction.UP && level.getBlockEntity(pos) instanceof FlagBlockEntity flag)
			flag.setAngle(Mth.floor(placer.getYHeadRot() / 10) * 10);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || state.getValue(FACING) != Direction.UP || player.getMainHandItem().getItem() instanceof FlagItem) return InteractionResult.PASS;
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof FlagBlockEntity flag) flag.setAngle(flag.getAngle() + (player.isShiftKeyDown()? -10 : 10));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
