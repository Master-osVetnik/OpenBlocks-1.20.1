package openblocks.curio;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import openblocks.Config;
import openblocks.OBSounds;

/** Quem come argila acaba produzindo tijolos (só com soSerious=false). */
public final class BrickManager {
	private BrickManager() {}

	private static final String TAG = "openblocks:bowels";

	/** Pedido da tecla "ser estúpido". */
	public record BooPacket() {
		public BooPacket(FriendlyByteBuf buf) {
			this();
		}

		public void write(FriendlyByteBuf buf) {}

		public void handle(ServerPlayer player) {
			if (!Config.soSerious && player.isAlive() && !player.isSpectator()) boo(player);
		}
	}

	public static int getBricks(Player player) {
		return player.getPersistentData().getInt(TAG);
	}

	private static void setBricks(Player player, int count) {
		player.getPersistentData().putInt(TAG, count);
	}

	public static void boo(ServerPlayer player) {
		player.level().playSound(null, player.blockPosition(), OBSounds.PLAYER_WHOOPS.get(), SoundSource.PLAYERS, 1, 1);
		if (!player.isCreative()) {
			final int bricks = getBricks(player);
			if (bricks <= 0) return;
			setBricks(player, bricks - 1);
		}
		final ItemEntity drop = createBrick(player);
		drop.setDefaultPickUpDelay();
		player.level().addFreshEntity(drop);
		Triggers.BRICK_DROPPED.trigger(player);
		player.awardStat(CurioContent.BRICK_STAT.get());
	}

	static void onDrops(LivingDropsEvent evt) {
		if (Config.soSerious || !(evt.getEntity() instanceof ServerPlayer player)) return;
		for (int i = Math.min(getBricks(player), 16); i > 0; i--)
			evt.getDrops().add(createBrick(player));
	}

	private static ItemEntity createBrick(Entity dropper) {
		final ItemEntity drop = new ItemEntity(dropper.level(), dropper.getX(), dropper.getY(), dropper.getZ(), new ItemStack(Items.BRICK));
		final double rotation = Math.toRadians(dropper.getYRot()) - Math.PI / 2;
		final double dx = Math.cos(rotation), dz = Math.sin(rotation);
		drop.move(MoverType.SELF, new Vec3(0.75 * dx, 0.5, 0.75 * dz));
		drop.setDeltaMovement(0.5 * dx, 0.2, 0.5 * dz);
		return drop;
	}

	public static class TastyClayItem extends Item {
		public TastyClayItem() {
			super(new Properties().food(new FoodProperties.Builder().nutrition(1).saturationMod(0.1F).alwaysEat().build()));
		}

		@Override
		public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
			if (!Config.soSerious && entity instanceof ServerPlayer player) setBricks(player, getBricks(player) + 1);
			return super.finishUsingItem(stack, level, entity);
		}
	}
}
