package openblocks.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;

/** Orbes agora se fundem (valor x quantidade), então são consumidos uma unidade por vez. */
final class XpOrbs {
	private XpOrbs() {}

	/** Consome unidades inteiras do orbe até o limite de pontos. Devolve quantos pontos foram retirados. */
	static int takeWhole(ExperienceOrb orb, int maxXp) {
		final int value = orb.getValue();
		if (orb.isRemoved()) return 0;
		if (value <= 0) {
			orb.discard();
			return 0;
		}
		final CompoundTag tag = new CompoundTag();
		orb.addAdditionalSaveData(tag);
		final int count = Math.max(1, tag.getInt("Count"));
		final int taken = Math.min(count, maxXp / value);
		if (taken <= 0) return 0;
		if (taken == count) orb.discard();
		else {
			tag.putInt("Count", count - taken);
			orb.readAdditionalSaveData(tag);
		}
		return taken * value;
	}

	/** Como {@link #takeWhole}, mas divide a última unidade quando ela não cabe inteira. */
	static int take(ExperienceOrb orb, int maxXp) {
		int taken = takeWhole(orb, maxXp);
		final int rest = maxXp - taken;
		if (orb.isRemoved() || rest <= 0) return taken;
		// aqui a unidade vale mais do que o espaço que sobrou
		final int value = orb.getValue();
		final Level level = orb.level();
		final int remaining = value - rest;
		takeWhole(orb, value);
		level.addFreshEntity(new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), remaining));
		return taken + rest;
	}
}
