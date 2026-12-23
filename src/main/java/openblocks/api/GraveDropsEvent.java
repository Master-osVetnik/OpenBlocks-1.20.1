package openblocks.api;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Disparado antes de criar o túmulo: decide o destino de cada item. Cancelar deixa os itens caírem normalmente. */
@Cancelable
public class GraveDropsEvent extends Event {
	public enum Action {
		STORE,
		DELETE,
		DROP
	}

	public record ItemAction(ItemEntity item, Action action) {}

	public final Player player;

	/** Pode ser modificada livremente. */
	public final List<ItemAction> drops = new ArrayList<>();

	public GraveDropsEvent(Player player) {
		this.player = player;
	}

	public void addItem(ItemEntity item) {
		addItem(item, Action.STORE);
	}

	public void addItem(ItemEntity item, Action action) {
		drops.add(new ItemAction(java.util.Objects.requireNonNull(item), java.util.Objects.requireNonNull(action)));
	}
}
