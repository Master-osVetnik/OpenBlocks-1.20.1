package openblocks.curio.grave;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.core.OBBlock;

public class GraveBlock extends OBBlock.Four {
	/** O bloco de baixo é terra ou grama: usa o modelo com o monte de terra. */
	public static final BooleanProperty BASE = BooleanProperty.create("base");
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3.2, 16);

	public GraveBlock() {
		super(soft(MapColor.DIRT).strength(1.0F, 2000.0F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
		registerDefaultState(defaultBlockState().setValue(BASE, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(BASE);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public boolean canRotateWithTool() {
		return false;
	}

	@Override
	public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
		return false;
	}

	public static boolean hasBase(BlockGetter level, BlockPos pos) {
		final BlockState under = level.getBlockState(pos.below());
		return under.is(BlockTags.DIRT) || under.is(Blocks.FARMLAND) || under.is(Blocks.DIRT_PATH);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return super.getStateForPlacement(ctx).setValue(BASE, hasBase(ctx.getLevel(), ctx.getClickedPos()));
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (!from.equals(pos.below())) return;
		final BlockState updated = state.setValue(BASE, hasBase(level, pos));
		if (updated != state) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!level.isClientSide && !state.is(newState.getBlock())) GraveHandler.debug("Grave @ ({}) dimension = {} destroyed", pos, level.dimension().location());
		super.onRemove(state, level, pos, newState, moving);
	}
}
