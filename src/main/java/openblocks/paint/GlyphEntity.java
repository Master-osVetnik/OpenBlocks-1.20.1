package openblocks.paint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.sounds.SoundEvents;

/** Letra de meio bloco presa à parede, com posição ajustada de pixel em pixel. */
public class GlyphEntity extends HangingEntity implements IEntityAdditionalSpawnData {
	private static final double DEPTH = 0.5 / 16;
	private static final int SIZE = 8;

	private int charIndex = GlyphItem.DEFAULT_CHAR;
	/** Centro da letra dentro da face, em pixels (x ou z do mundo, e y). */
	private byte offsetX = 8;
	private byte offsetY = 8;

	public GlyphEntity(EntityType<? extends GlyphEntity> type, Level level) {
		super(type, level);
	}

	public GlyphEntity(Level level, BlockPos pos, Direction side, int charIndex, byte offsetX, byte offsetY) {
		super(PaintContent.GLYPH_ENTITY.get(), level, pos);
		this.charIndex = charIndex;
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		setDirection(side);
	}

	public ItemStack getStack() {
		return GlyphItem.create(charIndex, 1);
	}

	private boolean alongZ() {
		return direction.getAxis() == Direction.Axis.X;
	}

	/** A posição da entidade já inclui o deslocamento; sem descontá-lo, o bloco de apoio sairia errado. */
	@Override
	public void setPos(double x, double y, double z) {
		if (direction != null) {
			final double shift = (offsetX - 8) / 16.0;
			if (alongZ()) z -= shift;
			else x -= shift;
			y -= (offsetY - 8) / 16.0;
		}
		super.setPos(x, y, z);
	}

	@Override
	protected void recalculateBoundingBox() {
		if (direction == null || pos == null) return;
		final double shift = (offsetX - 8) / 16.0;
		final double x = pos.getX() + 0.5 - direction.getStepX() * (1 - DEPTH) / 2 + (alongZ()? 0 : shift);
		final double y = pos.getY() + 0.5 + (offsetY - 8) / 16.0;
		final double z = pos.getZ() + 0.5 - direction.getStepZ() * (1 - DEPTH) / 2 + (alongZ()? shift : 0);
		setPosRaw(x, y, z);
		final double half = SIZE / 32.0;
		final double halfX = alongZ()? DEPTH / 2 : half;
		final double halfZ = alongZ()? half : DEPTH / 2;
		setBoundingBox(new AABB(x - halfX, y - half, z - halfZ, x + halfX, y + half, z + halfZ));
	}

	@Override
	public int getWidth() {
		return SIZE;
	}

	@Override
	public int getHeight() {
		return SIZE;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		final double range = 64 * getViewScale();
		return distance < range * range;
	}

	@Override
	public void dropItem(Entity breaker) {
		if (!level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) return;
		playSound(SoundEvents.PAINTING_BREAK, 1, 1);
		if (breaker instanceof Player player && player.getAbilities().instabuild) return;
		spawnAtLocation(getStack(), 0);
	}

	@Override
	public void playPlacementSound() {
		playSound(SoundEvents.PAINTING_PLACE, 1, 1);
	}

	@Override
	public ItemStack getPickedResult(HitResult target) {
		return getStack();
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putByte("Facing", (byte)direction.get2DDataValue());
		tag.putInt("CharIndex", charIndex);
		tag.putByte("OffsetX", offsetX);
		tag.putByte("OffsetY", offsetY);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		charIndex = tag.getInt("CharIndex");
		offsetX = tag.getByte("OffsetX");
		offsetY = tag.getByte("OffsetY");
		super.readAdditionalSaveData(tag);
		setDirection(Direction.from2DDataValue(tag.getByte("Facing")));
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buf) {
		buf.writeVarInt(charIndex);
		buf.writeEnum(direction);
		buf.writeBlockPos(pos);
		buf.writeByte(offsetX);
		buf.writeByte(offsetY);
	}

	@Override
	public void readSpawnData(FriendlyByteBuf buf) {
		charIndex = buf.readVarInt();
		final Direction side = buf.readEnum(Direction.class);
		pos = buf.readBlockPos();
		offsetX = buf.readByte();
		offsetY = buf.readByte();
		setDirection(side);
	}
}
