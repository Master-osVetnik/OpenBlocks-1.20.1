package openblocks.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Bloco que aceita qualquer cor de 24 bits do pincel, face por face. */
public interface IPaintableBlock {
	/** @return verdadeiro se algo mudou */
	boolean recolorBlock(Level level, BlockPos pos, Direction side, int rgb);
}
