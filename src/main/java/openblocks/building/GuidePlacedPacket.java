package openblocks.building;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Servidor → cliente: rastro de partículas do guia aprimorado até o bloco colocado. */
public record GuidePlacedPacket(BlockPos from, BlockPos to, BlockState state) {
	/** Preenchido pelo cliente. */
	public static Consumer<GuidePlacedPacket> handler = p -> {};

	void write(FriendlyByteBuf buf) {
		buf.writeBlockPos(from);
		buf.writeBlockPos(to);
		buf.writeVarInt(Block.getId(state));
	}

	static GuidePlacedPacket read(FriendlyByteBuf buf) {
		return new GuidePlacedPacket(buf.readBlockPos(), buf.readBlockPos(), Block.stateById(buf.readVarInt()));
	}
}
