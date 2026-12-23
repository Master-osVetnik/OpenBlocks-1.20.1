package openblocks.paint;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Letra de parede. O dado guardado é a posição na folha de caracteres "font/ascii". */
public class GlyphItem extends Item {
	private static final String TAG_CHAR = "CharIndex";
	/** Caracteres da folha básica, copiados do FontRenderer. */
	private static final char[] ALMOST_ASCII = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000".toCharArray();
	public static final int CHAR_COUNT = ALMOST_ASCII.length;
	private static final String DISPLAY_CHARS = " 0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
	public static final int DEFAULT_CHAR = indexOf('?');

	public GlyphItem() {
		super(new Item.Properties());
	}

	/** Posição na folha, ou -1 se a fonte não tem o caractere. */
	public static int indexOf(char ch) {
		if (ch != 0) for (int i = 0; i < ALMOST_ASCII.length; i++)
			if (ALMOST_ASCII[i] == ch) return i;
		return -1;
	}

	private static char charAt(int index) {
		return index >= 0 && index < CHAR_COUNT? ALMOST_ASCII[index] : '?';
	}

	public static boolean isHidden(int index) {
		final char ch = charAt(index);
		return ch != ' ' && (ch == 0 || Character.isWhitespace(ch));
	}

	public static ItemStack create(int index, int count) {
		final ItemStack stack = new ItemStack(PaintContent.GLYPH.get(), count);
		stack.getOrCreateTag().putInt(TAG_CHAR, index);
		return stack;
	}

	public static int getIndex(ItemStack stack) {
		return stack.hasTag() && stack.getTag().contains(TAG_CHAR, Tag.TAG_ANY_NUMERIC)? stack.getTag().getInt(TAG_CHAR) : DEFAULT_CHAR;
	}

	static void addToTab(CreativeModeTab.Output out) {
		for (char ch : DISPLAY_CHARS.toCharArray())
			out.accept(create(indexOf(ch), 1));
	}

	/** Todos os caracteres, só na busca (opção showInCreativeSearch). */
	static void addToSearch(CreativeModeTab.Output out) {
		for (int i = 0; i < CHAR_COUNT; i++)
			if (!isHidden(i) && DISPLAY_CHARS.indexOf(charAt(i)) < 0) out.accept(create(i, 1), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
	}

	@Override
	public Component getName(ItemStack stack) {
		final int index = getIndex(stack);
		return index == DEFAULT_CHAR? super.getName(stack) : Component.translatable("item.openblocks.glyph.with_char", String.valueOf(charAt(index)));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		final char ch = charAt(getIndex(stack));
		lines.add(Component.literal(String.format("%04X (%s)", (int)ch, Character.getName(ch))));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		final Direction side = ctx.getClickedFace();
		final BlockPos pos = ctx.getClickedPos().relative(side);
		final ItemStack stack = ctx.getItemInHand();
		final Player player = ctx.getPlayer();
		if (side.getAxis() == Direction.Axis.Y || player != null && !player.mayUseItemAt(pos, side, stack)) return InteractionResult.FAIL;
		final Level level = ctx.getLevel();
		final Vec3 hit = ctx.getClickLocation().subtract(Vec3.atLowerCornerOf(ctx.getClickedPos()));
		final byte offsetX = (byte)((side.getAxis() == Direction.Axis.X? hit.z : hit.x) * 16);
		final byte offsetY = (byte)(hit.y * 16);
		final GlyphEntity glyph = new GlyphEntity(level, pos, side, getIndex(stack), offsetX, offsetY);
		if (glyph.survives()) {
			if (!level.isClientSide) {
				glyph.playPlacementSound();
				level.addFreshEntity(glyph);
			}
			stack.shrink(1);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
