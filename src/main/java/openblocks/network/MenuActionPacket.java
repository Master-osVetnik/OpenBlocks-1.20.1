package openblocks.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import openblocks.core.OBMenu;

/** Ação feita na tela de uma máquina; só vale para o menu aberto pelo jogador no momento. */
public record MenuActionPacket(int containerId, int action, CompoundTag data) {
	public MenuActionPacket(FriendlyByteBuf buf) {
		this(buf.readVarInt(), buf.readVarInt(), buf.readNbt());
	}

	public void write(FriendlyByteBuf buf) {
		buf.writeVarInt(containerId);
		buf.writeVarInt(action);
		buf.writeNbt(data);
	}

	public void handle(ServerPlayer player) {
		if (player.isSpectator() || !(player.containerMenu instanceof OBMenu<?> menu)) return;
		if (menu.containerId != containerId || !menu.stillValid(player)) return;
		menu.receiveAction(player, action, data == null? new CompoundTag() : data);
	}
}
