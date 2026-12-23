package openblocks.utility;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.Config;
import openblocks.core.OBBlock;
import openblocks.core.ShapeUtils;

/** Desenrola para baixo consumindo um item por bloco. */
public class RopeLadderBlock extends OBBlock.Four {
	private static final VoxelShape[] SHAPES = ShapeUtils.horizontal(Block.box(0, 0, 15, 16, 16, 16));

	public RopeLadderBlock() {
		super(soft(MapColor.NONE).strength(0.4F).sound(SoundType.LADDER).noOcclusion().pushReaction(PushReaction.DESTROY));
		placeOnSurface = true;
	}

	@Override
	public boolean canRotateWithTool() {
		return false;
	}

	@Override
	public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
		return true;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		return Config.infiniteLadder? List.of() : List.of(new ItemStack(this));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPES[state.getValue(FACING).ordinal()];
	}

	/** Só segura quem olha para a escada; quem vem por trás atravessa. */
	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (ctx instanceof EntityCollisionContext ec && ec.getEntity() instanceof LivingEntity living && state.getValue(FACING) != living.getDirection().getOpposite()) return Shapes.empty();
		return getShape(state, level, pos, ctx);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		final Level level = ctx.getLevel();
		final BlockPos pos = ctx.getClickedPos();
		final Direction side = ctx.getClickedFace();
		if (side == Direction.DOWN) {
			final BlockState above = level.getBlockState(pos.above());
			if (!above.is(this)) return null;
			final Direction support = findSupport(level, pos);
			return support != null? defaultBlockState().setValue(FACING, support) : above;
		}
		final Direction support = findSupport(level, pos);
		if (support == null) return null;
		return defaultBlockState().setValue(FACING, side.getAxis() == Direction.Axis.Y? support : side);
	}

	/** Primeira direção com algum bloco atrás. */
	private static Direction findSupport(Level level, BlockPos pos) {
		for (Direction front : Direction.Plane.HORIZONTAL)
			if (!level.isEmptyBlock(pos.relative(front.getOpposite()))) return front;
		return null;
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (level.isEmptyBlock(pos.relative(getBack(state))) && !level.getBlockState(pos.above()).is(this)) level.destroyBlock(pos, true);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		super.onRemove(state, level, pos, newState, moving);
		if (!newState.is(this) && level.getBlockState(pos.below()).is(this)) level.destroyBlock(pos.below(), true);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.isClientSide || !(placer instanceof Player)) return;
		// roda dentro da colocação do item, então proteções de terreno veem todos os blocos de uma vez
		for (BlockPos p = pos.below(); p.getY() >= level.getMinBuildHeight(); p = p.below()) {
			if (!Config.infiniteLadder && stack.getCount() <= 1) return;
			if (!level.isEmptyBlock(p) || !level.setBlockAndUpdate(p, state)) return;
			if (!Config.infiniteLadder) stack.shrink(1);
		}
	}
}
