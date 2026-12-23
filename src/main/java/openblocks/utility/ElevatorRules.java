package openblocks.utility;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.api.ElevatorCheckEvent;
import openblocks.core.ColorMeta;

/** Regras do config para blocos entre elevadores e blocos que contam como elevador. */
final class ElevatorRules {
	private ElevatorRules() {}

	enum Action {
		IGNORE,
		ABORT,
		INCREMENT
	}

	private static Map<Block, Action> rules;
	private static Map<BlockState, DyeColor> overrides;

	static void reset() {
		rules = null;
		overrides = null;
	}

	private static Map<Block, Action> getRules() {
		if (rules == null) {
			final Map<Block, Action> result = new IdentityHashMap<>();
			for (String entry : Config.elevatorRules) {
				try {
					final String[] parts = entry.split(":");
					if (parts.length != 3) throw new IllegalArgumentException("cada regra precisa de exatamente 3 campos separados por ':'");
					final Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(parts[0], parts[1]));
					if (block == Blocks.AIR) OpenBlocks.LOG.warn("Bloco não encontrado: {}", entry);
					else result.put(block, Action.valueOf(parts[2].toUpperCase(Locale.ROOT)));
				} catch (RuntimeException e) {
					OpenBlocks.LOG.warn("Regra de elevador inválida: {}", entry, e);
				}
			}
			rules = result;
		}
		return rules;
	}

	private static List<BlockState> parseStates(String desc) throws CommandSyntaxException {
		final String[] parts = desc.split("#", 2);
		final Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(parts[0]));
		if (block == Blocks.AIR) {
			OpenBlocks.LOG.warn("Bloco não encontrado: {}", parts[0]);
			return List.of();
		}
		if (parts.length == 1) return block.getStateDefinition().getPossibleStates();
		return List.of(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), parts[0] + "[" + parts[1] + "]", false).blockState());
	}

	private static Map<BlockState, DyeColor> getOverrides() {
		if (overrides == null) {
			final Map<BlockState, DyeColor> result = new IdentityHashMap<>();
			for (String entry : Config.elevatorOverrides) {
				try {
					final String[] parts = entry.split(";");
					if (parts.length > 2) throw new IllegalArgumentException("use 'bloco' ou 'bloco;cor'");
					final ColorMeta color = parts.length == 2? ColorMeta.fromName(parts[1].trim()) : ColorMeta.WHITE;
					if (color == null) throw new IllegalArgumentException("cor desconhecida");
					for (BlockState state : parseStates(parts[0].trim()))
						result.put(state, color.dye);
				} catch (RuntimeException | CommandSyntaxException e) {
					OpenBlocks.LOG.warn("Elevador extra inválido: {}", entry, e);
				}
			}
			overrides = result;
		}
		return overrides;
	}

	static Action getActionForBlock(BlockState state) {
		final Action action = getRules().get(state.getBlock());
		if (action != null) return action;
		return Config.elevatorIgnoreHalfBlocks && !state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)? Action.IGNORE : Action.INCREMENT;
	}

	static void configureEvent(ElevatorCheckEvent evt) {
		final DyeColor color = getOverrides().get(evt.getState());
		if (color != null) evt.setColor(color);
	}
}
