package openblocks.paint;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.IPlantable;
import openblocks.api.IPaintableBlock;
import openblocks.core.OBBlock;

/**
 * Lona. Depois de substituir outro bloco, imita as propriedades dele; "canvas" fica no lugar de cubos opacos e
 * "canvas_glass" no dos demais.
 *
 * Luz, água e distância de folhas ficam no estado porque o motor de luz e as folhas não têm acesso ao BlockEntity.
 */
public class CanvasBlock extends OBBlock implements IPaintableBlock {
	public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
	/** 0 = deixa a luz passar, 1 = atenua, 2 = bloqueia. */
	public static final IntegerProperty OPACITY = IntegerProperty.create("opacity", 0, 2);
	public static final IntegerProperty DISTANCE = BlockStateProperties.DISTANCE;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private final boolean solid;

	public CanvasBlock(boolean solid) {
		super(props(solid));
		this.solid = solid;
		registerDefaultState(defaultBlockState().setValue(LIGHT, 0).setValue(OPACITY, 0).setValue(DISTANCE, LeavesBlock.DECAY_DISTANCE).setValue(WATERLOGGED, false));
	}

	private static Properties props(boolean solid) {
		final Properties p = soft(MapColor.COLOR_YELLOW).dynamicShape().lightLevel(s -> s.getValue(LIGHT))
				.isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false)
				.emissiveRendering((s, l, pos) -> {
					final BlockState painted = painted(l, pos);
					return painted != null && painted.emissiveRendering(l, pos);
				});
		return solid? p : p.noOcclusion();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIGHT, OPACITY, DISTANCE, WATERLOGGED);
	}

	// ---- troca de blocos

	/** Põe uma lona no lugar do bloco, guardando o original. O chamador já conferiu {@link CanvasRules#canReplace}. */
	public static void replace(Level level, BlockPos pos) {
		final BlockState old = level.getBlockState(pos);
		if (old.getBlock() instanceof CanvasBlock) return;
		final int opacity = old.getLightBlock(level, pos);
		final CanvasBlock block = (old.isSolidRender(level, pos)? PaintContent.CANVAS : PaintContent.CANVAS_GLASS).get();
		final BlockState state = block.defaultBlockState()
				.setValue(LIGHT, Math.min(15, old.getLightEmission(level, pos)))
				.setValue(OPACITY, opacity == 0? 0 : opacity == 1? 1 : 2)
				.setValue(DISTANCE, Math.max(1, LeavesBlock.getOptionalDistanceAt(old).orElse(LeavesBlock.DECAY_DISTANCE)))
				.setValue(WATERLOGGED, old.getFluidState().getType() == Fluids.WATER);
		// os vizinhos só são avisados quando a lona já sabe quem imitar; senão, uma tocha apoiada cairia
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		final CanvasBlockEntity be = getBE(level, pos, CanvasBlockEntity.class);
		if (be == null) return;
		be.setPainted(old);
		level.blockUpdated(pos, block);
		level.updateNeighbourForOutputSignal(pos, block);
		state.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
	}

	@Override
	public boolean recolorBlock(Level level, BlockPos pos, Direction side, int rgb) {
		final CanvasBlockEntity be = getBE(level, pos, CanvasBlockEntity.class);
		if (be == null) return false;
		be.applyPaint(rgb, side);
		return true;
	}

	// ---- imitação

	/** Bloco imitado, ou null se for uma lona comum. */
	public static BlockState painted(BlockGetter level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity be)) return null;
		final BlockState painted = be.getPainted();
		return painted.isAir()? null : painted;
	}

	private static <T> T imitate(BlockGetter level, BlockPos pos, Function<BlockState, T> getter, Supplier<T> fallback) {
		final BlockState painted = painted(level, pos);
		if (painted != null) try {
			return getter.apply(painted);
		} catch (RuntimeException e) {
			// o bloco imitado pode esperar encontrar a si mesmo no mundo
		}
		return fallback.get();
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return imitate(level, pos, s -> s.getShape(level, pos, ctx), Shapes::block);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return imitate(level, pos, s -> s.getCollisionShape(level, pos, ctx), Shapes::block);
	}

	@Override
	public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return imitate(level, pos, s -> s.getInteractionShape(level, pos), Shapes::empty);
	}

	@Override
	public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return imitate(level, pos, s -> s.getBlockSupportShape(level, pos), Shapes::block);
	}

	/** O jogo guarda o resultado por estado, então não pode depender da posição. */
	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return solid? Shapes.block() : Shapes.empty();
	}

	@Override
	public boolean supportsExternalFaceHiding(BlockState state) {
		return !solid;
	}

	@Override
	public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir) {
		if (solid) return false;
		// dois vidros pintados lado a lado escondem a face comum, como fariam sem tinta
		final BlockState self = painted(level, pos);
		final BlockState other = neighborState.getBlock() instanceof CanvasBlock? painted(level, pos.relative(dir)) : neighborState;
		return self != null && other != null && other.skipRendering(self, dir.getOpposite());
	}

	@Override
	public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
		return switch (state.getValue(OPACITY)) {
			case 0 -> 0;
			case 1 -> 1;
			default -> level.getMaxLightLevel();
		};
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return state.getValue(OPACITY) == 0 && state.getFluidState().isEmpty();
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED)? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.getSignal(level, pos, side), () -> 0);
	}

	@Override
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.getDirectSignal(level, pos, side), () -> 0);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return imitate(level, pos, s -> s.hasAnalogOutputSignal()? s.getAnalogOutputSignal(level, pos) : 0, () -> 0);
	}

	@Override
	public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		return imitate(level, pos, s -> s.getDestroyProgress(player, level, pos), () -> super.getDestroyProgress(state, player, level, pos));
	}

	@Override
	public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
		return imitate(level, pos, s -> s.canHarvestBlock(level, pos, player), () -> super.canHarvestBlock(state, level, pos, player));
	}

	@Override
	public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
		return imitate(level, pos, s -> s.getExplosionResistance(level, pos, explosion), () -> super.getExplosionResistance(state, level, pos, explosion));
	}

	@Override
	public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
		return imitate(level, pos, s -> s.canEntityDestroy(level, pos, entity), () -> super.canEntityDestroy(state, level, pos, entity));
	}

	@Override
	public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
		return imitate(level, pos, s -> s.canSustainPlant(level, pos, facing, plantable), () -> false);
	}

	@Override
	public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
		return imitate(level, pos, s -> s.isFertile(level, pos), () -> false);
	}

	@Override
	public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
		return imitate(level, pos, s -> s.getEnchantPowerBonus(level, pos), () -> 0.0F);
	}

	@Override
	public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.getFlammability(level, pos, side), () -> 0);
	}

	@Override
	public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.getFireSpreadSpeed(level, pos, side), () -> 200);
	}

	@Override
	public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.isFlammable(level, pos, side), () -> true);
	}

	@Override
	public boolean isBurning(BlockState state, BlockGetter level, BlockPos pos) {
		return imitate(level, pos, s -> s.isBurning(level, pos), () -> false);
	}

	@Override
	public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
		return imitate(level, pos, s -> s.isFireSource(level, pos, side), () -> false);
	}

	@Override
	public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
		return imitate(level, pos, s -> s.getSoundType(level, pos, entity), () -> super.getSoundType(state, level, pos, entity));
	}

	@Override
	public MapColor getMapColor(BlockState state, BlockGetter level, BlockPos pos, MapColor defaultColor) {
		return imitate(level, pos, s -> s.getMapColor(level, pos), () -> defaultColor);
	}

	@Override
	public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
		final BlockState painted = painted(level, pos);
		if (painted != null) painted.getBlock().fallOn(level, painted, pos, entity, distance);
		else super.fallOn(level, state, pos, entity, distance);
	}

	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		final BlockState painted = painted(level, entity.getOnPosLegacy());
		if (painted != null) painted.getBlock().updateEntityAfterFallOn(level, entity);
		else super.updateEntityAfterFallOn(level, entity);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		final BlockState painted = painted(level, pos);
		if (painted != null) painted.getBlock().stepOn(level, pos, painted, entity);
		else super.stepOn(level, pos, state, entity);
	}

	// ---- itens

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CanvasBlockEntity be && !be.getPainted().isAir())
			return be.getPainted().getDrops(builder);
		return super.getDrops(state, builder);
	}

	@Override
	public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {}
}
