package openblocks.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBTank;
import openblocks.core.XpUtils;

/** Ralo que transforma a experiência de orbes e jogadores em líquido no bloco de baixo. */
public class XpDrainBlockEntity extends OBBlockEntity {
	public XpDrainBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.XP_DRAIN_BE.get(), pos, state);
	}

	@Override
	public void tick() {
		if (level.isClientSide) return;
		final AABB block = new AABB(worldPosition);
		final List<ExperienceOrb> orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(block.minX, block.minY, block.minZ, block.maxX, block.minY + 0.3, block.maxZ));
		final List<Player> players = level.getEntitiesOfClass(Player.class, block, p -> !p.isSpectator());
		if (orbs.isEmpty() && players.isEmpty()) return;
		final IFluidHandler tank = OBTank.handlerAt(level, worldPosition.below(), Direction.UP);
		if (tank == null) return;
		for (ExperienceOrb orb : orbs)
			consumeOrb(tank, orb);
		for (Player player : players)
			drainPlayer(tank, player);
	}

	/** Pontos que o tanque aceita receber por inteiro. */
	private static int acceptedXp(IFluidHandler tank, int xp) {
		final FluidXpUtils.Converter converter = FluidXpUtils.xpJuice();
		final int accepted = converter.fluidToXp(tank.fill(FluidXpUtils.xpStack(converter.xpToFluid(xp)), FluidAction.SIMULATE));
		return accepted > 0 && tank.fill(FluidXpUtils.xpStack(converter.xpToFluid(accepted)), FluidAction.SIMULATE) == converter.xpToFluid(accepted)? accepted : 0;
	}

	private static void fill(IFluidHandler tank, int xp) {
		tank.fill(FluidXpUtils.xpStack(FluidXpUtils.xpJuice().xpToFluid(xp)), FluidAction.EXECUTE);
	}

	private void drainPlayer(IFluidHandler tank, Player player) {
		final int xp = acceptedXp(tank, Math.min(4, XpUtils.getPlayerXP(player)));
		if (xp <= 0) return;
		fill(tank, xp);
		if (level.getGameTime() % 4 == 0) level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.1f, 0.5f * ((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1.8f));
		XpUtils.addPlayerXP(player, -xp);
	}

	private void consumeOrb(IFluidHandler tank, ExperienceOrb orb) {
		// orbes fundidos: uma unidade por vez, como se ainda fossem separados
		while (!orb.isRemoved()) {
			final int value = orb.getValue();
			if (value > 0 && acceptedXp(tank, value) < value) return;
			final int taken = XpOrbs.takeWhole(orb, value);
			if (taken > 0) fill(tank, taken);
		}
	}
}
