package openblocks.curio.flimflam;

import java.util.Map;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import openblocks.Config;
import openblocks.core.Formula;
import openblocks.core.XpUtils;
import openblocks.curio.CurioContent;

/** Último Suspiro: o golpe fatal gasta experiência e deixa meio coração. */
public final class LastStandHandler {
	private LastStandHandler() {}

	private static Formula formula;
	private static String formulaText;

	public static int countLevels(LivingEntity living) {
		int count = 0;
		for (ItemStack stack : living.getArmorSlots())
			count += stack.getEnchantmentLevel(CurioContent.LAST_STAND.get());
		return count;
	}

	static float requiredXp(int levels, int xp, float health, float damage) {
		if (!Config.lastStandEnchantmentFormula.equals(formulaText)) {
			formulaText = Config.lastStandEnchantmentFormula;
			formula = Formula.parse(formulaText, "lastStandFormula");
		}
		return (float)Formula.evalOr(formula, Map.of("ench", (double)levels, "xp", (double)xp, "hp", (double)health, "dmg", (double)damage),
				() -> Math.max(1, 50 * (1 - (health - damage)) / levels));
	}

	public static void onHurt(LivingHurtEvent evt) {
		if (!Config.lastStandEnchantmentEnabled || !(evt.getEntity() instanceof Player player) || player.level().isClientSide) return;
		final int levels = countLevels(player);
		if (levels <= 0 || player.getHealth() - evt.getAmount() >= 1) return;
		final int available = XpUtils.getPlayerXP(player);
		final float required = requiredXp(levels, available, player.getHealth(), evt.getAmount());
		if (available < required) return;
		player.setHealth(1);
		XpUtils.addPlayerXP(player, -(int)required);
		evt.setAmount(0);
		evt.setCanceled(true);
	}
}
