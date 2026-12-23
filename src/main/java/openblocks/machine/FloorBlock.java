package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import openblocks.core.BlockUtils;

/** Regras dos blocos que ficam apoiados no chão (isOnTopOfSolidBlock e ISurfaceAttachment do original). */
final class FloorBlock {
	private FloorBlock() {}

	static boolean canPlace(BlockPlaceContext ctx) {
		return ctx.getClickedFace() == Direction.UP;
	}

	static boolean isSupported(LevelReader level, BlockPos pos) {
		return BlockUtils.isNeighborSolid(level, pos, Direction.DOWN);
	}

	/** Quebra o bloco, com drop, quando o apoio some. */
	static void check(Level level, BlockPos pos) {
		if (!level.isClientSide && !isSupported(level, pos)) level.destroyBlock(pos, true);
	}
}
