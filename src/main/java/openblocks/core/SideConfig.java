package openblocks.core;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/** Lados liberados e opção "automático" por canal (as abas das máquinas). Tudo começa desligado, como no original. */
public class SideConfig {
	private final byte[] masks;
	private int autoFlags;

	public SideConfig(int channels) {
		masks = new byte[channels];
	}

	public int channels() {
		return masks.length;
	}

	public boolean allows(int channel, Direction side) {
		return side == null || (masks[channel] & 1 << side.ordinal()) != 0;
	}

	public Set<Direction> sides(int channel) {
		final Set<Direction> result = EnumSet.noneOf(Direction.class);
		for (Direction d : Direction.values())
			if ((masks[channel] & 1 << d.ordinal()) != 0) result.add(d);
		return result;
	}

	public void set(int channel, Direction side, boolean value) {
		if (value) masks[channel] |= (byte)(1 << side.ordinal());
		else masks[channel] &= (byte)~(1 << side.ordinal());
	}

	public void toggle(int channel, Direction side) {
		set(channel, side, !allows(channel, side));
	}

	public boolean auto(int channel) {
		return (autoFlags & 1 << channel) != 0;
	}

	public void setAuto(int channel, boolean value) {
		if (value) autoFlags |= 1 << channel;
		else autoFlags &= ~(1 << channel);
	}

	public CompoundTag save() {
		final CompoundTag tag = new CompoundTag();
		tag.putByteArray("Sides", masks.clone());
		tag.putInt("Auto", autoFlags);
		return tag;
	}

	public void load(CompoundTag tag) {
		final byte[] m = tag.getByteArray("Sides");
		for (int i = 0; i < masks.length; i++)
			masks[i] = i < m.length? m[i] : 0;
		autoFlags = tag.getInt("Auto");
	}

	/** BlockEntity cujas abas de lados podem ser editadas pelo menu. */
	public interface Holder {
		SideConfig getSideConfig();

		/** Chamado no servidor depois de uma alteração. */
		void onSideConfigChanged();
	}
}
