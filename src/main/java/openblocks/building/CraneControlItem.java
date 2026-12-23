package openblocks.building;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import openblocks.Config;

/** Segurar o botão direito recolhe ou solta o cabo; o esquerdo liga e desliga o imã. */
public class CraneControlItem extends Item {
	private static final int DEBOUNCE = 5;
	private static final Map<LivingEntity, Long> LAST_CLICK = new MapMaker().weakKeys().makeMap();

	public CraneControlItem() {
		super(new Properties().stacksTo(1));
	}

	private static boolean hasClicked(LivingEntity entity) {
		final long now = entity.level().getGameTime();
		final Long last = LAST_CLICK.get(entity);
		if (last != null && now >= last && now - last <= DEBOUNCE) return false;
		LAST_CLICK.put(entity, now);
		return true;
	}

	@Override
	public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
		if (entity instanceof Player player && !player.level().isClientSide && !player.isSpectator() && hasClicked(player)) {
			final MagnetEntity magnet = CraneRegistry.getMagnet(player);
			if (magnet != null) magnet.toggle();
		}
		return true;
	}

	@Override
	public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
		return true;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final CraneRegistry.Data data = CraneRegistry.getData(player, false);
		if (data != null) data.isExtending = Config.craneShiftControl? player.isShiftKeyDown() : !data.isExtending;
		player.startUsingItem(hand);
		// CONSUME: um SUCCESS balançaria o braço, que é o comando do imã
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
		if (!level.isClientSide && CraneBackpackItem.isWearing(entity)) CraneRegistry.getData(entity, true).updateLength();
	}

	@Override
	public int getUseDuration(ItemStack stack) {
		return 72000;
	}

	/** Propriedade de modelo: 0 parado, 1 descendo, 2 subindo. */
	public static float liftState(ItemStack stack, LivingEntity entity) {
		if (entity == null || !CraneBackpackItem.isWearing(entity) || entity.getUseItem() != stack) return 0;
		final CraneRegistry.Data data = CraneRegistry.getData(entity, false);
		return data == null? 0 : data.isExtending? 1 : 2;
	}

	/** Propriedade de modelo: 0 parado, 1 sobre um alvo, 2 carregando. */
	public static float magnetState(LivingEntity entity) {
		if (entity == null || !CraneBackpackItem.isWearing(entity)) return 0;
		final MagnetEntity magnet = CraneRegistry.getMagnet(entity);
		return magnet == null? 0 : magnet.isLocked()? 2 : magnet.isAboveTarget()? 1 : 0;
	}
}
