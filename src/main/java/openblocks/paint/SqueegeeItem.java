package openblocks.paint;

import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import openblocks.OBSounds;

public class SqueegeeItem extends Item {
	public SqueegeeItem() {
		super(new Item.Properties().stacksTo(1));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		final Level level = ctx.getLevel();
		if (!(level.getBlockEntity(ctx.getClickedPos()) instanceof CanvasBlockEntity canvas)) return InteractionResult.FAIL;
		if (level.isClientSide) return InteractionResult.SUCCESS;
		final Player player = ctx.getPlayer();
		if (player != null && player.isShiftKeyDown()) canvas.removePaint(Direction.values());
		else canvas.removePaint(ctx.getClickedFace());
		if (player != null) level.playSound(null, player.blockPosition(), OBSounds.ITEM_SQUEEGEE_ACTION.get(), SoundSource.PLAYERS, 1, 1);
		return InteractionResult.CONSUME;
	}
}
