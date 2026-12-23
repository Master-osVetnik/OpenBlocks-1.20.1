package openblocks.curio;

import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import openblocks.core.OBBlock;

public class GoldenEggBlock extends OBBlock {
	public GoldenEggBlock() {
		super(soft(MapColor.DIRT).noOcclusion());
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}
}
