package openblocks.core;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

public final class BlockUtils {
	private BlockUtils() {}

	private static final GameProfile FAKE_PROFILE = new GameProfile(UUID.nameUUIDFromBytes("openblocks:fake".getBytes(StandardCharsets.UTF_8)), "[OpenBlocks]");

	/** Face do vizinho em "side" é sólida (isNeighborBlockSolid do original). */
	public static boolean isNeighborSolid(BlockGetter level, BlockPos pos, Direction side) {
		final BlockPos n = pos.relative(side);
		return level.getBlockState(n).isFaceSturdy(level, n, side.getOpposite());
	}

	/** Orientação 3D a partir de quem coloca o bloco (regra dos pistões antigos). */
	public static Direction get3dOrientation(LivingEntity entity, BlockPos pos) {
		if (Math.abs((float)entity.getX() - pos.getX()) < 2.0F && Math.abs((float)entity.getZ() - pos.getZ()) < 2.0F) {
			final double eyes = entity.getEyeY();
			if (eyes - pos.getY() > 2.0D) return Direction.DOWN;
			if (pos.getY() - eyes > 0.0D) return Direction.UP;
		}
		return entity.getDirection();
	}

	public static ItemEntity dropItem(Level level, BlockPos pos, ItemStack stack) {
		return dropItem(level, pos.getX(), pos.getY(), pos.getZ(), stack);
	}

	public static ItemEntity dropItem(Level level, double x, double y, double z, ItemStack stack) {
		final float f = 0.7F;
		final float d0 = level.random.nextFloat() * f + (1.0F - f) * 0.5F;
		final float d1 = level.random.nextFloat() * f + (1.0F - f) * 0.5F;
		final float d2 = level.random.nextFloat() * f + (1.0F - f) * 0.5F;
		final ItemEntity entity = new ItemEntity(level, x + d0, y + d1, z + d2, stack.copy());
		entity.setDefaultPickUpDelay();
		level.addFreshEntity(entity);
		return entity;
	}

	/** Caixa única que envolve a forma de colisão, ou null se não houver colisão. */
	public static AABB collisionBox(Level level, BlockPos pos) {
		final VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return shape.isEmpty()? null : shape.bounds();
	}

	/** Bloco líquido "puro" (equivalente ao Material.isLiquid de antes; blocos encharcados não contam). */
	public static boolean isLiquid(BlockState state) {
		return state.getBlock() instanceof LiquidBlock || state.liquid();
	}

	public static FakePlayer fakePlayer(ServerLevel level) {
		return FakePlayerFactory.get(level, FAKE_PROFILE);
	}

	/** Executa uma ação com o jogador falso e garante que o inventário dele termine vazio. */
	public static <T> T withFakePlayer(ServerLevel level, Function<FakePlayer, T> action) {
		final FakePlayer player = fakePlayer(level);
		player.getInventory().clearContent();
		// o jogador falso herda o modo padrão do mundo; no criativo ele usaria itens sem gastar
		player.getAbilities().instabuild = false;
		player.getAbilities().mayBuild = true;
		try {
			return action.apply(player);
		} finally {
			player.getInventory().clearContent();
		}
	}

	/** Dados persistentes do mod no jogador, mantidos após a morte. */
	public static CompoundTag persistentTag(net.minecraft.world.entity.player.Player player, String name) {
		final CompoundTag data = player.getPersistentData();
		if (!data.contains(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)) data.put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, new CompoundTag());
		final CompoundTag persisted = data.getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
		if (!persisted.contains(name)) persisted.put(name, new CompoundTag());
		return persisted.getCompound(name);
	}
}
