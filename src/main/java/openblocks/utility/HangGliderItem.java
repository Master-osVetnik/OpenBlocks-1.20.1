package openblocks.utility;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HangGliderItem extends Item {
	private static final Map<Player, HangGliderEntity> SPAWNED = new MapMaker().weakKeys().weakValues().makeMap();

	public HangGliderItem() {
		super(new Properties());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide) {
			final HangGliderEntity glider = SPAWNED.get(player);
			if (glider == null || !glider.isFollowing(player)) {
				if (glider != null) glider.discard();
				final HangGliderEntity created = new HangGliderEntity(level, player, hand);
				created.moveTo(player.getX(), player.getY(), player.getZ(), player.getXRot(), player.getYRot());
				level.addFreshEntity(created);
				SPAWNED.put(player, created);
			} else if (glider.getHandHeld() == hand) {
				glider.discard();
				SPAWNED.remove(player);
			}
		}
		return InteractionResultHolder.success(player.getItemInHand(hand));
	}
}
