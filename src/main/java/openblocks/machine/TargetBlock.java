package openblocks.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import openblocks.OBSounds;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlock;
import openblocks.core.ShapeUtils;

/** Alvo que levanta com redstone e emite um sinal mais forte quanto mais perto do centro a flecha acertar. */
public class TargetBlock extends OBBlock.Four {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final VoxelShape FOLDED = Shapes.box(0, 0, 0, 1, 0.1, 1);
	private static final VoxelShape[] DEPLOYED = ShapeUtils.horizontal(Shapes.box(0, 0, 0.9, 1, 1, 1));

	public TargetBlock() {
		super(rock().noOcclusion().lightLevel(s -> 4));
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(POWERED)? DEPLOYED[state.getValue(FACING).ordinal()] : FOLDED;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return FloorBlock.canPlace(ctx)? super.getStateForPlacement(ctx) : null;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return FloorBlock.isSupported(level, pos);
	}

	@Override
	public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
		if (level.isClientSide || !(projectile instanceof AbstractArrow) || !state.getValue(POWERED)) return;
		// a flecha para um pouco antes do ponto de impacto, e era dessa posição que o original media
		final Vec3 motion = hit.getLocation().subtract(projectile.position()).normalize();
		final Vec3 position = hit.getLocation().subtract(motion.scale(0.05));
		final BlockPos pos = hit.getBlockPos();
		final Direction back = getBack(state);
		final Vec3 bullseye = new Vec3(pos.getX() + 0.5 + back.getStepX() * 0.5, pos.getY() + 0.55, pos.getZ() + 0.5 + back.getStepZ() * 0.5);
		final TargetBlockEntity be = getBE(level, pos, TargetBlockEntity.class);
		if (be != null) be.setRedstoneStrength(15 - Mth.clamp((int)(position.distanceTo(bullseye) * 32), 0, 15));
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		final TargetBlockEntity be = getBE(level, pos, TargetBlockEntity.class);
		return be != null? be.getRedstoneStrength() : 0;
	}

	@Override
	public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return getSignal(state, level, pos, side);
	}

	// ---- levantar e baixar

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		updateRedstone(level, pos);
		FloorBlock.check(level, pos);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!old.is(this)) level.scheduleTick(pos, this, 1);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		updateRedstone(level, pos);
	}

	private void updateRedstone(Level level, BlockPos pos) {
		if (!(level instanceof ServerLevel server)) return;
		final BlockState state = level.getBlockState(pos);
		if (!state.is(this)) return;
		final boolean powered = level.hasNeighborSignal(pos);
		if (powered == state.getValue(POWERED)) return;
		dropArrows(server, pos);
		level.playSound(null, pos, (powered? OBSounds.BLOCK_TARGET_OPEN : OBSounds.BLOCK_TARGET_CLOSE).get(), SoundSource.BLOCKS, 0.5f, 1);
		level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
	}

	/** Flechas presas no alvo caem como itens; as que ninguém poderia pegar ficam onde estão. */
	private static void dropArrows(ServerLevel level, BlockPos pos) {
		final List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, new AABB(pos).inflate(0.2));
		if (arrows.isEmpty()) return;
		final List<ItemStack> drops = new ArrayList<>();
		BlockUtils.withFakePlayer(level, player -> {
			player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			final Inventory inventory = player.getInventory();
			for (AbstractArrow arrow : arrows) {
				if (arrow.pickup == AbstractArrow.Pickup.CREATIVE_ONLY) arrow.discard();
				else arrow.playerTouch(player);
				for (int i = 0; i < inventory.getContainerSize(); i++) {
					final ItemStack stack = inventory.removeItemNoUpdate(i);
					if (!stack.isEmpty()) drops.add(stack);
				}
			}
			return null;
		});
		for (ItemStack drop : drops)
			BlockUtils.dropItem(level, pos, drop);
	}
}
