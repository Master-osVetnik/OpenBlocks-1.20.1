package openblocks.paint;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import openblocks.Config;
import openblocks.core.ColorMeta;

public class PaintBrushItem extends Item {
	private static final String TAG_COLOR = "color";
	public static final int MAX_USES = 24;

	public PaintBrushItem() {
		super(new Item.Properties().durability(MAX_USES).setNoRepair());
	}

	/** Cor da tinta no pincel, ou null se estiver limpo. */
	public static Integer getColor(ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		return tag != null && tag.contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC)? tag.getInt(TAG_COLOR) : null;
	}

	public static void setColor(ItemStack stack, int rgb) {
		stack.getOrCreateTag().putInt(TAG_COLOR, rgb);
	}

	/** Molha o pincel: cor nova e todos os usos de volta. */
	static void dip(ItemStack stack, int rgb) {
		setColor(stack, rgb);
		stack.setDamageValue(0);
	}

	static void addToTab(CreativeModeTab.Output out) {
		out.accept(PaintContent.PAINTBRUSH.get());
		for (ColorMeta c : ColorMeta.values()) {
			final ItemStack stack = new ItemStack(PaintContent.PAINTBRUSH.get());
			setColor(stack, c.rgb);
			out.accept(stack);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		final Integer color = getColor(stack);
		if (color != null) lines.add(Component.literal(String.format("#%06X", color)));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		if (ctx.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		final ItemStack stack = ctx.getItemInHand();
		final Integer color = getColor(stack);
		if (color == null || stack.getDamageValue() > MAX_USES) return InteractionResult.FAIL;
		final Level level = ctx.getLevel();
		// quem decide se algo mudou é o servidor
		if (level.isClientSide) return InteractionResult.SUCCESS;
		final BlockPos pos = ctx.getClickedPos();
		final Player player = ctx.getPlayer();
		final Direction[] sides = player != null && player.isShiftKeyDown()? Direction.values() : new Direction[] { ctx.getClickedFace() };
		boolean changed = CanvasRules.recolor(level, pos, color, sides);
		if (!changed && Config.paintbrushReplacesBlocks && CanvasRules.canReplace(level, pos)) {
			CanvasBlock.replace(level, pos);
			changed = CanvasRules.recolor(level, pos, color, sides);
		}
		if (!changed) return InteractionResult.FAIL;
		if (player != null) playSound(player, SoundEvents.SLIME_SQUISH);
		if (player == null || !player.getAbilities().instabuild) {
			stack.hurt(1, level.random, player instanceof ServerPlayer sp? sp : null);
			if (stack.getDamageValue() > MAX_USES) {
				stack.removeTagKey(TAG_COLOR);
				stack.setDamageValue(0);
			}
		}
		return InteractionResult.CONSUME;
	}

	private static void playSound(Player player, net.minecraft.sounds.SoundEvent sound) {
		player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.1F, 0.8F);
	}

	/** Só para registrar a cor no lado cliente. */
	public static int tint(ItemStack stack, int index) {
		final Integer color = index == 1? getColor(stack) : null;
		return color == null? -1 : color;
	}
}
