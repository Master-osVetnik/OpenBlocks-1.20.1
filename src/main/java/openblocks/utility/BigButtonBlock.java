package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlock;
import openblocks.core.ShapeUtils;

/** Botão grande: a duração do pulso é a quantidade de itens guardados nele. */
public class BigButtonBlock extends OBBlock.Six {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final VoxelShape[] PRESSED = ShapeUtils.sixWay(Block.box(1, 0, 1, 15, 1, 15));
	private static final VoxelShape[] RELEASED = ShapeUtils.sixWay(Block.box(1, 0, 1, 15, 2, 15));
	private static final VoxelShape[] ARROW_AREA = ShapeUtils.sixWay(Block.box(0, 0, 0, 16, 2, 16));

	/** Versão de madeira: também reage a flechas e fica apertada enquanto houver flecha presa. */
	private final boolean wooden;

	public BigButtonBlock(boolean wooden) {
		super(soft(MapColor.NONE).noOcclusion().pushReaction(PushReaction.DESTROY));
		this.wooden = wooden;
		placeOnSurface = true;
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return BlockUtils.isNeighborSolid(level, pos, getBack(state));
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (!level.isClientSide && !state.canSurvive(level, pos)) level.destroyBlock(pos, true);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return (state.getValue(POWERED)? PRESSED : RELEASED)[state.getValue(FACING).ordinal()];
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return state.getValue(POWERED)? 15 : 0;
	}

	@Override
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return state.getValue(POWERED) && side == getFront(state)? 15 : 0;
	}

	private void setPowered(BlockState state, Level level, BlockPos pos, boolean powered) {
		level.setBlockAndUpdate(pos, state.setValue(POWERED, powered));
		notifyBase(state, level, pos);
	}

	private void notifyBase(BlockState state, Level level, BlockPos pos) {
		level.updateNeighborsAt(pos, this);
		level.updateNeighborsAt(pos.relative(getBack(state)), this);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		super.onRemove(state, level, pos, newState, moving);
		if (!newState.is(this) && state.getValue(POWERED)) notifyBase(state, level, pos);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level.isClientSide) {
			if (player.isShiftKeyDown()) {
				final BigButtonBlockEntity be = getBE(level, pos, BigButtonBlockEntity.class);
				if (be != null) NetworkHooks.openScreen((ServerPlayer)player, be, pos);
			} else if (!state.getValue(POWERED)) push(state, level, pos);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private void schedulePop(Level level, BlockPos pos) {
		final BigButtonBlockEntity be = getBE(level, pos, BigButtonBlockEntity.class);
		level.scheduleTick(pos, this, be == null? 1 : be.getTickTime());
	}

	private void push(BlockState state, Level level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3F, 0.6F);
		setPowered(state, level, pos, true);
		schedulePop(level, pos);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(POWERED)) return;
		if (wooden && hasStuckArrows(state, level, pos)) {
			schedulePop(level, pos);
			return;
		}
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.3F, 0.5F);
		setPowered(state, level, pos, false);
	}

	private static boolean hasStuckArrows(BlockState state, Level level, BlockPos pos) {
		return !level.getEntitiesOfClass(AbstractArrow.class, ARROW_AREA[state.getValue(FACING).ordinal()].bounds().move(pos)).isEmpty();
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (wooden && !level.isClientSide && !state.getValue(POWERED) && hasStuckArrows(state, level, pos)) push(state, level, pos);
	}
}
