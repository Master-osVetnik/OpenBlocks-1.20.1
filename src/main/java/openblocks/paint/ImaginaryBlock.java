package openblocks.paint;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.ForgeSoundType;
import openblocks.OBSounds;
import openblocks.core.OBBlock;
import openblocks.core.ShapeUtils;

/** Bloco imaginário: forma, cor e inversão ficam no BlockEntity; quem vê, seleciona ou pisa depende dos óculos. */
public class ImaginaryBlock extends OBBlock.Four {
	private static final double PANEL_HEIGHT = 1.6;

	public enum Shape {
		BLOCK(Shapes.block()),
		PANEL(box(0, 16 - PANEL_HEIGHT, 0, 16, 16, 16)),
		HALF_PANEL(box(0, 8 - PANEL_HEIGHT, 0, 16, 8, 16)),
		STAIRS(Shapes.or(box(0, 8 - PANEL_HEIGHT, 0, 16, 8, 8), box(0, 16 - PANEL_HEIGHT, 8, 16, 16, 16)), box(0, 8, 0, 16, 16, 16));

		public final String id = name().toLowerCase(Locale.ROOT);
		private final VoxelShape[] collision;
		private final VoxelShape[] outline;

		Shape(VoxelShape shape) {
			this(shape, shape);
		}

		Shape(VoxelShape collision, VoxelShape outline) {
			this.collision = ShapeUtils.horizontal(collision);
			this.outline = ShapeUtils.horizontal(outline);
		}
	}

	private static final SoundType SOUND = new ForgeSoundType(0.5F, 1.0F, OBSounds.ITEM_CRAYON_PLACE, OBSounds.ITEM_CRAYON_PLACE, OBSounds.ITEM_CRAYON_PLACE, OBSounds.ITEM_CRAYON_PLACE, OBSounds.ITEM_CRAYON_PLACE);

	public ImaginaryBlock() {
		super(soft(MapColor.NONE).sound(SOUND).noOcclusion().dynamicShape().forceSolidOff().noLootTable()
				.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, t) -> false));
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	private static Player player(CollisionContext ctx) {
		return ctx instanceof EntityCollisionContext e && e.getEntity() instanceof Player p? p : null;
	}

	private static VoxelShape shapeFor(ImaginaryBlockEntity.Property property, BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		final Player player = player(ctx);
		if (player == null || !(level.getBlockEntity(pos) instanceof ImaginaryBlockEntity be) || !be.is(property, player)) return Shapes.empty();
		final Shape shape = be.getShape();
		return (property == ImaginaryBlockEntity.Property.SOLID? shape.collision : shape.outline)[state.getValue(FACING).ordinal()];
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return shapeFor(ImaginaryBlockEntity.Property.SELECTABLE, state, level, pos, ctx);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return shapeFor(ImaginaryBlockEntity.Property.SOLID, state, level, pos, ctx);
	}

	/** Não aproxima a câmera nem corta a visão. */
	@Override
	public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return Shapes.empty();
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}
}
