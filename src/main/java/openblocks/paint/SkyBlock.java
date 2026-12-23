package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import openblocks.core.OBBlock;

/** Mostra o céu nas faces quando ligado por redstone; o invertido, quando desligado. */
public class SkyBlock extends OBBlock {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private final boolean inverted;

	public SkyBlock(boolean inverted) {
		super(iron());
		this.inverted = inverted;
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWERED);
	}

	public static boolean isActive(BlockState state) {
		return state.getBlock() instanceof SkyBlock sky && state.getValue(POWERED) != sky.inverted;
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return isActive(state)? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
	}

	private void updatePower(BlockState state, Level level, BlockPos pos) {
		if (!level.isClientSide && level.hasNeighborSignal(pos) != state.getValue(POWERED)) level.scheduleTick(pos, this, 1);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!old.is(this)) updatePower(state, level, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		updatePower(state, level, pos);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.setBlock(pos, state.setValue(POWERED, level.hasNeighborSignal(pos)), Block.UPDATE_ALL);
	}
}
