package openblocks.paint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlockEntity;

public class CanvasBlockEntity extends OBBlockEntity {
	/**
	 * Tudo que o modelo precisa saber. "paint" segue a ordem de aplicação, da mais recente para a mais antiga: é ela que
	 * decide quem pinta as faces inclinadas.
	 */
	public record Look(BlockState painted, List<SidePaint> paint, Map<Direction, CanvasSide.Pattern> covers) {}

	/** Pintura composta de uma face, usada como chave de cache no cliente. */
	public static final class SidePaint {
		public final Direction side;
		public final int[] pixels;
		private final int hash;

		SidePaint(Direction side, int[] pixels) {
			this.side = side;
			this.pixels = pixels;
			this.hash = Arrays.hashCode(pixels) * 31 + side.ordinal();
		}

		@Override
		public int hashCode() {
			return hash;
		}

		@Override
		public boolean equals(Object o) {
			return this == o || o instanceof SidePaint p && hash == p.hash && side == p.side && Arrays.equals(pixels, p.pixels);
		}
	}

	public static final ModelProperty<Look> LOOK = new ModelProperty<>();

	private final Map<Direction, CanvasSide> sides = new EnumMap<>(Direction.class);
	private final List<Direction> order = new ArrayList<>(List.of(Direction.values()));
	private BlockState painted = Blocks.AIR.defaultBlockState();
	private volatile ModelData modelData;

	public CanvasBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.CANVAS_BE.get(), pos, state);
		for (Direction d : Direction.values())
			sides.put(d, new CanvasSide());
	}

	/** Bloco que a lona substituiu, ou ar na lona comum. */
	public BlockState getPainted() {
		return painted;
	}

	void setPainted(BlockState state) {
		painted = state;
		changed();
	}

	public CanvasSide getSide(Direction side) {
		return sides.get(side);
	}

	private void changed() {
		modelData = null;
		sync();
	}

	public boolean isUnpainted() {
		return sides.values().stream().allMatch(CanvasSide::isUnpainted);
	}

	public void applyPaint(int rgb, Direction side) {
		sides.get(side).applyPaint(rgb);
		order.remove(side);
		order.add(0, side);
		changed();
	}

	private void dropStencil(StencilPattern stencil, BlockPos where) {
		if (stencil != null) BlockUtils.dropItem(level, where, stencil.toStack(1));
	}

	/** Limpa as faces; sem nenhuma tinta, o bloco original volta. */
	public void removePaint(Direction... toClear) {
		if (level.isClientSide) return;
		for (Direction d : toClear) {
			final CanvasSide side = sides.get(d);
			side.clearPaint();
			dropStencil(side.popStencil(), worldPosition.relative(d));
		}
		changed();
		if (isUnpainted() && !painted.isAir()) restore();
	}

	private void restore() {
		final BlockState original = painted;
		level.setBlock(worldPosition, original, Block.UPDATE_ALL);
		// enquanto pintado o bloco não acompanhou os vizinhos (cercas) nem percebeu a falta de apoio (tochas)
		Block.updateOrDestroy(original, Block.updateFromNeighbourShapes(original, level, worldPosition), level, worldPosition, Block.UPDATE_ALL);
	}

	public boolean useStencil(Direction side, StencilPattern stencil) {
		if (!sides.get(side).putStencil(stencil)) return false;
		changed();
		return true;
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		final Item held = player.getMainHandItem().getItem();
		if (held instanceof SqueegeeItem || held instanceof PaintBrushItem || held instanceof StencilItem) return InteractionResult.PASS;
		final CanvasSide side = sides.get(hit.getDirection());
		if (side.getCover() == null) return InteractionResult.PASS;
		if (!level.isClientSide) {
			if (player.isShiftKeyDown()) dropStencil(side.popStencil(), worldPosition.relative(hit.getDirection()));
			else side.rotateCover();
			changed();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Os estênceis encaixados caem sempre que a lona some, seja qual for o motivo. */
	@Override
	public void dropContents() {
		for (CanvasSide side : sides.values())
			dropStencil(side.popStencil(), worldPosition);
	}

	// ---- dados

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Painted", NbtUtils.writeBlockState(painted));
		sides.forEach((d, side) -> tag.put(d.getName(), side.write()));
		tag.putIntArray("Order", order.stream().mapToInt(Direction::get3DDataValue).toArray());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		final HolderGetter<Block> blocks = level != null? level.holderLookup(Registries.BLOCK) : BuiltInRegistries.BLOCK.asLookup();
		painted = NbtUtils.readBlockState(blocks, tag.getCompound("Painted"));
		sides.forEach((d, side) -> side.read(tag.getCompound(d.getName())));
		final List<Direction> saved = Arrays.stream(tag.getIntArray("Order")).mapToObj(Direction::from3DDataValue).distinct().toList();
		if (saved.size() == 6) {
			order.clear();
			order.addAll(saved);
		}
		modelData = null;
	}

	@Override
	protected void readSync(CompoundTag tag) {
		super.readSync(tag);
		refreshModel();
	}

	@Override
	public ModelData getModelData() {
		ModelData result = modelData;
		if (result == null) {
			final List<SidePaint> paint = new ArrayList<>();
			for (Direction d : order)
				if (!sides.get(d).isUnpainted()) paint.add(new SidePaint(d, sides.get(d).compose()));
			final Map<Direction, CanvasSide.Pattern> covers = new EnumMap<>(Direction.class);
			sides.forEach((d, side) -> {
				if (side.getCover() != null) covers.put(d, side.getCover());
			});
			modelData = result = ModelData.builder().with(LOOK, new Look(painted, List.copyOf(paint), Map.copyOf(covers))).build();
		}
		return result;
	}
}
