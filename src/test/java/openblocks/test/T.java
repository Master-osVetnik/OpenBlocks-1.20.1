package openblocks.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Atalhos para os GameTests. */
public final class T {
	private T() {}

	public static final String EMPTY = "vazio";

	public static void check(boolean condition, String message) {
		if (!condition) throw new GameTestAssertException(message);
	}

	public static void equal(Object expected, Object actual, String what) {
		if (!expected.equals(actual)) throw new GameTestAssertException(what + ": esperado " + expected + ", veio " + actual);
	}

	/** Jogador de sobrevivência de verdade (na lista do servidor, com conexão falsa). Remova com {@link #leave}. */
	public static ServerPlayer player(GameTestHelper h, Vec3 relative) {
		final UUID id = UUID.randomUUID();
		final ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(id, "t" + id.toString().substring(0, 8)));
		final Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player);
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		final Vec3 pos = h.absoluteVec(relative);
		player.connection.teleport(pos.x, pos.y, pos.z, 0, 0);
		player.setOnGround(true);
		return player;
	}

	public static ServerPlayer player(GameTestHelper h, BlockPos relative) {
		return player(h, Vec3.atBottomCenterOf(relative));
	}

	public static void leave(ServerPlayer player) {
		player.server.getPlayerList().remove(player);
	}

	/** Usa o item na face do bloco (posição relativa), como o clique direito faria. */
	public static InteractionResult useOn(GameTestHelper h, ServerPlayer player, ItemStack stack, BlockPos relative, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		final BlockPos pos = h.absolutePos(relative);
		final BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)), face, pos, false);
		return player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
	}

	public static int count(ServerPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	/** Itens no chão dentro da área do teste. */
	public static int dropped(GameTestHelper h, Item item) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	public static AABB area(GameTestHelper h) {
		return new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(9, 14, 9))).inflate(1);
	}

	@SuppressWarnings("unchecked")
	public static <B extends BlockEntity> B be(GameTestHelper h, BlockPos relative) {
		final BlockEntity be = h.getLevel().getBlockEntity(h.absolutePos(relative));
		if (be == null) throw new GameTestAssertException("sem BlockEntity em " + relative);
		return (B)be;
	}

	/** Salva e recarrega o BlockEntity em um novo objeto, como ao sair e voltar para o mundo. */
	@SuppressWarnings("unchecked")
	public static <B extends BlockEntity> B reload(B be) {
		return (B)BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(), be.saveWithFullMetadata());
	}
}
