package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import openblocks.core.OBBlockEntity;

/** Cura e alimenta quem estiver em cima. */
public class HealBlockEntity extends OBBlockEntity {
	public HealBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.HEAL_BE.get(), pos, state);
	}

	@Override
	public void tick() {
		if (level.isClientSide || level.getGameTime() % 20 != 0) return;
		for (Player player : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).expandTowards(0, 1, 0))) {
			if (player.getAbilities().instabuild) continue;
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1, 10));
			player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 1));
		}
	}
}
