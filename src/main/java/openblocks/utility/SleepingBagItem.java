package openblocks.utility;

import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.SleepingLocationCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import openblocks.core.BlockUtils;
import openblocks.utility.client.SleepingBagModel;

/** Vestido no peito, faz o jogador dormir no chão sem mudar o ponto de renascimento. */
public class SleepingBagItem extends ArmorItem {
	private static final String TAG_SLEEPING = "Sleeping";
	private static final String TAG_SLOT = "Slot";

	public SleepingBagItem() {
		super(ArmorMaterials.IRON, ArmorItem.Type.CHESTPLATE, new Properties());
	}

	@Override
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
		return "openblocks:textures/models/sleeping_bag.png";
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(SleepingBagModel.EXTENSIONS);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack held = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(held);
		if (!level.isClientSide) {
			final ItemStack armor = player.getItemBySlot(EquipmentSlot.CHEST).copy();
			final ItemStack bag = held.copy();
			bag.getOrCreateTag().putInt(TAG_SLOT, player.getInventory().selected);
			player.setItemSlot(EquipmentSlot.CHEST, bag);
			if (!armor.isEmpty()) return InteractionResultHolder.success(armor);
			held.setCount(0);
		}
		return InteractionResultHolder.success(held);
	}

	@Override
	@SuppressWarnings("removal")
	public void onArmorTick(ItemStack stack, Level level, Player player) {
		if (!(player instanceof ServerPlayer sp) || player.isSleeping() || !player.isAlive()) return;
		final CompoundTag tag = stack.getOrCreateTag();
		if (tag.getBoolean(TAG_SLEEPING)) {
			// acabou de acordar
			tag.remove(TAG_SLEEPING);
			getOut(sp);
		} else if (trySleep(sp)) tag.putBoolean(TAG_SLEEPING, true);
		else getOut(sp);
	}

	private static boolean isNotSuffocating(Level level, BlockPos pos) {
		return level.isEmptyBlock(pos) || BlockUtils.collisionBox(level, pos) == null;
	}

	private static boolean isSolidEnough(Level level, BlockPos pos) {
		final AABB box = BlockUtils.collisionBox(level, pos);
		return box != null && box.getXsize() >= 0.5 && box.getYsize() >= 0.5 && box.getZsize() >= 0.5;
	}

	private static boolean trySleep(ServerPlayer player) {
		final Level level = player.level();
		final BlockPos pos = BlockPos.containing(player.getX(), player.getY() + 0.5, player.getZ());
		if (!isNotSuffocating(level, pos) || !isSolidEnough(level, pos.below())) {
			player.sendSystemMessage(Component.translatable("openblocks.misc.oh_no_ground"));
			return false;
		}
		final Either<BedSleepingProblem, Unit> result = startSleeping(player, pos);
		result.ifLeft(problem -> {
			if (problem.getMessage() != null) player.sendSystemMessage(problem.getMessage());
		});
		return result.right().isPresent();
	}

	/** Mesmas regras de ServerPlayer.startSleepInBed, sem exigir uma cama e sem tocar no ponto de renascimento. */
	private static Either<BedSleepingProblem, Unit> startSleeping(ServerPlayer player, BlockPos pos) {
		final Optional<BlockPos> optPos = Optional.of(pos);
		final BedSleepingProblem forced = ForgeEventFactory.onPlayerSleepInBed(player, optPos);
		if (forced != null) return Either.left(forced);
		if (player.isSleeping() || !player.isAlive()) return Either.left(BedSleepingProblem.OTHER_PROBLEM);
		if (!player.level().dimensionType().natural()) return Either.left(BedSleepingProblem.NOT_POSSIBLE_HERE);
		if (!ForgeEventFactory.fireSleepingTimeCheck(player, optPos)) return Either.left(BedSleepingProblem.NOT_POSSIBLE_NOW);
		if (!player.isCreative()) {
			final Vec3 center = Vec3.atBottomCenterOf(pos);
			final AABB area = new AABB(center.x - 8, center.y - 5, center.z - 8, center.x + 8, center.y + 5, center.z + 8);
			final List<Monster> monsters = player.level().getEntitiesOfClass(Monster.class, area, m -> m.isPreventingPlayerRest(player));
			if (!monsters.isEmpty()) return Either.left(BedSleepingProblem.NOT_SAFE);
		}
		player.startSleeping(pos);
		player.sleepCounter = 0;
		player.awardStat(Stats.SLEEP_IN_BED);
		CriteriaTriggers.SLEPT_IN_BED.trigger(player);
		if (!player.serverLevel().canSleepThroughNights()) player.displayClientMessage(Component.translatable("sleep.not_possible"), true);
		player.serverLevel().updateSleepingPlayerList();
		return Either.right(Unit.INSTANCE);
	}

	private static boolean isChestplate(ItemStack stack) {
		return stack.getItem() instanceof ArmorItem armor && !(armor instanceof SleepingBagItem) && armor.getType() == ArmorItem.Type.CHESTPLATE;
	}

	private static void getOut(ServerPlayer player) {
		final ItemStack bag = player.getItemBySlot(EquipmentSlot.CHEST);
		if (!isSleepingBag(bag) || tryReturnToSlot(player, bag)) return;
		if (!player.getInventory().add(bag)) BlockUtils.dropItem(player.level(), player.getX(), player.getY(), player.getZ(), bag);
	}

	/** Volta para o slot de origem e devolve o peitoral que estava lá. */
	private static boolean tryReturnToSlot(ServerPlayer player, ItemStack bag) {
		final CompoundTag tag = bag.getOrCreateTag();
		final int slot = tag.contains(TAG_SLOT, Tag.TAG_ANY_NUMERIC)? tag.getInt(TAG_SLOT) : -1;
		tag.remove(TAG_SLOT);
		if (tag.isEmpty()) bag.setTag(null);
		if (slot < 0 || slot >= 9) {
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			return false;
		}
		final ItemStack current = player.getInventory().getItem(slot);
		if (isChestplate(current)) player.setItemSlot(EquipmentSlot.CHEST, current);
		else {
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			if (!current.isEmpty()) return false;
		}
		player.getInventory().setItem(slot, bag);
		return true;
	}

	public static boolean isSleepingBag(ItemStack stack) {
		return stack.getItem() instanceof SleepingBagItem;
	}

	public static boolean isWearing(LivingEntity entity) {
		return isSleepingBag(entity.getItemBySlot(EquipmentSlot.CHEST));
	}

	static void onBedCheck(SleepingLocationCheckEvent evt) {
		if (isWearing(evt.getEntity())) evt.setResult(Event.Result.ALLOW);
	}
}
