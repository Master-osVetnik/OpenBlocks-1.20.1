package openblocks.building;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Mapa de relevo de 64x64 com uma camada de terreno e outra de líquidos. Cada id tem o seu arquivo no mundo principal. */
public class HeightMapData extends SavedData {
	public static final int SIZE = 64;
	private static final int PIXELS = SIZE * SIZE;
	public static final int LAYER_TERRAIN = 0;
	public static final int LAYER_LIQUIDS = 1;
	private static final int MAX_LAYERS = 4;

	public static class Layer {
		/** Opacidade, 0 a 255. */
		public int alpha;
		/** Alturas em blocos; o mundo atual não cabe mais no byte do original. */
		public final short[] heights = new short[PIXELS];
		/** Ids de MapColor; 0 é vazio. */
		public final byte[] colors = new byte[PIXELS];

		private void load(CompoundTag tag) {
			alpha = tag.getByte("Alpha") & 0xFF;
			final int[] h = tag.getIntArray("Height");
			for (int i = 0; i < Math.min(PIXELS, h.length); i++)
				heights[i] = (short)h[i];
			final byte[] c = tag.getByteArray("Color");
			System.arraycopy(c, 0, colors, 0, Math.min(PIXELS, c.length));
		}

		private CompoundTag save() {
			final CompoundTag tag = new CompoundTag();
			tag.putByte("Alpha", (byte)alpha);
			final int[] h = new int[PIXELS];
			for (int i = 0; i < PIXELS; i++)
				h[i] = heights[i];
			tag.putIntArray("Height", h);
			tag.putByteArray("Color", colors.clone());
			return tag;
		}

		private void read(FriendlyByteBuf buf) {
			alpha = buf.readUnsignedByte();
			for (int i = 0; i < PIXELS; i++)
				heights[i] = buf.readShort();
			buf.readBytes(colors);
		}

		private void write(FriendlyByteBuf buf) {
			buf.writeByte(alpha);
			for (short h : heights)
				buf.writeShort(h);
			buf.writeBytes(colors);
		}
	}

	public Layer[] layers = new Layer[0];
	public ResourceLocation dimension = Level.OVERWORLD.location();
	public int centerX;
	public int centerZ;
	public byte scale;

	public HeightMapData() {}

	public static HeightMapData load(CompoundTag tag) {
		final HeightMapData result = new HeightMapData();
		final ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
		if (dimension != null) result.dimension = dimension;
		result.centerX = tag.getInt("CenterX");
		result.centerZ = tag.getInt("CenterZ");
		result.scale = clampScale(tag.getByte("Scale"));
		final ListTag list = tag.getList("Layers", Tag.TAG_COMPOUND);
		result.layers = new Layer[list.size()];
		for (int i = 0; i < result.layers.length; i++) {
			result.layers[i] = new Layer();
			result.layers[i].load(list.getCompound(i));
		}
		return result;
	}

	static byte clampScale(int scale) {
		return (byte)Math.max(0, Math.min(EmptyMapItem.MAX_SCALE, scale));
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		tag.putString("Dimension", dimension.toString());
		tag.putInt("CenterX", centerX);
		tag.putInt("CenterZ", centerZ);
		tag.putByte("Scale", scale);
		final ListTag list = new ListTag();
		for (Layer layer : layers)
			list.add(layer.save());
		tag.put("Layers", list);
		return tag;
	}

	public static HeightMapData read(FriendlyByteBuf buf) {
		final HeightMapData result = new HeightMapData();
		result.dimension = buf.readResourceLocation();
		result.centerX = buf.readInt();
		result.centerZ = buf.readInt();
		result.scale = buf.readByte();
		final int length = buf.readVarInt();
		if (length < 0 || length > MAX_LAYERS) throw new IllegalArgumentException("Camadas demais: " + length);
		result.layers = new Layer[length];
		for (int i = 0; i < length; i++) {
			result.layers[i] = new Layer();
			result.layers[i].read(buf);
		}
		return result;
	}

	public void write(FriendlyByteBuf buf) {
		buf.writeResourceLocation(dimension);
		buf.writeInt(centerX);
		buf.writeInt(centerZ);
		buf.writeByte(scale);
		buf.writeVarInt(layers.length);
		for (Layer layer : layers)
			layer.write(buf);
	}
}
