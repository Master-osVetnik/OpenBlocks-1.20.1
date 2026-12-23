package openblocks.curio.trophy;

import java.util.Map;
import java.util.Random;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import openblocks.Config;
import openblocks.core.Formula;

/** Chance de um mob morto por jogador derrubar seu troféu. */
public final class TrophyDrops {
	private TrophyDrops() {}

	private static final Random RANDOM = new Random();
	private static Formula formula;
	private static String formulaText;

	public static void init() {
		MinecraftForge.EVENT_BUS.addListener(TrophyDrops::onDrops);
	}

	static double chance(int looting) {
		if (!Config.trophyDropChanceFormula.equals(formulaText)) {
			formulaText = Config.trophyDropChanceFormula;
			formula = Formula.parse(formulaText, "trophyDropChanceFormula");
		}
		return Formula.evalOr(formula, Map.of("looting", (double)looting, "chance", Config.trophyDropChance), () -> {
			final double bias = RANDOM.nextDouble() / 4;
			final double selection = RANDOM.nextDouble();
			return (looting + bias) * Config.trophyDropChance - selection;
		});
	}

	private static void onDrops(LivingDropsEvent evt) {
		final LivingEntity entity = evt.getEntity();
		if (entity.level().isClientSide || !evt.isRecentlyHit() || !entity.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
		final Trophy trophy = Trophy.byType(entity.getType());
		if (trophy == null || chance(evt.getLootingLevel()) <= 0) return;
		final ItemEntity drop = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), trophy.toStack());
		drop.setDefaultPickUpDelay();
		evt.getDrops().add(drop);
	}
}
