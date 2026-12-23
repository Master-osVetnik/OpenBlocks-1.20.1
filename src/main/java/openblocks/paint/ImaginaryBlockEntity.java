package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.core.OBBlockEntity;

public class ImaginaryBlockEntity extends OBBlockEntity {
	public enum Property {
		VISIBLE, SELECTABLE, SOLID
	}

	/** null = desenhado a lápis. */
	private Integer color;
	private boolean inverted;
	private ImaginaryBlock.Shape shape = ImaginaryBlock.Shape.BLOCK;
	/** Só no cliente: opacidade atual, de 0 a 1. */
	public float visibility;

	public ImaginaryBlockEntity(BlockPos pos, BlockState state) {
		super(PaintContent.IMAGINARY_BE.get(), pos, state);
	}

	void setup(Integer color, boolean inverted, ImaginaryBlock.Shape shape) {
		this.color = color;
		this.inverted = inverted;
		this.shape = shape;
		sync();
	}

	public boolean isPencil() {
		return color == null;
	}

	/** Cor do giz; branco no lápis. */
	public int getColor() {
		return color == null? 0xFFFFFF : color;
	}

	public boolean isInverted() {
		return inverted;
	}

	public ImaginaryBlock.Shape getShape() {
		return shape;
	}

	public boolean is(Property what, Player player) {
		if (what == Property.VISIBLE && player.isSpectator()) return true;
		if (what == Property.SOLID && isPencil()) return true;
		final ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		return helmet.getItem() instanceof ImaginationGlassesItem glasses? glasses.checkBlock(what, helmet, this) : inverted;
	}

	@Override
	public ItemStack getPickItem(Player player) {
		return ImaginaryItem.create(color, ImaginaryItem.Mode.of(shape, inverted));
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		if (color != null) tag.putInt("Color", color);
		tag.putBoolean("IsInverted", inverted);
		tag.putByte("Shape", (byte)shape.ordinal());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		color = tag.contains("Color", Tag.TAG_ANY_NUMERIC)? tag.getInt("Color") : null;
		inverted = tag.getBoolean("IsInverted");
		final ImaginaryBlock.Shape[] shapes = ImaginaryBlock.Shape.values();
		shape = shapes[Mth.clamp(tag.getByte("Shape"), 0, shapes.length - 1)];
	}
}
