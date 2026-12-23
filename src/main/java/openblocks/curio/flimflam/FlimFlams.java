package openblocks.curio.flimflam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import openblocks.OBSounds;
import openblocks.core.BlockUtils;

/** Os efeitos, um método para cada. */
final class FlimFlams {
	private FlimFlams() {}

	private static final Random RANDOM = new Random();

	private static <T> T pick(List<T> list) {
		return list.get(RANDOM.nextInt(list.size()));
	}

	private static <T extends Mob> List<T> around(ServerPlayer target, Class<T> cls, double range) {
		return new ArrayList<>(target.level().getEntitiesOfClass(cls, target.getBoundingBox().inflate(range)));
	}

	static boolean inventoryShuffle(ServerPlayer target) {
		if (target.containerMenu != target.inventoryMenu) return false;
		Collections.shuffle(target.getInventory().items);
		return true;
	}

	private static final List<Item> USELESS = List.of(
			Items.DIAMOND_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_PICKAXE, Items.STONE_PICKAXE, Items.WOODEN_PICKAXE,
			Items.DIAMOND_SHOVEL, Items.GOLDEN_SHOVEL, Items.IRON_SHOVEL, Items.STONE_SHOVEL, Items.WOODEN_SHOVEL,
			Items.DIAMOND_AXE, Items.GOLDEN_AXE, Items.IRON_AXE, Items.STONE_AXE, Items.WOODEN_AXE,
			Items.DIAMOND_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.IRON_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.LEATHER_LEGGINGS,
			Items.DIAMOND_BOOTS, Items.GOLDEN_BOOTS, Items.IRON_BOOTS, Items.CHAINMAIL_BOOTS, Items.LEATHER_BOOTS,
			Items.DIAMOND_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.IRON_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.LEATHER_CHESTPLATE,
			Items.DIAMOND_HELMET, Items.GOLDEN_HELMET, Items.IRON_HELMET, Items.CHAINMAIL_HELMET, Items.LEATHER_HELMET);

	/** Ferramenta encantada, a um uso de quebrar. */
	static boolean uselessTool(ServerPlayer target) {
		final ItemStack tool = new ItemStack(pick(USELESS));
		final List<EnchantmentInstance> options = EnchantmentHelper.getAvailableEnchantmentResults(30, tool, true);
		if (options.isEmpty()) return false;
		final EnchantmentInstance chosen = pick(options);
		tool.enchant(chosen.enchantment, RANDOM.nextInt(chosen.level) + 1);
		tool.setDamageValue(tool.getMaxDamage());
		BlockUtils.dropItem(target.level(), target.getX(), target.getY(), target.getZ(), tool);
		return true;
	}

	static boolean bane(ServerPlayer target) {
		for (ItemStack stack : target.getInventory().items)
			if (!stack.isEmpty() && stack.getMaxStackSize() == 1 && !stack.isEnchantable() && !stack.isEnchanted()) {
				stack.enchant(Enchantments.BANE_OF_ARTHROPODS, 5);
				return true;
			}
		return false;
	}

	static boolean rename(ServerPlayer target) {
		final List<Mob> mobs = around(target, Mob.class, 20);
		Collections.shuffle(mobs);
		for (Mob mob : mobs)
			if (!mob.hasCustomName()) {
				final String name = LoreGenerator.generateName();
				mob.setCustomName(Component.literal(name.length() <= 64? name : name.substring(0, 61) + "..."));
				return true;
			}
		return false;
	}

	private static final List<String> SQUID_NAMES = List.of("Fancy Hat", "Hello there!", "Look at my hat!", "My hat is amazing!", "Ceci n'est pas une pipe", "???");

	static boolean squid(ServerPlayer target) {
		if (target.isVehicle()) return false;
		final Squid squid = EntityType.SQUID.create(target.level());
		if (squid == null) return false;
		squid.moveTo(target.getX(), target.getBoundingBox().minY, target.getZ(), 0, 0);
		squid.setCustomName(Component.literal(pick(SQUID_NAMES)));
		return target.level().addFreshEntity(squid);
	}

	static boolean sheepDye(ServerPlayer target) {
		final List<Sheep> sheep = around(target, Sheep.class, 20);
		if (sheep.isEmpty()) return false;
		pick(sheep).setColor(pick(List.of(DyeColor.values())));
		return true;
	}

	static boolean invisibleMobs(ServerPlayer target) {
		final List<Mob> mobs = around(target, Mob.class, 20);
		for (Mob mob : mobs)
			if (RANDOM.nextFloat() < 0.3) mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10 * 60 * 20, 1));
		return !mobs.isEmpty();
	}

	private static final List<Supplier<SoundEvent>> SOUNDS = List.of(
			OBSounds.MISC_MOSQUITO, OBSounds.MISC_ALARM_CLOCK, OBSounds.MISC_VIBRATE, OBSounds.PLAYER_WHOOPS,
			() -> SoundEvents.TNT_PRIMED, () -> SoundEvents.GENERIC_EXPLODE, () -> SoundEvents.ELDER_GUARDIAN_CURSE, () -> SoundEvents.BLAZE_SHOOT,
			() -> SoundEvents.ENDERMAN_STARE, () -> SoundEvents.GHAST_SCREAM, () -> SoundEvents.GHAST_SHOOT, () -> SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, () -> SoundEvents.CREEPER_PRIMED);

	/** Só a vítima ouve. */
	static boolean sound(ServerPlayer target) {
		target.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(pick(SOUNDS).get()), SoundSource.MASTER, target.getX(), target.getY(), target.getZ(), 1, 1, RANDOM.nextLong()));
		return true;
	}

	static boolean snowballs(ServerPlayer target) {
		for (int i = 0; i < 200; i++) {
			final Snowball snowball = new Snowball(target.level(), target.getX(), target.getY() + 4, target.getZ());
			snowball.setDeltaMovement(RANDOM.nextGaussian() * 0.05, 1, RANDOM.nextGaussian() * 0.05);
			target.level().addFreshEntity(snowball);
		}
		return true;
	}

	static boolean teleport(ServerPlayer target) {
		final ThrownEnderpearl pearl = new ThrownEnderpearl(target.level(), target);
		pearl.setPos(target.getX(), target.getY() + 1, target.getZ());
		pearl.setDeltaMovement(RANDOM.nextGaussian(), 0.5, RANDOM.nextGaussian());
		return target.level().addFreshEntity(pearl);
	}

	static boolean mount(ServerPlayer target) {
		final List<Mob> mobs = around(target, Mob.class, 40);
		mobs.removeIf(e -> e instanceof Creeper || e instanceof Squid);
		return !mobs.isEmpty() && target.startRiding(pick(mobs));
	}

	/** Caixa de terra com uma tocha dentro. */
	static boolean encase(ServerPlayer target) {
		final Level level = target.level();
		final BlockPos feet = new BlockPos(Mth.floor(target.getX()), Mth.floor(target.getBoundingBox().minY) - 1, Mth.floor(target.getZ()));
		for (int y = 0; y <= 3; y++)
			for (int x = -1; x <= 1; x++)
				for (int z = -1; z <= 1; z++) {
					final boolean gap = y < 3 && x == 0 && z == 0;
					final BlockPos pos = feet.offset(x, y, z);
					if (!gap && level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
				}
		final BlockPos torch = feet.above(2);
		if (level.isEmptyBlock(torch)) {
			// sem chão embaixo, a tocha antiga se prendia à parede
			if (Blocks.TORCH.defaultBlockState().canSurvive(level, torch)) level.setBlockAndUpdate(torch, Blocks.TORCH.defaultBlockState());
			else for (Direction dir : Direction.Plane.HORIZONTAL) {
				final var wall = Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, dir);
				if (!wall.canSurvive(level, torch)) continue;
				level.setBlockAndUpdate(torch, wall);
				break;
			}
		}
		return true;
	}

	/** Creepers carregados que explodem sem força nenhuma. */
	static boolean creepers(ServerPlayer target) {
		for (int i = 0; i < 15; i++) {
			final Creeper creeper = EntityType.CREEPER.create(target.level());
			if (creeper == null) return false;
			final CompoundTag tag = new CompoundTag();
			creeper.addAdditionalSaveData(tag);
			tag.putByte("ExplosionRadius", (byte)0);
			tag.putBoolean("powered", true);
			creeper.readAdditionalSaveData(tag);
			creeper.moveTo(target.getX() + 20 * (RANDOM.nextFloat() - 0.5), target.getY() + 5 * (1 + RANDOM.nextFloat()), target.getZ() + 20 * (RANDOM.nextFloat() - 0.5), 0, 0);
			target.level().addFreshEntity(creeper);
		}
		return true;
	}

	static boolean disarm(ServerPlayer target) {
		boolean dropped = false;
		for (int i = 0; i < 4; i++)
			dropped |= tryDrop(target, 36 + i);
		dropped |= tryDrop(target, target.getInventory().selected);
		return dropped;
	}

	private static boolean tryDrop(ServerPlayer target, int slot) {
		if (target.getInventory().getItem(slot).isEmpty() || RANDOM.nextFloat() > 0.5F) return false;
		target.drop(target.getInventory().removeItem(slot, 1), true);
		return true;
	}

	private record EffectRange(MobEffect effect, int levelMin, int levelMax, int secondsMin, int secondsMax) {}

	private static final List<EffectRange> EFFECTS = List.of(
			new EffectRange(MobEffects.BLINDNESS, 1, 1, 15, 60),
			new EffectRange(MobEffects.CONFUSION, 1, 1, 15, 60),
			new EffectRange(MobEffects.DIG_SLOWDOWN, 50, 100, 15, 60),
			new EffectRange(MobEffects.JUMP, 30, 50, 5, 15),
			new EffectRange(MobEffects.MOVEMENT_SPEED, 50, 100, 5, 15),
			new EffectRange(MobEffects.MOVEMENT_SLOWDOWN, 4, 7, 5, 15),
			new EffectRange(MobEffects.LEVITATION, 1, 1, 5, 15));

	static boolean effect(ServerPlayer target) {
		final List<EffectRange> effects = new ArrayList<>(EFFECTS);
		Collections.shuffle(effects);
		for (EffectRange e : effects.subList(0, 2))
			target.addEffect(new MobEffectInstance(e.effect, Mth.nextInt(target.getRandom(), e.secondsMin * 20, e.secondsMax * 20), Mth.nextInt(target.getRandom(), e.levelMin, e.levelMax)));
		return true;
	}

	/** Ilhota de gelo no céu. */
	static boolean skyblock(ServerPlayer target) {
		final ServerLevel level = target.serverLevel();
		if (level.dimension() == Level.NETHER || level.dimensionType().ultraWarm()) return false;
		final BlockPos center = BlockPos.containing(target.getX(), Math.min(target.getY() + 150, level.getMaxBuildHeight() - 6), target.getZ());
		final List<BlockPos> blocks = List.of(center.below(), center.east(), center.north(), center.south(), center.west());
		for (BlockPos pos : blocks)
			if (!level.isEmptyBlock(pos)) return false;
		for (BlockPos pos : blocks)
			level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
		target.teleportTo(center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
		return true;
	}
}
