package openblocks.core;

import java.util.function.BiPredicate;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

/** Inventário ligado a um BlockEntity. O tamanho é fixo: dados salvos nunca o alteram. */
public class OBInventory extends ItemStackHandler {
	private final OBBlockEntity owner;
	private BiPredicate<Integer, ItemStack> validator = (slot, stack) -> true;
	private IntUnaryOperator limit = slot -> 64;

	public OBInventory(OBBlockEntity owner, int size) {
		super(size);
		this.owner = owner;
	}

	public OBInventory valid(BiPredicate<Integer, ItemStack> validator) {
		this.validator = validator;
		return this;
	}

	/** Limite de itens por slot (padrão 64). */
	public OBInventory limit(IntUnaryOperator limit) {
		this.limit = limit;
		return this;
	}

	@Override
	public int getSlotLimit(int slot) {
		return limit.applyAsInt(slot);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return validator.test(slot, stack);
	}

	@Override
	protected void onContentsChanged(int slot) {
		if (owner != null) owner.onInventoryChanged(slot);
	}

	public NonNullList<ItemStack> stacks() {
		return stacks;
	}

	public boolean isEmpty() {
		for (ItemStack s : stacks)
			if (!s.isEmpty()) return false;
		return true;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		final int size = stacks.size();
		final CompoundTag copy = nbt.copy();
		copy.remove("Size");
		for (int i = 0; i < size; i++)
			stacks.set(i, ItemStack.EMPTY);
		super.deserializeNBT(copy);
	}
}
