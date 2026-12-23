package openblocks.curio.grave;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import openblocks.OpenBlocks;
import openblocks.api.InventoryEvent.SubInventory;
import openblocks.core.BlockUtils;

/** /ob_inventory store|restore|spawn */
final class InventoryCommand {
	private InventoryCommand() {}

	private static final String MAIN = "main";
	private static final SuggestionProvider<CommandSourceStack> FILES = (ctx, b) -> SharedSuggestionProvider.suggest(PlayerInventoryStore.getDumps(ctx.getSource().getServer()), b);
	private static final SuggestionProvider<CommandSourceStack> SUBS = (ctx, b) -> {
		final List<String> names = new ArrayList<>(List.of(MAIN));
		try {
			final PlayerInventoryStore.Loaded loaded = PlayerInventoryStore.load(ctx.getSource().getServer(), StringArgumentType.getString(ctx, "file"));
			if (loaded != null) names.addAll(loaded.subs().keySet());
		} catch (Exception e) {
			// arquivo inválido: só não sugere
		}
		return SharedSuggestionProvider.suggest(names, b);
	};

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("ob_inventory").requires(s -> s.hasPermission(4))
				.then(Commands.literal("store").then(Commands.argument("player", EntityArgument.player()).executes(InventoryCommand::store)))
				.then(Commands.literal("restore").then(Commands.argument("player", EntityArgument.player())
						.then(Commands.argument("file", StringArgumentType.word()).suggests(FILES).executes(InventoryCommand::restore))))
				.then(Commands.literal("spawn").then(Commands.argument("file", StringArgumentType.word()).suggests(FILES)
						.executes(ctx -> spawn(ctx, MAIN, -1))
						.then(Commands.argument("inventory", StringArgumentType.string()).suggests(SUBS)
								.executes(ctx -> spawn(ctx, StringArgumentType.getString(ctx, "inventory"), -1))
								.then(Commands.argument("slot", IntegerArgumentType.integer(0))
										.executes(ctx -> spawn(ctx, StringArgumentType.getString(ctx, "inventory"), IntegerArgumentType.getInteger(ctx, "slot"))))))));
	}

	private static CommandSyntaxException error(String key, Object... args) {
		return new SimpleCommandExceptionType(Component.translatable("openblocks.misc." + key, args)).create();
	}

	private static int store(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		final ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		final String name = player.getGameProfile().getName();
		try {
			final File file = PlayerInventoryStore.storePlayerInventory(player, "command");
			ctx.getSource().sendSuccess(() -> Component.translatable("openblocks.misc.stored_inventory", file.getAbsolutePath()), false);
			return 1;
		} catch (Exception e) {
			OpenBlocks.LOG.warn("Failed to store inventory, player {}", name, e);
			throw error("cant_store", name);
		}
	}

	private static int restore(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		final ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		final String name = player.getGameProfile().getName();
		final String id = StringArgumentType.getString(ctx, "file");
		boolean success;
		try {
			success = PlayerInventoryStore.restore(player, id);
		} catch (Exception e) {
			OpenBlocks.LOG.warn("Failed to restore inventory, player {}, file {}", name, id, e);
			success = false;
		}
		if (!success) throw error("cant_restore_player", name);
		ctx.getSource().sendSuccess(() -> Component.translatable("openblocks.misc.restored_inventory", name), false);
		return 1;
	}

	private static int spawn(CommandContext<CommandSourceStack> ctx, String target, int slot) throws CommandSyntaxException {
		final CommandSourceStack source = ctx.getSource();
		final String id = StringArgumentType.getString(ctx, "file");
		PlayerInventoryStore.Loaded loaded = null;
		try {
			loaded = PlayerInventoryStore.load(source.getServer(), id);
		} catch (Exception e) {
			OpenBlocks.LOG.warn("Failed to restore inventory, file {}", id, e);
		}
		if (loaded == null) throw error("cant_restore_inventory");

		final List<ItemStack> items;
		if (target.equals(MAIN)) {
			if (loaded.main() == null) throw error("cant_restore_inventory");
			items = slot < 0? loaded.main() : List.of(slot < loaded.main().size()? loaded.main().get(slot) : ItemStack.EMPTY);
		} else {
			final SubInventory sub = loaded.subs().get(target);
			if (sub == null) throw error("invalid_sub_inventory", target);
			items = slot < 0? List.copyOf(sub.asMap().values()) : List.of(sub.getItemStack(slot));
		}
		if (slot >= 0 && items.get(0).isEmpty()) throw error("empty_slot");
		int count = 0;
		for (ItemStack stack : items)
			if (!stack.isEmpty()) {
				BlockUtils.dropItem(source.getLevel(), BlockPos.containing(source.getPosition()), stack);
				count++;
			}
		return count;
	}
}
