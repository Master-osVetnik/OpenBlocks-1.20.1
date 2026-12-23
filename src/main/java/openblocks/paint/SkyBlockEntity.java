package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.core.OBBlockEntity;

/** Sem dados: existe para que o bloco seja desenhado por um renderizador próprio. */
public class SkyBlockEntity extends OBBlockEntity {
	public SkyBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.SKY_BE.get(), pos, state);
	}
}
