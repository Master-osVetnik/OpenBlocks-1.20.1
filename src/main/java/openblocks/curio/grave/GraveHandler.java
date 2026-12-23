package openblocks.curio.grave;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import com.mojang.authlib.GameProfile;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.api.GraveDropsEvent;
import openblocks.api.GraveSpawnEvent;
import openblocks.curio.CurioContent;

/** Troca os itens derrubados na morte por um túmulo (PlayerDeathHandler do original). */
public final class GraveHandler {
	private GraveHandler() {}

	public static GameRules.Key<GameRules.BooleanValue> spawnGraves;

	/** Túmulos à espera do fim do tick: colocá-los já no evento deixaria a explosão que matou o jogador destruí-los. */
	private static final List<Pending> PENDING = new ArrayList<>();

	public static void init() {
		spawnGraves = GameRules.register("openblocks:spawn_graves", GameRules.Category.DROPS, GameRules.BooleanValue.create(true));
		final IEventBus bus = MinecraftForge.EVENT_BUS;
		// última prioridade: Curios e outros mods já incluíram seus itens
		bus.addListener(EventPriority.LOWEST, GraveHandler::onDrops);
		bus.addListener(EventPriority.HIGH, PlayerInventoryStore::onDeath);
		bus.addListener((TickEvent.LevelTickEvent evt) -> {
			if (evt.phase == TickEvent.Phase.END && !PENDING.isEmpty() && evt.level instanceof ServerLevel level) flush(level);
		});
		bus.addListener((LevelEvent.Unload evt) -> {
			if (evt.getLevel() instanceof ServerLevel level) flush(level);
		});
		bus.addListener((ServerStoppingEvent evt) -> flush(null));
		bus.addListener((RegisterCommandsEvent evt) -> InventoryCommand.register(evt.getDispatcher()));
	}

	static void debug(String message, Object... args) {
		if (Config.debugGraves) OpenBlocks.LOG.info(message, args);
		else OpenBlocks.LOG.debug(message, args);
	}

	private static void flush(ServerLevel level) {
		final List<Pending> ready = new ArrayList<>();
		for (Iterator<Pending> it = PENDING.iterator(); it.hasNext();) {
			final Pending p = it.next();
			if (level != null && p.level != level) continue;
			it.remove();
			ready.add(p);
		}
		ready.forEach(Pending::run);
	}

	private static void onDrops(LivingDropsEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
		final ServerLevel level = player.serverLevel();
		final Collection<ItemEntity> drops = event.getDrops();
		if (Config.debugGraves) drops.forEach(e -> OpenBlocks.LOG.info("Grave drop of {}: {} -> {}", player, e.getClass(), e.getItem()));
		if (drops.isEmpty()) {
			debug("No drops from player '{}', grave will not be spawned", player);
			return;
		}
		if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || !level.getGameRules().getBoolean(spawnGraves)) {
			debug("Graves disabled by gamerule (player '{}')", player);
			return;
		}

		final GraveDropsEvent dropsEvent = new GraveDropsEvent(player);
		drops.forEach(dropsEvent::addItem);
		if (MinecraftForge.EVENT_BUS.post(dropsEvent)) {
			OpenBlocks.LOG.warn("Grave drops event for player '{}' cancelled, grave will not be spawned", player);
			return;
		}
		final List<ItemEntity> loot = new ArrayList<>();
		final List<ItemEntity> dropped = new ArrayList<>();
		for (GraveDropsEvent.ItemAction entry : dropsEvent.drops)
			switch (entry.action()) {
				case DELETE -> debug("Item {} is going to be deleted", entry.item());
				case DROP -> dropped.add(entry.item());
				case STORE -> loot.add(entry.item());
			}

		final boolean place = !loot.isEmpty() && tryConsumeGrave(player, loot, dropped);
		if (!place) {
			debug("No grave for player '{}': nothing to store or no grave carried", player);
			dropped.addAll(loot);
		}
		drops.clear();
		drops.addAll(dropped);
		if (!place || loot.isEmpty()) return;
		debug("Scheduling grave placement for player '{}' with {} item(s) stored and {} item(s) dropped", player, loot.size(), dropped.size());
		PENDING.add(new Pending(level, player, List.copyOf(loot)));
	}

	private static boolean tryConsumeGrave(ServerPlayer player, List<ItemEntity> loot, List<ItemEntity> dropped) {
		if (!Config.requiresGraveInInv || player.isCreative()) return true;
		for (List<ItemEntity> list : List.of(loot, dropped))
			for (Iterator<ItemEntity> it = list.iterator(); it.hasNext();) {
				final ItemEntity entity = it.next();
				final ItemStack stack = entity.getItem();
				if (stack.isEmpty() || !stack.is(CurioContent.GRAVE.get().asItem())) continue;
				stack.shrink(1);
				if (stack.isEmpty()) it.remove();
				return true;
			}
		return false;
	}

	// ---- posição

	@FunctionalInterface
	private interface Checker {
		boolean test(ServerLevel level, BlockPos pos, BlockState state);
	}

	private static final Checker POLITE = (level, pos, state) -> state.isAir() || state.canBeReplaced();
	private static final Checker BRUTAL = (level, pos, state) -> state.getDestroySpeed(level, pos) >= 0 && level.getBlockEntity(pos) == null;

	private static List<BlockPos> searchOrder;
	private static int searchOrderSize = -1;

	private static List<BlockPos> searchOrder(int size) {
		if (searchOrderSize != size) {
			final List<BlockPos> coords = new ArrayList<>();
			for (int x = -size; x <= size; x++)
				for (int y = -size; y <= size; y++)
					for (int z = -size; z <= size; z++)
						coords.add(new BlockPos(x, y, z));
			// distância de Manhattan e, no empate, o mais alinhado aos eixos
			coords.sort(Comparator.<BlockPos>comparingInt(c -> Math.abs(c.getX()) + Math.abs(c.getY()) + Math.abs(c.getZ()))
					.thenComparingInt(c -> -Math.max(Math.max(Math.abs(c.getX()), Math.abs(c.getY())), Math.abs(c.getZ()))));
			searchOrder = coords;
			searchOrderSize = size;
		}
		return searchOrder;
	}

	/** Os limites da configuração valem para o mundo antigo (0 a 255); aqui viram distâncias do fundo e do topo. */
	static int minY(ServerLevel level) {
		return level.getMinBuildHeight() + Config.minGraveY;
	}

	static int maxY(ServerLevel level) {
		return level.getMaxBuildHeight() - 256 + Config.maxGraveY;
	}

	private static final class Pending implements Runnable {
		final ServerLevel level;
		final ServerPlayer player;
		final GameProfile profile;
		final BlockPos playerPos;
		final List<ItemEntity> loot;
		final Component cause;

		Pending(ServerLevel level, ServerPlayer player, List<ItemEntity> loot) {
			this.level = level;
			this.player = player;
			this.profile = player.getGameProfile();
			this.playerPos = BlockPos.containing(player.getX(), player.getY() + 0.5, player.getZ());
			this.loot = loot;
			final Component day = Component.literal(String.format(Locale.ROOT, "%.1f", level.getGameTime() / 24000.0)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
			this.cause = Component.translatable("openblocks.misc.grave_msg", player.getCombatTracker().getDeathMessage(), day);
		}

		@Override
		public void run() {
			boolean placed = false;
			try {
				placed = trySpawnGrave();
			} catch (Exception e) {
				OpenBlocks.LOG.error("Failed to place grave of player {}", profile.getName(), e);
			}
			if (placed) return;
			if (Config.backupGraves) backup(stacks(), null);
			for (ItemEntity drop : loot)
				level.addFreshEntity(drop);
		}

		/** Conteúdo dos itens derrubados, juntando pilhas iguais e quebrando as maiores que o limite. */
		private List<ItemStack> stacks() {
			final List<ItemStack> result = new ArrayList<>();
			for (ItemEntity entity : loot) {
				final ItemStack stack = entity.getItem().copy();
				final int max = Math.min(64, stack.getMaxStackSize());
				for (ItemStack other : result) {
					if (stack.isEmpty()) break;
					if (!ItemStack.isSameItemSameTags(other, stack)) continue;
					final int moved = Math.min(stack.getCount(), max - other.getCount());
					if (moved <= 0) continue;
					other.grow(moved);
					stack.shrink(moved);
				}
				while (!stack.isEmpty())
					result.add(stack.split(max));
			}
			return result;
		}

		private boolean trySpawnGrave() {
			final GraveSpawnEvent evt = new GraveSpawnEvent(player, findLocation(), loot, profile.getName(), cause);
			if (MinecraftForge.EVENT_BUS.post(evt)) {
				OpenBlocks.LOG.warn("Grave event for player {} cancelled, no grave will spawn", profile.getName());
				return false;
			}
			if (evt.location == null) {
				OpenBlocks.LOG.warn("No location for grave of {} found, no grave will spawn", profile.getName());
				return false;
			}
			final BlockPos pos = evt.location.immutable();
			final BlockPos under = pos.below();
			if (Config.graveBase && !level.isOutsideBuildHeight(under) && level.hasChunkAt(under) && level.isEmptyBlock(under) && level.mayInteract(player, under))
				level.setBlockAndUpdate(under, Blocks.DIRT.defaultBlockState());

			final BlockState before = level.getBlockState(pos);
			level.setBlockAndUpdate(pos, CurioContent.GRAVE.get().defaultBlockState().setValue(GraveBlock.BASE, GraveBlock.hasBase(level, pos)));
			if (!(level.getBlockEntity(pos) instanceof GraveBlockEntity grave)) {
				OpenBlocks.LOG.warn("Failed to place grave @ {}", pos);
				if (level.getBlockState(pos).is(CurioContent.GRAVE.get())) level.setBlockAndUpdate(pos, before);
				return false;
			}
			final List<ItemStack> items = stacks();
			grave.fill(evt.gravestoneText, evt.clickText, items);
			if (Config.backupGraves) backup(items, pos);
			OpenBlocks.LOG.info("Grave for ({},{}) was spawned at ({}) (player died at ({}))", profile.getId(), profile.getName(), pos, playerPos);
			return true;
		}

		private BlockPos findLocation() {
			final BlockPos location = findLocation(POLITE);
			if (location != null || !Config.destructiveGraves) return location;
			OpenBlocks.LOG.warn("Failed to place grave for player {}, going berserk", profile.getName());
			return findLocation(BRUTAL);
		}

		private BlockPos findLocation(Checker checker) {
			final int min = minY(level), max = maxY(level);
			final BlockPos start = playerPos.atY(Math.min(Math.max(playerPos.getY(), min), max));
			for (BlockPos c : searchOrder(Config.graveSpawnRange / 2)) {
				final BlockPos pos = start.offset(c);
				if (pos.getY() > max || pos.getY() < min || level.isOutsideBuildHeight(pos)) continue;
				if (level.hasChunkAt(pos) && level.mayInteract(player, pos) && checker.test(level, pos, level.getBlockState(pos))) return pos;
			}
			return null;
		}

		private void backup(List<ItemStack> items, BlockPos gravePos) {
			try {
				debug("Grave backup for player {} saved to {}", profile.getName(), PlayerInventoryStore.storeInventory(level.getServer(), items, profile.getName(), "grave", meta -> {
					PlayerInventoryStore.putProfile(meta, profile);
					final CompoundTag location = NbtUtils.writeBlockPos(playerPos);
					location.putString("Dimension", level.dimension().location().toString());
					meta.put("PlayerLocation", location);
					meta.putBoolean("Placed", gravePos != null);
					if (gravePos != null) meta.put("GraveLocation", NbtUtils.writeBlockPos(gravePos));
				}));
			} catch (Exception e) {
				OpenBlocks.LOG.warn("Failed to store grave backup for player {}", profile.getName(), e);
			}
		}
	}
}
