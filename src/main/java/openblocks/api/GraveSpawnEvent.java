package openblocks.api;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/** Disparado ao posicionar o túmulo. Cancelar (ou deixar a posição nula) faz os itens caírem no chão. */
@Cancelable
public class GraveSpawnEvent extends PlayerEvent {
	public final List<ItemEntity> loot;
	public Component clickText;
	public String gravestoneText;
	public BlockPos location;

	public GraveSpawnEvent(Player player, BlockPos location, List<ItemEntity> loot, String gravestoneText, Component clickText) {
		super(player);
		this.loot = loot;
		this.location = location;
		this.gravestoneText = gravestoneText;
		this.clickText = clickText;
	}
}
