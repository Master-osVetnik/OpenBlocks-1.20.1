package openblocks.curio.flimflam;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import openblocks.api.FlimFlam;

/** /flimflam &lt;jogador&gt; [efeito] e /luck &lt;jogador&gt; [quantidade] */
public final class FlimFlamCommands {
	private FlimFlamCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("flimflam").requires(s -> s.hasPermission(4))
				.then(Commands.argument("player", EntityArgument.player())
						.executes(ctx -> flimFlam(ctx, null))
						.then(Commands.argument("effect", StringArgumentType.word())
								.suggests((ctx, b) -> SharedSuggestionProvider.suggest(FlimFlamHandler.all().stream().map(f -> f.name), b))
								.executes(ctx -> flimFlam(ctx, StringArgumentType.getString(ctx, "effect"))))));
		dispatcher.register(Commands.literal("luck").requires(s -> s.hasPermission(4))
				.then(Commands.argument("player", EntityArgument.player())
						.executes(ctx -> {
							final ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
							final int luck = FlimFlamHandler.getLuck(player);
							respond(ctx, "luck_current", player, luck);
							return luck;
						})
						.then(Commands.argument("amount", IntegerArgumentType.integer()).executes(ctx -> {
							final ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
							final int luck = FlimFlamHandler.modifyLuck(player, IntegerArgumentType.getInteger(ctx, "amount"));
							respond(ctx, "luck_added", player, luck);
							return luck;
						}))));
	}

	private static void respond(CommandContext<CommandSourceStack> ctx, String key, ServerPlayer player, Object value) {
		ctx.getSource().sendSuccess(() -> Component.translatable("openblocks.misc.command." + key, player.getGameProfile().getName(), value), false);
	}

	private static CommandSyntaxException error(String key) {
		return new SimpleCommandExceptionType(Component.translatable("openblocks.misc.command." + key)).create();
	}

	private static int flimFlam(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
		final ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		final List<FlimFlam> all = List.copyOf(FlimFlamHandler.all());
		final FlimFlam effect = name == null? all.get(player.getRandom().nextInt(all.size())) : FlimFlamHandler.byName(name);
		if (effect == null) throw error("no_flim_flam");
		if (!effect.action.execute(player)) throw error("flim_flam_failed");
		respond(ctx, "flim_flam_source", player, effect.name);
		if (ctx.getSource().getEntity() != player) player.sendSystemMessage(Component.translatable("openblocks.misc.command.flim_flam_target"));
		return 1;
	}
}
