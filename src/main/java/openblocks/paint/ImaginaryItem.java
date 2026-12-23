package openblocks.paint;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.Config;
import openblocks.core.ColorMeta;

/** Lápis e giz de cera mágicos (no original, dois metadados do mesmo item). */
public class ImaginaryItem extends BlockItem {
	public static final float CRAFTING_COST = 1.0F;
	private static final String TAG_COLOR = "Color";
	private static final String TAG_USES = "Uses";
	private static final String TAG_MODE = "Mode";

	public enum Mode {
		BLOCK(1.0F, false, ImaginaryBlock.Shape.BLOCK),
		PANEL(0.5F, false, ImaginaryBlock.Shape.PANEL),
		HALF_PANEL(0.5F, false, ImaginaryBlock.Shape.HALF_PANEL),
		STAIRS(0.75F, false, ImaginaryBlock.Shape.STAIRS),
		INV_BLOCK(1.5F, true, ImaginaryBlock.Shape.BLOCK),
		INV_PANEL(1.0F, true, ImaginaryBlock.Shape.PANEL),
		INV_HALF_PANEL(1.0F, true, ImaginaryBlock.Shape.HALF_PANEL),
		INV_STAIRS(1.25F, true, ImaginaryBlock.Shape.STAIRS);

		private static final Mode[] VALUES = values();
		public final float cost;
		public final boolean inverted;
		public final ImaginaryBlock.Shape shape;

		Mode(float cost, boolean inverted, ImaginaryBlock.Shape shape) {
			this.cost = cost;
			this.inverted = inverted;
			this.shape = shape;
		}

		static Mode of(ImaginaryBlock.Shape shape, boolean inverted) {
			for (Mode m : VALUES)
				if (m.shape == shape && m.inverted == inverted) return m;
			return BLOCK;
		}

		Component getName() {
			return Component.translatable("openblocks.misc.mode." + (inverted? "inverted_" : "") + shape.id);
		}
	}

	private final boolean crayon;

	public ImaginaryItem(boolean crayon) {
		super(PaintContent.IMAGINARY.get(), new Item.Properties().stacksTo(1));
		this.crayon = crayon;
	}

	public static boolean isCrayon(ItemStack stack) {
		return stack.getItem() instanceof ImaginaryItem i && i.crayon;
	}

	/** Cor null = lápis. */
	public static ItemStack create(Integer color, Mode mode, float uses) {
		final ItemStack stack = new ItemStack((color == null? PaintContent.PENCIL : PaintContent.CRAYON).get());
		final CompoundTag tag = stack.getOrCreateTag();
		if (color != null) tag.putInt(TAG_COLOR, color);
		tag.putInt(TAG_MODE, mode.ordinal());
		tag.putFloat(TAG_USES, uses);
		return stack;
	}

	public static ItemStack create(Integer color, Mode mode) {
		return create(color, mode, Config.imaginaryItemUseCount);
	}

	static void addToTab(CreativeModeTab.Output out) {
		out.accept(create(null, Mode.BLOCK));
		for (ColorMeta c : ColorMeta.values())
			out.accept(create(c.rgb, Mode.BLOCK));
	}

	public static float getUses(ItemStack stack) {
		return stack.hasTag()? stack.getTag().getFloat(TAG_USES) : 0;
	}

	private static void setUses(ItemStack stack, float uses) {
		stack.getOrCreateTag().putFloat(TAG_USES, uses);
	}

	public static Mode getMode(ItemStack stack) {
		return stack.hasTag()? Mode.VALUES[Math.floorMod(stack.getTag().getInt(TAG_MODE), Mode.VALUES.length)] : Mode.BLOCK;
	}

	/** Cor do giz, ou null no lápis. */
	public static Integer getColor(ItemStack stack) {
		if (!isCrayon(stack)) return null;
		return stack.hasTag() && stack.getTag().contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC)? stack.getTag().getInt(TAG_COLOR) : 0xFFFFFF;
	}

	// ---- uso

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		final ItemStack stack = ctx.getItemInHand();
		final float uses = getUses(stack);
		if (uses <= 0) {
			stack.setCount(0);
			return InteractionResult.FAIL;
		}
		// sem usos para este modo, o clique segue adiante e, agachado, ainda troca de modo
		return uses < getMode(stack).cost? InteractionResult.PASS : super.useOn(ctx);
	}

	@Override
	protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack, BlockState state) {
		if (!(level.getBlockEntity(pos) instanceof ImaginaryBlockEntity be)) return false;
		final Mode mode = getMode(stack);
		be.setup(getColor(stack), mode.inverted, mode.shape);
		return true;
	}

	@Override
	public InteractionResult place(BlockPlaceContext ctx) {
		final ItemStack stack = ctx.getItemInHand();
		final int count = stack.getCount();
		final InteractionResult result = super.place(ctx);
		if (!result.consumesAction() || ctx.getPlayer() != null && ctx.getPlayer().getAbilities().instabuild) return result;
		// o item comum gasta uma unidade da pilha; este gasta usos
		stack.setCount(count);
		final float uses = Math.max(getUses(stack) - getMode(stack).cost, 0);
		setUses(stack, uses);
		if (uses <= 0) stack.setCount(0);
		return result;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (getUses(stack) <= 0) stack.setCount(0);
		else if (player.isShiftKeyDown()) {
			final Mode mode = Mode.VALUES[(getMode(stack).ordinal() + 1) % Mode.VALUES.length];
			stack.getOrCreateTag().putInt(TAG_MODE, mode.ordinal());
			if (level.isClientSide) player.displayClientMessage(Component.translatable("openblocks.misc.mode", mode.getName()), false);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	// ---- bancada

	@Override
	public boolean hasCraftingRemainingItem(ItemStack stack) {
		return true;
	}

	@Override
	public ItemStack getCraftingRemainingItem(ItemStack stack) {
		final float uses = getUses(stack) - CRAFTING_COST;
		if (uses <= 0) return ItemStack.EMPTY;
		final ItemStack copy = stack.copyWithCount(1);
		setUses(copy, uses);
		return copy;
	}

	// ---- textos

	@Override
	public String getDescriptionId() {
		return getOrCreateDescriptionId();
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("openblocks.misc.uses", getUses(stack)));
		final Integer color = getColor(stack);
		if (color != null) lines.add(Component.translatable("openblocks.misc.color", String.format("%06X", color)));
		lines.add(Component.translatable("openblocks.misc.mode", getMode(stack).getName()));
	}
}
