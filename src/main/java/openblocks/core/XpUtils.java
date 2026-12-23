package openblocks.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Contas de experiência do OpenModsLib (EnchantmentUtils). */
public final class XpUtils {
	private XpUtils() {}

	public static int getPlayerXP(Player player) {
		return (int)(getExperienceForLevel(player.experienceLevel) + player.experienceProgress * player.getXpNeededForNextLevel());
	}

	public static void addPlayerXP(Player player, int amount) {
		final int experience = Math.max(0, getPlayerXP(player) + amount);
		player.totalExperience = experience;
		player.experienceLevel = getLevelForExperience(experience);
		player.experienceProgress = (float)(experience - getExperienceForLevel(player.experienceLevel)) / player.getXpNeededForNextLevel();
		// valor inválido força o reenvio da barra ao cliente mesmo que o total coincida
		if (player instanceof ServerPlayer sp) sp.giveExperienceLevels(0);
	}

	public static int xpBarCap(int level) {
		if (level >= 30) return 112 + (level - 30) * 9;
		if (level >= 15) return 37 + (level - 15) * 5;
		return 7 + level * 2;
	}

	private static int sum(int n, int a0, int d) {
		return n * (2 * a0 + (n - 1) * d) / 2;
	}

	public static int getExperienceForLevel(int level) {
		if (level <= 0) return 0;
		if (level <= 15) return sum(level, 7, 2);
		if (level <= 30) return 315 + sum(level - 15, 37, 5);
		return 1395 + sum(level - 30, 112, 9);
	}

	public static int getLevelForExperience(int targetXp) {
		int level = 0;
		while (true) {
			final int xpToNextLevel = xpBarCap(level);
			if (targetXp < xpToNextLevel) return level;
			level++;
			targetXp -= xpToNextLevel;
		}
	}
}
