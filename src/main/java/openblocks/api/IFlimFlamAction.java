package openblocks.api;

import net.minecraft.server.level.ServerPlayer;

@FunctionalInterface
public interface IFlimFlamAction {
	/** Devolve falso se não deu para aplicar; outro efeito é tentado no lugar. */
	boolean execute(ServerPlayer target);
}
