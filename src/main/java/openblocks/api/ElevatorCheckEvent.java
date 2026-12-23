package openblocks.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import openblocks.api.IElevatorBlock.PlayerRotation;

/** Permite que outros mods transformem um bloco em elevador (ou o contrário). */
public class ElevatorCheckEvent extends BlockEvent {
	private final Player player;
	private DyeColor color;
	private PlayerRotation rotation = PlayerRotation.NONE;

	public ElevatorCheckEvent(Level level, BlockPos pos, BlockState state, Player player) {
		super(level, pos, state);
		this.player = player;
	}

	public Player getPlayer() {
		return player;
	}

	public DyeColor getColor() {
		return color;
	}

	public boolean isElevator() {
		return color != null;
	}

	public void setColor(DyeColor color) {
		this.color = color;
	}

	public PlayerRotation getRotation() {
		return rotation;
	}

	public void setRotation(PlayerRotation rotation) {
		this.rotation = rotation;
	}
}
