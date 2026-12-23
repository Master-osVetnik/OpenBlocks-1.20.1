package openblocks.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

/** Puxa e empurra itens entre um slot e os inventários vizinhos. */
public class ItemMover {
	private final Level level;
	private final BlockPos pos;
	private Collection<Direction> sides = List.of();
	private boolean randomize;
	private boolean firstOnly;
	private int maxSize = 64;

	public ItemMover(Level level, BlockPos pos) {
		this.level = level;
		this.pos = pos;
	}

	public ItemMover setSides(Collection<Direction> sides) {
		this.sides = sides;
		return this;
	}

	public ItemMover randomizeSides() {
		randomize = true;
		return this;
	}

	public ItemMover breakAfterFirstTry() {
		firstOnly = true;
		return this;
	}

	public ItemMover setMaxSize(int maxSize) {
		this.maxSize = maxSize;
		return this;
	}

	public static IItemHandler handlerAt(Level level, BlockPos pos, Direction side) {
		if (!level.isLoaded(pos)) return null;
		final BlockEntity be = level.getBlockEntity(pos);
		return be == null? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
	}

	private List<IItemHandler> findNeighbours() {
		final List<Direction> toCheck = new ArrayList<>(sides);
		if (randomize) Collections.shuffle(toCheck);
		final List<IItemHandler> result = new ArrayList<>();
		for (Direction side : toCheck) {
			final IItemHandler h = handlerAt(level, pos.relative(side), side.getOpposite());
			if (h != null) result.add(h);
			if (firstOnly) break;
		}
		return result;
	}

	public int pullToSlot(IItemHandler target, int targetSlot) {
		return pullToSlot(target, targetSlot, maxSize, findNeighbours());
	}

	public static int pullToSlot(IItemHandler target, int targetSlot, int maxSize, Iterable<IItemHandler> sources) {
		int moved = 0;
		for (IItemHandler source : sources)
			for (int slot = 0; slot < source.getSlots() && moved < maxSize; slot++) {
				moved += move(source, slot, target, targetSlot, maxSize - moved);
				final ItemStack current = target.getStackInSlot(targetSlot);
				if (!current.isEmpty() && current.getCount() >= current.getMaxStackSize()) return moved;
			}
		return moved;
	}

	public int pushFromSlot(IItemHandler source, int sourceSlot) {
		return pushFromSlot(source, sourceSlot, maxSize, findNeighbours());
	}

	public static int pushFromSlot(IItemHandler source, int sourceSlot, int maxSize, Iterable<IItemHandler> targets) {
		int moved = 0;
		for (IItemHandler target : targets)
			for (int slot = 0; slot < target.getSlots() && moved < maxSize; slot++)
				moved += move(source, sourceSlot, target, slot, maxSize - moved);
		return moved;
	}

	/** Move até "limit" itens; o que o destino recusar volta à origem. */
	private static int move(IItemHandler source, int sourceSlot, IItemHandler target, int targetSlot, int limit) {
		final ItemStack available = source.extractItem(sourceSlot, limit, true);
		if (available.isEmpty()) return 0;
		final int accepted = available.getCount() - target.insertItem(targetSlot, available, true).getCount();
		if (accepted <= 0) return 0;
		final ItemStack extracted = source.extractItem(sourceSlot, accepted, false);
		final ItemStack leftover = target.insertItem(targetSlot, extracted, false);
		if (!leftover.isEmpty()) source.insertItem(sourceSlot, leftover, false);
		return extracted.getCount() - leftover.getCount();
	}
}
