package openblocks.paint;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBInventory;

public class PaintMixerBlockEntity extends OBBlockEntity implements MenuProvider {
	public static final int PROGRESS_TICKS = 300;
	public static final int SLOT_PAINT = 0;
	/** Antiga saída, hoje junto com a entrada; continua existindo só para manter a numeração. */
	public static final int SLOT_RESERVED = 1;

	/** Corantes, na ordem dos slots a partir do 2. */
	public enum Ink {
		CYAN(DyeColor.CYAN, "lvlCyan"), MAGENTA(DyeColor.MAGENTA, "lvlMagenta"), YELLOW(DyeColor.YELLOW, "lvlYellow"), BLACK(DyeColor.BLACK, "lvlBlack");

		private static final Ink[] VALUES = values();
		public final int slot = ordinal() + 2;
		private final DyeColor dye;
		private final String tag;

		Ink(DyeColor dye, String tag) {
			this.dye = dye;
			this.tag = tag;
		}

		boolean accepts(ItemStack stack) {
			return stack.is(dye.getTag());
		}
	}

	public final OBInventory inventory = new OBInventory(this, 6).valid(PaintMixerBlockEntity::isValid);
	private final LazyOptional<IItemHandler> handler = LazyOptional.of(() -> inventory);
	private final float[] levels = new float[4];
	private int canColor = 0xFFFFFF;
	private int color = 0xFF0000;
	/** Muda sempre que a tela deve voltar a mostrar {@link #color}, mesmo que o valor seja igual. */
	private int colorRevision;
	private int progress;
	private boolean working;
	private boolean hasPaint;
	private boolean dirty;

	public PaintMixerBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.PAINT_MIXER_BE.get(), pos, state);
	}

	private static boolean isPaint(ItemStack stack) {
		return stack.getItem() instanceof PaintCanItem || stack.is(Items.MILK_BUCKET);
	}

	private static boolean isValid(int slot, ItemStack stack) {
		if (slot == SLOT_PAINT) return isPaint(stack);
		return slot >= 2 && Ink.VALUES[slot - 2].accepts(stack);
	}

	/** Parcelas de ciano, magenta, amarelo e preto da cor, de 0 a 1. */
	private static float[] toInk(int rgb) {
		float c = 1 - (rgb >> 16 & 0xFF) / 255F;
		float m = 1 - (rgb >> 8 & 0xFF) / 255F;
		float y = 1 - (rgb & 0xFF) / 255F;
		final float k = Math.min(c, Math.min(m, y));
		if (k == 1) c = m = y = 0;
		else {
			c = (c - k) / (1 - k);
			m = (m - k) / (1 - k);
			y = (y - k) / (1 - k);
		}
		return new float[] { c, m, y, k };
	}

	@Override
	public void tick() {
		if (level.isClientSide) return;
		if (working) {
			if (!isPaint(inventory.getStackInSlot(SLOT_PAINT)) || !hasSufficientInk()) stop();
			else if (progress >= PROGRESS_TICKS) finish();
			else {
				progress++;
				dirty = true;
			}
		}
		for (Ink ink : Ink.VALUES)
			if (levels[ink.ordinal()] <= 1) refill(ink);
		if (dirty) {
			dirty = false;
			sync();
		}
	}

	private void stop() {
		working = false;
		progress = 0;
		dirty = true;
	}

	private void finish() {
		stop();
		final float[] used = toInk(color);
		for (int i = 0; i < used.length; i++)
			levels[i] -= used[i];
		final int result = color;
		inventory.setStackInSlot(SLOT_PAINT, PaintCanItem.create(result, PaintCanItem.FULL_CAN_SIZE));
	}

	private boolean refill(Ink ink) {
		if (!ink.accepts(inventory.getStackInSlot(ink.slot)) || inventory.extractItem(ink.slot, 1, false).isEmpty()) return false;
		levels[ink.ordinal()] += 1;
		dirty = true;
		return true;
	}

	private boolean hasSufficientInk() {
		final float[] needed = toInk(color);
		for (Ink ink : Ink.VALUES)
			if (needed[ink.ordinal()] > levels[ink.ordinal()] && !refill(ink)) return false;
		return true;
	}

	/** Pedido da tela: começa a misturar, ou recomeça se a cor mudou. */
	public void changeColor(int requested) {
		if (working) {
			if (requested == color) return;
			stop();
		}
		color = requested;
		colorRevision++;
		working = true;
		dirty = true;
	}

	@Override
	protected void onInventoryChanged(int slot) {
		super.onInventoryChanged(slot);
		if (level == null || level.isClientSide) return;
		final ItemStack can = inventory.getStackInSlot(SLOT_PAINT);
		if (slot == SLOT_PAINT && can.getItem() instanceof PaintCanItem && !working) {
			color = PaintCanItem.getColor(can);
			colorRevision++;
		}
		hasPaint = isPaint(can);
		if (hasPaint) canColor = can.getItem() instanceof PaintCanItem? PaintCanItem.getColor(can) : 0xFFFFFF;
		dirty = true;
	}

	public float getInk(Ink ink) {
		return levels[ink.ordinal()];
	}

	public int getProgress() {
		return progress;
	}

	public int getColor() {
		return color;
	}

	public int getColorRevision() {
		return colorRevision;
	}

	public boolean hasPaint() {
		return hasPaint;
	}

	/** Cor mostrada na lata, passando da antiga para a nova durante a mistura. */
	public int getShownColor() {
		final float amount = (float)progress / PROGRESS_TICKS;
		int result = 0;
		for (int shift = 16; shift >= 0; shift -= 8)
			result |= (int)((canColor >> shift & 0xFF) * (1 - amount) + (color >> shift & 0xFF) * amount) << shift;
		return result;
	}

	// ---- menu e itens

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
		return new PaintMixerMenu(id, playerInventory, this);
	}

	@Override
	protected IItemHandler droppedInventory() {
		return inventory;
	}

	private ItemStack toStack() {
		final ItemStack stack = new ItemStack(PaintContent.PAINT_MIXER.get());
		stack.getOrCreateTag().putInt("color", color);
		for (Ink ink : Ink.VALUES)
			stack.getOrCreateTag().putFloat(ink.tag, levels[ink.ordinal()]);
		return stack;
	}

	@Override
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		return List.of(toStack());
	}

	@Override
	public ItemStack getPickItem(Player player) {
		return toStack();
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		if (tag == null) return;
		readKept(tag);
		sync();
	}

	private void readKept(CompoundTag tag) {
		if (tag.contains("color", Tag.TAG_ANY_NUMERIC)) color = tag.getInt("color");
		for (Ink ink : Ink.VALUES)
			levels[ink.ordinal()] = tag.getFloat(ink.tag);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putInt("color", color);
		tag.putInt("canColor", canColor);
		tag.putInt("progress", progress);
		tag.putBoolean("working", working);
		tag.putBoolean("hasPaint", hasPaint);
		for (Ink ink : Ink.VALUES)
			tag.putFloat(ink.tag, levels[ink.ordinal()]);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		readKept(tag);
		canColor = tag.getInt("canColor");
		progress = tag.getInt("progress");
		working = tag.getBoolean("working");
		hasPaint = tag.getBoolean("hasPaint");
	}

	/** O inventário vai pelo menu; aqui, só o que a tela e o desenho da lata usam. */
	@Override
	protected void writeSync(CompoundTag tag) {
		saveAdditional(tag);
		tag.remove("inventory");
		tag.putInt("revision", colorRevision);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		readKept(tag);
		canColor = tag.getInt("canColor");
		progress = tag.getInt("progress");
		hasPaint = tag.getBoolean("hasPaint");
		colorRevision = tag.getInt("revision");
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		return cap == ForgeCapabilities.ITEM_HANDLER? handler.cast() : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		handler.invalidate();
	}
}
