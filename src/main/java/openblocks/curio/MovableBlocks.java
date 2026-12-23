package openblocks.curio;

import java.util.Arrays;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.Config;

/** Blocos que o ovo dourado pode levantar (parte de blocos de MagnetWhitelists). */
public final class MovableBlocks {
	private MovableBlocks() {}

	private static final Set<BlockEntityType<?>> BLOCK_ENTITIES = Set.of(BlockEntityType.BEACON, BlockEntityType.BREWING_STAND, BlockEntityType.CHEST, BlockEntityType.TRAPPED_CHEST,
			BlockEntityType.COMMAND_BLOCK, BlockEntityType.DISPENSER, BlockEntityType.DROPPER, BlockEntityType.ENCHANTING_TABLE, BlockEntityType.ENDER_CHEST,
			BlockEntityType.FURNACE, BlockEntityType.HOPPER, BlockEntityType.JUKEBOX);

	public static boolean test(Level level, BlockPos pos) {
		final BlockState state = level.getBlockState(pos);
		if (state.isAir()) return false;
		if (state.hasBlockEntity()) {
			final BlockEntity be = level.getBlockEntity(pos);
			return be != null && (BLOCK_ENTITIES.contains(be.getType())
					|| Arrays.asList(Config.magnetTileEntityWhitelist).contains(String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()))));
		}
		if (state.getDestroySpeed(level, pos) < 0) return false;
		return state.getRenderShape() == RenderShape.MODEL && state.getFluidState().isEmpty()
				|| Arrays.asList(Config.magnetBlockWhitelist).contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
	}
}
