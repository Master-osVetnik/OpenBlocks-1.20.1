package openblocks.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface IElevatorBlock {
	enum PlayerRotation {
		NONE,
		NORTH,
		SOUTH,
		EAST,
		WEST
	}

	DyeColor getColor(Level level, BlockPos pos, BlockState state);

	PlayerRotation getRotation(Level level, BlockPos pos, BlockState state);
}
