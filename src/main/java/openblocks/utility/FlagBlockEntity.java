package openblocks.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.core.OBBlockEntity;

public class FlagBlockEntity extends OBBlockEntity {
	private float angle;

	public FlagBlockEntity(BlockPos pos, BlockState state) {
		super(UtilityContent.FLAG_BE.get(), pos, state);
	}

	public float getAngle() {
		return angle;
	}

	public void setAngle(float angle) {
		this.angle = angle;
		sync();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putFloat("Angle", angle);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		angle = tag.getFloat("Angle");
	}
}
