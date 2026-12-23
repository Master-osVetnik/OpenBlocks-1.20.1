package openblocks.curio.trophy;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** O que cada troféu faz ao ser clicado; o resultado é o tempo de espera em ticks. */
final class TrophyBehaviors {
	private TrophyBehaviors() {}

	@FunctionalInterface
	interface Behavior {
		int activate(Level level, BlockPos pos, ServerPlayer player);
	}

	static final Behavior NONE = (level, pos, player) -> 0;

	static Behavior drop(int cooldown, Item item) {
		return drop(cooldown, item, null);
	}

	static Behavior drop(int cooldown, Item item, SoundEvent sound) {
		return (level, pos, player) -> {
			if (sound != null) level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1, (level.random.nextFloat() - level.random.nextFloat()) * 0.2F + 1);
			player.spawnAtLocation(new ItemStack(item), 0);
			return cooldown;
		};
	}

	static final Behavior BLAZE = (level, pos, player) -> {
		player.setSecondsOnFire(4);
		return 0;
	};

	static final Behavior CAVE_SPIDER = (level, pos, player) -> {
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 3));
		return 0;
	};

	static final Behavior CREEPER = (level, pos, player) -> {
		level.explode(player, pos.getX(), pos.getY(), pos.getZ(), 2, Level.ExplosionInteraction.NONE);
		return 0;
	};

	static final Behavior ENDERMAN = (level, pos, player) -> {
		final ThrownEnderpearl pearl = new ThrownEnderpearl(level, player);
		pearl.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		pearl.setDeltaMovement(level.random.nextGaussian(), 1, level.random.nextGaussian());
		level.addFreshEntity(pearl);
		return 10;
	};

	/** Animação do totem da imortalidade. */
	static final Behavior EVOKER = (level, pos, player) -> {
		player.connection.send(new ClientboundEntityEventPacket(player, (byte)35));
		return 100;
	};

	static final Behavior GUARDIAN = (level, pos, player) -> {
		player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.GUARDIAN_ELDER_EFFECT, 1));
		return 100;
	};

	static final Behavior LLAMA = (level, pos, player) -> {
		final LlamaSpit spit = EntityType.LLAMA_SPIT.create(level);
		if (spit == null) return 0;
		spit.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
		final double dx = player.getX() - spit.getX();
		final double dy = player.getBoundingBox().minY + player.getBbHeight() / 3 - spit.getY();
		final double dz = player.getZ() - spit.getZ();
		spit.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.5F, 10);
		level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LLAMA_SPIT, SoundSource.NEUTRAL, 1, 1 + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
		level.addFreshEntity(spit);
		return 0;
	};

	static final Behavior MOOSHROOM = (level, pos, player) -> {
		around(level, pos, random -> Blocks.BROWN_MUSHROOM.defaultBlockState());
		return 100;
	};

	static final Behavior SNOWMAN = (level, pos, player) -> {
		around(level, pos, random -> Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + random.nextInt(8)));
		return 10;
	};

	private static void around(Level level, BlockPos base, java.util.function.Function<RandomSource, BlockState> block) {
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++) {
				final BlockPos pos = base.offset(x, 0, z);
				final BlockState state = block.apply(level.random);
				if (level.isEmptyBlock(pos) && state.canSurvive(level, pos)) level.setBlockAndUpdate(pos, state);
			}
	}

	static final Behavior SHULKER = (level, pos, player) -> {
		player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
		return 100;
	};

	static final Behavior SKELETON = (level, pos, player) -> {
		final Arrow arrow = new Arrow(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
		arrow.setBaseDamage(0.1);
		arrow.shoot(level.random.nextInt(10) - 5, 40, level.random.nextInt(10) - 5, 1, 6);
		level.playSound(null, player.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1, 1 / (level.random.nextFloat() * 0.4F + 1.2F) + 0.5F);
		level.addFreshEntity(arrow);
		return 0;
	};

	static final Behavior SQUID = (level, pos, player) -> {
		final BlockPos above = pos.above();
		if (level.dimensionType().ultraWarm()) level.playSound(null, above, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
		else if (level.isEmptyBlock(above)) level.setBlockAndUpdate(above, Blocks.WATER.defaultBlockState());
		return 10;
	};

	static final Behavior WITCH = (level, pos, player) -> {
		player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 1));
		player.sendSystemMessage(Component.translatable("openblocks.misc.get_witched"));
		return 0;
	};
}
