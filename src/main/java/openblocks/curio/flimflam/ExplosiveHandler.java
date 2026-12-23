package openblocks.curio.flimflam;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import openblocks.Config;
import openblocks.curio.CurioContent;

/** Instável: gasta pólvora para explodir quem ataca ou para quicar em vez de cair. */
public final class ExplosiveHandler {
	private ExplosiveHandler() {}

	private static final double HORIZONTAL_FACTOR = 5;
	private static final EquipmentSlot[] PROTECTION = { EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD };

	private record LevelInfo(double multiplier, double maxHeightBonus, float jumpPower, float armorPower, boolean destructive, int gunpowder) {
		void explode(Player player, float power) {
			if (!player.level().isClientSide) player.level().explode(player, player.getX(), player.getBoundingBox().minY, player.getZ(), power,
					destructive && Config.explosiveEnchantGrief? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
		}
	}

	private static final LevelInfo[] LEVELS = {
			new LevelInfo(0.10, 5, 5, 1, false, 1),
			new LevelInfo(0.75, 7.5, 10, 2, false, 2),
			new LevelInfo(1.00, 10, 5, 4, true, 4)
	};

	/** Só no cliente: multiplicador do próximo pulo. */
	private static final Map<Player, Double> JUMP_BOOSTS = new WeakHashMap<>();

	private static LevelInfo use(Player player, EquipmentSlot slot) {
		final ItemStack armor = player.getItemBySlot(slot);
		if (!Config.explosiveEnchantmentEnabled || !(armor.getItem() instanceof ArmorItem)) return null;
		final int level = armor.getEnchantmentLevel(CurioContent.EXPLOSIVE.get());
		if (level <= 0 || level > LEVELS.length) return null;
		final LevelInfo info = LEVELS[level - 1];
		for (ItemStack stack : player.getInventory().items) {
			if (!stack.is(Items.GUNPOWDER) || stack.getCount() < info.gunpowder) continue;
			if (!player.getAbilities().instabuild) {
				armor.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(slot));
				stack.shrink(info.gunpowder);
			}
			return info;
		}
		return null;
	}

	public static void onFall(LivingFallEvent evt) {
		if (!(evt.getEntity() instanceof Player player) || evt.getDistance() <= 4 || player.isShiftKeyDown()) return;
		final LevelInfo info = use(player, EquipmentSlot.FEET);
		if (info == null) return;
		info.explode(player, info.jumpPower);
		if (player.level().isClientSide && player.isLocalPlayer()) JUMP_BOOSTS.put(player, info.multiplier + Math.min(Math.sqrt(evt.getDistance()), info.maxHeightBonus));
		evt.setCanceled(true);
	}

	/** Cliente, no começo do tick seguinte à queda: pula com o impulso guardado. */
	public static void launch(Player player) {
		if (!JUMP_BOOSTS.containsKey(player)) return;
		player.jumpFromGround();
		JUMP_BOOSTS.remove(player);
		player.setOnGround(false);
	}

	public static void onJump(LivingJumpEvent evt) {
		if (!(evt.getEntity() instanceof Player player)) return;
		final Double boost = JUMP_BOOSTS.remove(player);
		if (boost == null) return;
		final Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x * boost * HORIZONTAL_FACTOR, motion.y * boost, motion.z * boost * HORIZONTAL_FACTOR);
	}

	private static boolean triggers(DamageSource source) {
		return source.getEntity() != null && (source.is(DamageTypes.ARROW) || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK));
	}

	public static void onAttack(LivingAttackEvent evt) {
		if (!(evt.getEntity() instanceof ServerPlayer player) || !triggers(evt.getSource())) return;
		for (EquipmentSlot slot : PROTECTION) {
			final LevelInfo info = use(player, slot);
			if (info == null) continue;
			info.explode(player, info.armorPower);
			return;
		}
	}
}
