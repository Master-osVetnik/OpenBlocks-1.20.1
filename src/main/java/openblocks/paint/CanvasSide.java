package openblocks.paint;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Pintura de uma face da lona: cor de fundo, camadas pintadas através de estênceis e o estêncil ainda encaixado. */
public final class CanvasSide {
	private static final int SIZE = StencilPattern.SIZE;

	/** Desenho com a rotação em quartos de volta no sentido horário. */
	public record Pattern(StencilPattern stencil, int rotation) {
		boolean isHole(int column, int row) {
			final int last = SIZE - 1;
			return stencil.isHole(switch (rotation) {
				case 1 -> (last - column) * SIZE + row;
				case 2 -> (last - row) * SIZE + last - column;
				case 3 -> column * SIZE + last - row;
				default -> row * SIZE + column;
			});
		}

		CompoundTag write() {
			final CompoundTag tag = new CompoundTag();
			tag.putByte("Rotation", (byte)rotation);
			tag.putString("Stencil", stencil.id());
			return tag;
		}

		static Pattern read(CompoundTag tag) {
			final StencilPattern stencil = StencilPattern.byId(tag.getString("Stencil"));
			return stencil == null? null : new Pattern(stencil, tag.getByte("Rotation") & 3);
		}
	}

	private record Layer(Pattern pattern, int color) {}

	private static final int OPAQUE = 0xFF000000;

	/** 0 = sem fundo; senão, cor com alfa cheio. */
	private int background;
	private final List<Layer> layers = new ArrayList<>();
	private Pattern cover;

	public boolean isUnpainted() {
		return background == 0 && layers.isEmpty();
	}

	public Pattern getCover() {
		return cover;
	}

	public void applyPaint(int rgb) {
		final int color = OPAQUE | rgb;
		if (cover == null) {
			layers.clear();
			background = color;
			return;
		}
		// repintar com o mesmo estêncil só troca a cor da última camada
		if (!layers.isEmpty() && layers.get(layers.size() - 1).pattern.equals(cover)) layers.remove(layers.size() - 1);
		layers.add(new Layer(cover, color));
	}

	public boolean rotateCover() {
		if (cover == null) return false;
		cover = new Pattern(cover.stencil, cover.rotation + 1 & 3);
		return true;
	}

	public boolean putStencil(StencilPattern stencil) {
		if (cover != null) return false;
		cover = new Pattern(stencil, 0);
		return true;
	}

	/** Solta o estêncil encaixado; null se não havia. */
	public StencilPattern popStencil() {
		if (cover == null) return null;
		final StencilPattern result = cover.stencil;
		cover = null;
		return result;
	}

	public void clearPaint() {
		layers.clear();
		background = 0;
	}

	/** Cor final de cada pixel da face (linha por linha, do canto superior esquerdo); 0 onde não há tinta. */
	public int[] compose() {
		final int[] result = new int[SIZE * SIZE];
		for (int row = 0; row < SIZE; row++)
			for (int column = 0; column < SIZE; column++) {
				int color = background;
				for (Layer l : layers)
					if (l.pattern.isHole(column, row)) color = l.color;
				result[row * SIZE + column] = color;
			}
		return result;
	}

	public CompoundTag write() {
		final CompoundTag tag = new CompoundTag();
		tag.putInt("Background", background);
		final ListTag list = new ListTag();
		for (Layer l : layers) {
			final CompoundTag layer = l.pattern.write();
			layer.putInt("Color", l.color);
			list.add(layer);
		}
		tag.put("Layers", list);
		if (cover != null) tag.put("Cover", cover.write());
		return tag;
	}

	public void read(CompoundTag tag) {
		background = tag.getInt("Background");
		layers.clear();
		for (Tag t : tag.getList("Layers", Tag.TAG_COMPOUND)) {
			final Pattern pattern = Pattern.read((CompoundTag)t);
			if (pattern != null) layers.add(new Layer(pattern, OPAQUE | ((CompoundTag)t).getInt("Color")));
		}
		cover = tag.contains("Cover", Tag.TAG_COMPOUND)? Pattern.read(tag.getCompound("Cover")) : null;
	}
}
