package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class StencilItem extends Item {
	private static final String TAG_PATTERN = "Pattern";

	public StencilItem() {
		super(new Item.Properties());
	}

	public static ItemStack create(StencilPattern pattern, int count) {
		final ItemStack stack = new ItemStack(PaintContent.STENCIL.get(), count);
		stack.getOrCreateTag().putString(TAG_PATTERN, pattern.id());
		return stack;
	}

	/** Sem dado gravado vale o primeiro desenho. */
	public static StencilPattern getPattern(ItemStack stack) {
		final StencilPattern pattern = stack.hasTag()? StencilPattern.byId(stack.getTag().getString(TAG_PATTERN)) : null;
		return pattern == null? StencilPattern.CREEPER_FACE : pattern;
	}

	static void addToTab(CreativeModeTab.Output out) {
		for (StencilPattern p : StencilPattern.values())
			out.accept(create(p, 1));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		final Level level = ctx.getLevel();
		final BlockPos pos = ctx.getClickedPos();
		final CanvasBlockEntity existing = level.getBlockEntity(pos) instanceof CanvasBlockEntity be? be : null;
		final boolean fits = existing != null? existing.getSide(ctx.getClickedFace()).getCover() == null : CanvasRules.canReplace(level, pos);
		if (!fits) return InteractionResult.PASS;
		if (level.isClientSide) return InteractionResult.SUCCESS;
		CanvasBlock.replace(level, pos);
		if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas) || !canvas.useStencil(ctx.getClickedFace(), getPattern(ctx.getItemInHand()))) return InteractionResult.PASS;
		ctx.getItemInHand().shrink(1);
		return InteractionResult.CONSUME;
	}
}
