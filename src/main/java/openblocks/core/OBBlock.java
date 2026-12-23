package openblocks.core;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** Base dos blocos (OpenBlock do OpenModsLib): rotação, colocação e repasse de eventos ao {@link OBBlockEntity}. */
public class OBBlock extends Block implements EntityBlock {
	private Supplier<? extends BlockEntityType<?>> beType;
	private boolean ticks;
	/** SURFACE do original: a frente aponta para fora da face clicada; senão, segue o olhar de quem coloca. */
	protected boolean placeOnSurface;

	public OBBlock(Properties props) {
		super(props);
	}

	// ---- propriedades equivalentes aos Materials antigos (dureza padrão 1.0, som de pedra)

	public static Properties rock() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F).requiresCorrectToolForDrops();
	}

	public static Properties iron() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).requiresCorrectToolForDrops();
	}

	public static Properties wood() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).ignitedByLava();
	}

	/** Demais materiais, que não exigem ferramenta. */
	public static Properties soft(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(1.0F).sound(SoundType.STONE);
	}

	// ---- BlockEntity

	@SuppressWarnings("unchecked")
	public <B extends OBBlock> B blockEntity(Supplier<? extends BlockEntityType<?>> type, boolean ticks) {
		this.beType = type;
		this.ticks = ticks;
		return (B)this;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return beType == null? null : beType.get().create(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!ticks || beType == null || beType.get() != type) return null;
		return (l, p, s, be) -> ((OBBlockEntity)be).tick();
	}

	public static <T> T getBE(BlockGetter level, BlockPos pos, Class<T> cls) {
		final BlockEntity be = level.getBlockEntity(pos);
		return cls.isInstance(be)? cls.cast(be) : null;
	}

	// ---- rotação

	/** Frente do bloco: horizontal nos de quatro direções, "topo" do modelo nos de seis. */
	public Direction getFront(BlockState state) {
		return Direction.NORTH;
	}

	public final Direction getBack(BlockState state) {
		return getFront(state).getOpposite();
	}

	public boolean canRotateWithTool() {
		return false;
	}

	/** Novo estado ao usar a chave na face indicada, ou null se não girar. */
	public BlockState rotateWithTool(BlockState state, Direction axis) {
		return null;
	}

	// ---- eventos

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		final BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof OBBlockEntity ob) {
			if (be instanceof MenuProvider menu && ob.canOpenGui(player) && !player.isShiftKeyDown()) {
				if (player instanceof ServerPlayer sp) NetworkHooks.openScreen(sp, menu, pos);
				return InteractionResult.sidedSuccess(level.isClientSide);
			}
			return ob.onActivated(player, hand, hit);
		}
		return InteractionResult.PASS;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.getBlockEntity(pos) instanceof OBBlockEntity be) be.onPlacedBy(state, placer, stack);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (level.getBlockEntity(pos) instanceof OBBlockEntity be) be.onNeighbourChanged(from);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OBBlockEntity be) {
			be.onBroken();
			if (!level.isClientSide) be.dropContents();
		}
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		final List<ItemStack> drops = super.getDrops(state, builder);
		if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof OBBlockEntity be) return be.getHarvestDrops(state, drops);
		return drops;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
		if (level.getBlockEntity(pos) instanceof OBBlockEntity be) {
			final ItemStack custom = be.getPickItem(player);
			if (custom != null) return custom;
		}
		return super.getCloneItemStack(state, target, level, pos, player);
	}

	@Override
	public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
		final BlockEntity be = level.getBlockEntity(pos);
		return be != null && be.triggerEvent(id, param);
	}

	/** Bloco preso à face de trás: solta-se quando o apoio some. */
	protected static BlockState breakIfUnsupported(BlockState state, LevelAccessor level, BlockPos pos, Direction support) {
		return BlockUtils.isNeighborSolid(level, pos, support)? state : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
	}

	// ---- variantes de rotação

	/** Duas direções: AXIS=X quando a frente é norte/sul. */
	public static class Two extends OBBlock {
		public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

		public Two(Properties props) {
			super(props);
			registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(AXIS);
		}

		private static Direction.Axis axisFor(Direction dir) {
			return dir.getAxis() == Direction.Axis.X? Direction.Axis.Z : Direction.Axis.X;
		}

		@Override
		public Direction getFront(BlockState state) {
			return state.getValue(AXIS) == Direction.Axis.X? Direction.NORTH : Direction.WEST;
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext ctx) {
			return defaultBlockState().setValue(AXIS, axisFor(ctx.getHorizontalDirection()));
		}

		@Override
		public boolean canRotateWithTool() {
			return true;
		}

		@Override
		public BlockState rotateWithTool(BlockState state, Direction axis) {
			if (axis.getAxis() == Direction.Axis.Y) return state.cycle(AXIS);
			return state.setValue(AXIS, axisFor(axis));
		}

		@Override
		public BlockState rotate(BlockState state, Rotation rot) {
			return rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90? state.cycle(AXIS) : state;
		}
	}

	/** Quatro direções: FACING é a frente (norte do modelo). */
	public static class Four extends OBBlock {
		public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

		public Four(Properties props) {
			super(props);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}

		@Override
		public Direction getFront(BlockState state) {
			return state.getValue(FACING);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext ctx) {
			if (placeOnSurface) {
				final Direction side = ctx.getClickedFace();
				return side.getAxis() == Direction.Axis.Y? null : defaultBlockState().setValue(FACING, side);
			}
			return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
		}

		@Override
		public boolean canRotateWithTool() {
			return true;
		}

		@Override
		public BlockState rotateWithTool(BlockState state, Direction axis) {
			final Direction current = state.getValue(FACING);
			return state.setValue(FACING, switch (axis) {
				case UP -> current.getCounterClockWise();
				case DOWN -> current.getClockWise();
				default -> current == axis? axis.getOpposite() : axis;
			});
		}

		@Override
		public BlockState rotate(BlockState state, Rotation rot) {
			return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
		}

		@Override
		public BlockState mirror(BlockState state, Mirror mirror) {
			return rotate(state, mirror.getRotation(state.getValue(FACING)));
		}
	}

	/** Seis direções: FACING é para onde aponta o topo do modelo. */
	public static class Six extends OBBlock {
		public static final DirectionProperty FACING = BlockStateProperties.FACING;

		public Six(Properties props) {
			super(props);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}

		@Override
		public Direction getFront(BlockState state) {
			return state.getValue(FACING);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext ctx) {
			if (placeOnSurface) return defaultBlockState().setValue(FACING, ctx.getClickedFace());
			final Player player = ctx.getPlayer();
			final Direction look = player != null? BlockUtils.get3dOrientation(player, ctx.getClickedPos()) : ctx.getNearestLookingDirection();
			return defaultBlockState().setValue(FACING, look.getOpposite());
		}

		@Override
		public boolean canRotateWithTool() {
			return true;
		}

		@Override
		public BlockState rotateWithTool(BlockState state, Direction axis) {
			return state.setValue(FACING, state.getValue(FACING) == axis? axis.getOpposite() : axis);
		}

		@Override
		public BlockState rotate(BlockState state, Rotation rot) {
			return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
		}

		@Override
		public BlockState mirror(BlockState state, Mirror mirror) {
			return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
		}
	}
}
