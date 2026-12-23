package openblocks.building;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import openblocks.core.OBBlock;
import openblocks.network.OBNetwork;

public class GuideBlock extends OBBlock {
	public static final EnumProperty<GuideOrientation> ORIENTATION = EnumProperty.create("orientation", GuideOrientation.class);

	/** Versão com pérolas: também coloca blocos. */
	public final boolean builder;
	/** Preenchido pelo cliente: solta a chama verde do guia aprimorado. */
	public static Consumer<Vec3> greenFlame = pos -> {};

	public GuideBlock(boolean builder) {
		super(rock().lightLevel(s -> 9).noOcclusion().isRedstoneConductor((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
		this.builder = builder;
		registerDefaultState(defaultBlockState().setValue(ORIENTATION, GuideOrientation.XP_YP));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> def) {
		def.add(ORIENTATION);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(ORIENTATION, GuideOrientation.facing(ctx.getClickedFace()));
	}

	@Override
	public Direction getFront(BlockState state) {
		return state.getValue(ORIENTATION).y;
	}

	@Override
	public boolean canRotateWithTool() {
		return true;
	}

	@Override
	public BlockState rotateWithTool(BlockState state, Direction axis) {
		return state.setValue(ORIENTATION, state.getValue(ORIENTATION).rotateWithTool(axis));
	}

	/** Com um bloco na mão, o guia aprimorado coloca blocos em vez de apertar botões. */
	public boolean areButtonsActive(Player player) {
		return !builder || !(player.getMainHandItem().getItem() instanceof BlockItem);
	}

	/** Botão sob o ponto (absoluto) atingido, ou null. */
	public static GuideButtons.Button findButton(BlockState state, BlockPos pos, Vec3 hit) {
		return GuideButtons.find(state.getValue(ORIENTATION).toLocal(hit.subtract(Vec3.atLowerCornerOf(pos))));
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (level.isClientSide) {
			if (areButtonsActive(player)) {
				final GuideButtons.Button button = findButton(state, pos, hit.getLocation());
				if (button != null) OBNetwork.sendToServer(new GuideCommandPacket(pos, button.name()));
			}
			return InteractionResult.SUCCESS;
		}
		final ItemStack held = player.getMainHandItem();
		if (!held.isEmpty() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof GuideBlockEntity guide
				&& guide.onItemUse(sp, held, hit)) return InteractionResult.SUCCESS;
		return InteractionResult.PASS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		final Vec3 p = new Vec3(pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5);
		level.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0, 0);
		level.addParticle(ParticleTypes.FLAME, p.x, p.y, p.z, 0, 0, 0);
		if (builder) {
			level.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0, 0);
			greenFlame.accept(p);
		}
	}
}
