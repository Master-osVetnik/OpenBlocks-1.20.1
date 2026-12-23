package openblocks.network;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import openblocks.OBRegistry;

public final class OBNetwork {
	private OBNetwork() {}

	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(OBRegistry.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);
	private static int nextId;

	public static void init() {
		toServer(MenuActionPacket.class, MenuActionPacket::write, MenuActionPacket::new, MenuActionPacket::handle);
	}

	/** Pacote cliente → servidor; o tratamento roda na thread do servidor. */
	public static <T> void toServer(Class<T> cls, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, ServerPlayer> handler) {
		CHANNEL.registerMessage(nextId++, cls, encoder, decoder, (msg, ctx) -> {
			final NetworkEvent.Context c = ctx.get();
			c.enqueueWork(() -> {
				if (c.getSender() != null) handler.accept(msg, c.getSender());
			});
			c.setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_SERVER));
	}

	/** Pacote servidor → cliente; "handler" não pode referenciar classes de cliente em sua assinatura (use Supplier duplo). */
	public static <T> void toClient(Class<T> cls, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, Supplier<java.util.function.Consumer<T>> handler) {
		CHANNEL.registerMessage(nextId++, cls, encoder, decoder, (msg, ctx) -> {
			final NetworkEvent.Context c = ctx.get();
			c.enqueueWork(() -> handler.get().accept(msg));
			c.setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
	}

	public static void sendToServer(Object msg) {
		CHANNEL.sendToServer(msg);
	}

	public static void sendTo(ServerPlayer player, Object msg) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
	}

	public static void sendToTracking(Entity entity, Object msg) {
		CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), msg);
	}
}
