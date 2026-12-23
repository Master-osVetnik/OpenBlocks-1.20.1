package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

public class DrawingTableBlockEntity extends OBBlockEntity implements MenuProvider {
	private static final int MAX_PRINT_SIZE = 32;
	public static final int SLOT_INPUT = 0;
	public static final int SLOT_OUTPUT = 1;

	/** Só a entrada existe de verdade; a saída é a mesma quantidade já transformada. */
	public final OBInventory input = new OBInventory(this, 1).valid((slot, stack) -> stack.is(PaintContent.UNPREPARED_STENCIL.get()));
	private StencilPattern pattern = StencilPattern.CREEPER_FACE;
	private int glyph = GlyphItem.indexOf('A');
	private boolean glyphMode;
	private String text = "";
	private int textRevision;

	public DrawingTableBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.DRAWING_TABLE_BE.get(), pos, state);
	}

	public boolean isGlyphMode() {
		return glyphMode;
	}

	public String getText() {
		return text;
	}

	public int getTextRevision() {
		return textRevision;
	}

	/** Slots da tela: entrada e saída espelhada. Tirar da saída gasta a entrada. */
	final IItemHandlerModifiable slots = new IItemHandlerModifiable() {
		@Override
		public int getSlots() {
			return 2;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return slot == SLOT_INPUT? input.getStackInSlot(0) : createOutput(input.getStackInSlot(0).getCount());
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return slot == SLOT_INPUT? input.insertItem(0, stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			final ItemStack taken = input.extractItem(0, amount, simulate);
			return slot == SLOT_INPUT? taken : createOutput(taken.getCount());
		}

		@Override
		public int getSlotLimit(int slot) {
			return input.getSlotLimit(0);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return slot == SLOT_INPUT && input.isItemValid(0, stack);
		}

		@Override
		public void setStackInSlot(int slot, ItemStack stack) {
			if (slot == SLOT_INPUT) input.setStackInSlot(0, stack);
			else input.setStackInSlot(0, stack.isEmpty()? ItemStack.EMPTY : new ItemStack(PaintContent.UNPREPARED_STENCIL.get(), stack.getCount()));
		}
	};

	private ItemStack createOutput(int count) {
		if (count <= 0) return ItemStack.EMPTY;
		return glyphMode? GlyphItem.create(glyph, count) : StencilItem.create(pattern, count);
	}

	void select(int step) {
		if (glyphMode) glyph = Math.floorMod(glyph + step, GlyphItem.CHAR_COUNT);
		else pattern = pattern.next(step);
		sync();
	}

	void cycleMode() {
		glyphMode = !glyphMode;
		sync();
	}

	/** Gasta um estêncil virgem por letra; o que não coube ou não existe na fonte volta para o campo de texto. */
	void printGlyphs(String toPrint) {
		final int count = Math.min(MAX_PRINT_SIZE, Math.min(input.getStackInSlot(0).getCount(), toPrint.length()));
		int printed = 0;
		for (; printed < count; printed++) {
			final int index = GlyphItem.indexOf(toPrint.charAt(printed));
			if (index < 0) break;
			final ItemEntity drop = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, GlyphItem.create(index, 1));
			drop.setDefaultPickUpDelay();
			level.addFreshEntity(drop);
		}
		if (printed > 0) input.extractItem(0, printed, false);
		text = toPrint.substring(printed);
		textRevision++;
		sync();
	}

	// ---- menu e dados

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
		return new DrawingTableMenu(id, playerInventory, this);
	}

	@Override
	protected IItemHandler droppedInventory() {
		return input;
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("inventory", input.serializeNBT());
		tag.putString("pattern", pattern.id());
		tag.putInt("glyph", glyph);
		tag.putBoolean("glyphMode", glyphMode);
		tag.putString("text", text);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		if (tag.contains("inventory")) input.deserializeNBT(tag.getCompound("inventory"));
		final StencilPattern saved = StencilPattern.byId(tag.getString("pattern"));
		if (saved != null) pattern = saved;
		glyph = Math.floorMod(tag.getInt("glyph"), GlyphItem.CHAR_COUNT);
		glyphMode = tag.getBoolean("glyphMode");
		text = tag.getString("text");
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		saveAdditional(tag);
		tag.remove("inventory");
		tag.putInt("revision", textRevision);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		super.readSync(tag);
		textRevision = tag.getInt("revision");
	}
}
