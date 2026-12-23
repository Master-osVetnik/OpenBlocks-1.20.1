package openblocks.building;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** Cliente → servidor: botão apertado em um guia. */
public record GuideCommandPacket(BlockPos pos, String command) {
	private static final int MAX_LENGTH = 32;

	void write(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		buf.writeUtf(command, MAX_LENGTH);
	}

	static GuideCommandPacket read(FriendlyByteBuf buf) {
		return new GuideCommandPacket(buf.readBlockPos(), buf.readUtf(MAX_LENGTH));
	}

	void handle(ServerPlayer player) {
		if (player.isSpectator() || !player.level().isLoaded(pos) || !player.level().mayInteract(player, pos)) return;
		if (player.level().getBlockEntity(pos) instanceof GuideBlockEntity guide && guide.isUsableBy(player)) guide.onCommand(player, command);
	}
}
