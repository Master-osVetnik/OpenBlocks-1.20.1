package openblocks.building;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import openblocks.Config;
import openblocks.core.BlockUtils;

public class InfoBookItem extends Item {
	private static final String GIVEN_MANUAL_TAG = "givenManual";
	/** Preenchido pelo cliente. */
	public static Runnable openScreen = () -> {};

	public InfoBookItem() {
		super(new Properties());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (level.isClientSide) openScreen.run();
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	/** Um livro para cada jogador na primeira entrada; a marca sobrevive à morte. */
	static void onEntityJoin(EntityJoinLevelEvent evt) {
		if (!Config.spamInfoBook || evt.getLevel().isClientSide || !(evt.getEntity() instanceof Player player)) return;
		final CompoundTag tag = BlockUtils.persistentTag(player, "OpenBlocks");
		if (tag.getBoolean(GIVEN_MANUAL_TAG)) return;
		tag.putBoolean(GIVEN_MANUAL_TAG, true);
		final ItemStack manual = new ItemStack(BuildingContent.INFO_BOOK.get());
		if (!player.getInventory().add(manual)) BlockUtils.dropItem(player.level(), player.getX(), player.getY(), player.getZ(), manual);
	}
}
