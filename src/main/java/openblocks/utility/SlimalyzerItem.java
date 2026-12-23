package openblocks.utility;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import openblocks.OBSounds;

/** Acende em chunks de slime. A verificação é do servidor, porque o cliente não conhece a seed. */
public class SlimalyzerItem extends Item {
	private static final String TAG_ACTIVE = "Active";

	public SlimalyzerItem() {
		super(new Properties());
	}

	public static boolean isActive(ItemStack stack) {
		return stack.getTag() != null && stack.getTag().getBoolean(TAG_ACTIVE);
	}

	public static boolean isSlimeChunk(ServerLevel level, ChunkPos chunk) {
		return WorldgenRandom.seedSlimeChunk(chunk.x, chunk.z, level.getSeed(), 987234911L).nextInt(10) == 0;
	}

	private static boolean update(ItemStack stack, ServerLevel level, Entity entity) {
		final boolean slime = isSlimeChunk(level, entity.chunkPosition());
		if (isActive(stack) == slime) return false;
		if (slime) level.playSound(null, entity.blockPosition(), OBSounds.ITEM_SLIMALYZER_PING.get(), SoundSource.PLAYERS, 1, 1);
		stack.getOrCreateTag().putBoolean(TAG_ACTIVE, slime);
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level instanceof ServerLevel sl) update(stack, sl, entity);
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		if (entity.level() instanceof ServerLevel sl) {
			final ItemStack copy = stack.copy();
			if (update(copy, sl, entity)) entity.setItem(copy);
		}
		return false;
	}
}
