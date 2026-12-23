package openblocks.curio;

import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import openblocks.Config;

/** Trava na estrutura mais próxima (agachado) e depois voa na direção dela. */
public class GoldenEyeItem extends Item {
	public static final int MAX_DAMAGE = 100;
	private static final int SEARCH_RADIUS = 50;
	private static final String TAG_STRUCTURE = "Structure";

	/** Os mesmos grupos de estruturas da 1.12, com as variantes que cada um ganhou depois. */
	private record Group(String name, List<ResourceKey<Structure>> structures) {}

	private static final List<Group> GROUPS = List.of(
			new Group("Stronghold", List.of(BuiltinStructures.STRONGHOLD)),
			new Group("Mansion", List.of(BuiltinStructures.WOODLAND_MANSION)),
			new Group("Monument", List.of(BuiltinStructures.OCEAN_MONUMENT)),
			new Group("Village", List.of(BuiltinStructures.VILLAGE_PLAINS, BuiltinStructures.VILLAGE_DESERT, BuiltinStructures.VILLAGE_SAVANNA, BuiltinStructures.VILLAGE_SNOWY, BuiltinStructures.VILLAGE_TAIGA)),
			new Group("Mineshaft", List.of(BuiltinStructures.MINESHAFT, BuiltinStructures.MINESHAFT_MESA)),
			new Group("Temple", List.of(BuiltinStructures.DESERT_PYRAMID, BuiltinStructures.JUNGLE_TEMPLE, BuiltinStructures.IGLOO, BuiltinStructures.SWAMP_HUT)),
			new Group("Fortress", List.of(BuiltinStructures.FORTRESS)),
			new Group("EndCity", List.of(BuiltinStructures.END_CITY)));

	public GoldenEyeItem() {
		super(new Properties().durability(MAX_DAMAGE));
	}

	private static Component structureName(String name) {
		return Component.translatable("openblocks.lib.structure." + name.toLowerCase(java.util.Locale.ROOT));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		final ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.pass(stack);
		if (player.isShiftKeyDown()) learn(stack, server, sp);
		else if (launch(stack, server, sp)) stack.setCount(0);
		return InteractionResultHolder.success(stack);
	}

	private static void learn(ItemStack stack, ServerLevel level, ServerPlayer player) {
		String name = null;
		BlockPos nearest = null;
		double best = Double.MAX_VALUE;
		if (level.getServer().getWorldData().worldGenOptions().generateStructures()) {
			final Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
			for (Group group : GROUPS) {
				final List<Holder.Reference<Structure>> holders = group.structures.stream().flatMap(k -> registry.getHolder(k).stream()).toList();
				if (holders.isEmpty()) continue;
				final Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holders), player.blockPosition(), SEARCH_RADIUS, false);
				if (found == null) continue;
				final BlockPos pos = found.getFirst();
				if (Config.eyeDebug) player.sendSystemMessage(Component.translatable("openblocks.misc.structure_pos", group.name, pos.getX(), pos.getY(), pos.getZ()));
				// só na horizontal: a altura devolvida pelo jogo não é a da estrutura
				final double dx = player.getX() - pos.getX(), dz = player.getZ() - pos.getZ();
				if (dx * dx + dz * dz < best) {
					best = dx * dx + dz * dz;
					name = group.name;
					nearest = pos;
				}
			}
		}
		if (nearest == null) {
			player.sendSystemMessage(Component.translatable("openblocks.misc.no_nearby_structures"));
			return;
		}
		player.sendSystemMessage(Component.translatable("openblocks.misc.locked_on_nearest_structure", structureName(name)));
		lock(stack, name, nearest);
		if (Config.eyeDebug) player.sendSystemMessage(Component.translatable("openblocks.misc.structure_pos", name, nearest.getX(), nearest.getY(), nearest.getZ()));
	}

	public static void lock(ItemStack stack, String structure, BlockPos pos) {
		final CompoundTag tag = stack.getOrCreateTag();
		tag.putString(TAG_STRUCTURE, structure);
		tag.putInt("X", pos.getX());
		tag.putInt("Y", pos.getY());
		tag.putInt("Z", pos.getZ());
	}

	private static boolean launch(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (stack.getDamageValue() >= stack.getMaxDamage()) return false;
		final CompoundTag tag = stack.getOrCreateTag();
		if (!tag.contains("X", Tag.TAG_ANY_NUMERIC) || !tag.contains("Y", Tag.TAG_ANY_NUMERIC) || !tag.contains("Z", Tag.TAG_ANY_NUMERIC)) {
			player.sendSystemMessage(Component.translatable("openblocks.misc.structure_not_locked"));
			return false;
		}
		final ItemStack launched = stack.copyWithCount(1);
		launched.setDamageValue(stack.getDamageValue() + 1);
		final GoldenEyeEntity eye = new GoldenEyeEntity(level, launched, player, new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")));
		if (!level.addFreshEntity(eye)) return false;
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F, 0.4F / (level.random.nextFloat() * 0.4F + 0.8F));
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		if (stack.getTag() != null && stack.getTag().contains(TAG_STRUCTURE, Tag.TAG_STRING))
			tooltip.add(Component.translatable("openblocks.misc.locked_on_structure", structureName(stack.getTag().getString(TAG_STRUCTURE))));
	}
}
