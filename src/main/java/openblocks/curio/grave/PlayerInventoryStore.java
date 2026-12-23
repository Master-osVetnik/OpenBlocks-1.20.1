package openblocks.curio.grave;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import com.mojang.authlib.GameProfile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.api.InventoryEvent;
import openblocks.api.InventoryEvent.SubInventory;

/** Cópias de inventários em "data/inventory-*.dat" na pasta do mundo, restauradas com /ob_inventory. */
public final class PlayerInventoryStore {
	private PlayerInventoryStore() {}

	private static final String TAG_PLAYER_UUID = "PlayerUUID";
	private static final String TAG_PLAYER_NAME = "PlayerName";
	private static final String TAG_LOCATION = "Location";
	private static final String TAG_INVENTORY = "Inventory";
	private static final String TAG_SUB_INVENTORIES = "SubInventories";
	private static final String TAG_ITEMS = "Items";
	private static final String TAG_SIZE = "Size";
	private static final String TAG_SLOT = "Slot";

	private static final Pattern UNSAFE_CHARS = Pattern.compile("[^A-Za-z0-9_-]");
	private static final Pattern FILE_ID = Pattern.compile("[A-Za-z0-9_.-]+");
	private static final String PREFIX = "inventory-";
	private static final String SUFFIX = ".dat";

	public record Loaded(List<ItemStack> main, Map<String, SubInventory> subs) {}

	static void putProfile(CompoundTag meta, GameProfile profile) {
		meta.putString(TAG_PLAYER_NAME, profile.getName());
		meta.putString(TAG_PLAYER_UUID, profile.getId().toString());
	}

	public static File folder(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("data").toFile();
	}

	private static synchronized File newDumpFile(MinecraftServer server, Date date, String player, String type) {
		final String base = PREFIX + player + "-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(date) + "-" + type + "-";
		for (int id = 0;; id++) {
			final File file = new File(folder(server), base + id + SUFFIX);
			if (!file.exists()) return file;
		}
	}

	/** Nome aceito pelos comandos, sem prefixo nem extensão. */
	public static String fileId(String name) {
		if (name.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) name = name.substring(PREFIX.length());
		if (name.length() > 4 && name.regionMatches(true, name.length() - 4, SUFFIX, 0, 4)) name = name.substring(0, name.length() - 4);
		return name;
	}

	public static File storePlayerInventory(ServerPlayer player, String type) throws IOException {
		final InventoryEvent.Store evt = new InventoryEvent.Store(player);
		MinecraftForge.EVENT_BUS.post(evt);
		final Inventory inv = player.getInventory();
		final List<ItemStack> main = new ArrayList<>();
		for (int i = 0; i < inv.getContainerSize(); i++)
			main.add(inv.getItem(i));
		return storeInventory(player.server, main, player.getGameProfile().getName(), type, meta -> {
			putProfile(meta, player.getGameProfile());
			final CompoundTag location = new CompoundTag();
			location.putDouble("X", player.getX());
			location.putDouble("Y", player.getY());
			location.putDouble("Z", player.getZ());
			location.putString("Dimension", player.level().dimension().location().toString());
			meta.put(TAG_LOCATION, location);
			final CompoundTag subs = new CompoundTag();
			evt.getSubInventories().forEach((id, sub) -> subs.put(id, saveItems(sub.asMap())));
			meta.put(TAG_SUB_INVENTORIES, subs);
		});
	}

	private static ListTag saveItems(Map<Integer, ItemStack> items) {
		final ListTag list = new ListTag();
		items.forEach((slot, stack) -> {
			if (stack.isEmpty()) return;
			final CompoundTag tag = stack.save(new CompoundTag());
			tag.putInt(TAG_SLOT, slot);
			list.add(tag);
		});
		return list;
	}

	public static File storeInventory(MinecraftServer server, List<ItemStack> inventory, String name, String type, Consumer<CompoundTag> extras) throws IOException {
		final Date now = new Date();
		final File file = newDumpFile(server, now, UNSAFE_CHARS.matcher(name).replaceAll("_"), type);
		final Map<Integer, ItemStack> items = new HashMap<>();
		for (int i = 0; i < inventory.size(); i++)
			items.put(i, inventory.get(i));
		final CompoundTag inv = new CompoundTag();
		inv.putInt(TAG_SIZE, inventory.size());
		inv.put(TAG_ITEMS, saveItems(items));
		final CompoundTag root = new CompoundTag();
		root.put(TAG_INVENTORY, inv);
		root.putLong("Created", now.getTime());
		root.putString("Type", type);
		extras.accept(root);
		file.getParentFile().mkdirs();
		NbtIo.writeCompressed(root, file);
		return file;
	}

	public static List<String> getDumps(MinecraftServer server) {
		final List<String> result = new ArrayList<>();
		final String[] names = folder(server).list((dir, n) -> n.startsWith(PREFIX) && n.endsWith(SUFFIX));
		if (names != null) for (String n : names)
			result.add(fileId(n));
		return result;
	}

	/** Lê uma cópia, ou devolve null se ela não existir. */
	public static Loaded load(MinecraftServer server, String id) throws IOException {
		id = fileId(id);
		if (!FILE_ID.matcher(id).matches()) return null;
		final File file = new File(folder(server), PREFIX + id + SUFFIX);
		if (!file.isFile()) return null;
		final CompoundTag root = NbtIo.readCompressed(file);

		List<ItemStack> main = null;
		if (root.contains(TAG_INVENTORY, Tag.TAG_COMPOUND)) {
			final CompoundTag inv = root.getCompound(TAG_INVENTORY);
			main = new ArrayList<>(java.util.Collections.nCopies(Math.max(0, inv.getInt(TAG_SIZE)), ItemStack.EMPTY));
			for (Map.Entry<Integer, ItemStack> e : loadItems(inv.getList(TAG_ITEMS, Tag.TAG_COMPOUND)).asMap().entrySet()) {
				while (main.size() <= e.getKey())
					main.add(ItemStack.EMPTY);
				main.set(e.getKey(), e.getValue());
			}
		}
		final Map<String, SubInventory> subs = new HashMap<>();
		final CompoundTag subTags = root.getCompound(TAG_SUB_INVENTORIES);
		for (String key : subTags.getAllKeys())
			subs.put(key, loadItems(subTags.getList(key, Tag.TAG_COMPOUND)));
		return new Loaded(main, subs);
	}

	private static SubInventory loadItems(ListTag list) {
		final SubInventory result = new SubInventory();
		for (int i = 0; i < list.size(); i++) {
			final CompoundTag tag = list.getCompound(i);
			final ItemStack stack = ItemStack.of(tag);
			if (!stack.isEmpty()) result.addItemStack(tag.getInt(TAG_SLOT), stack);
		}
		return result;
	}

	/** Substitui o inventário do jogador pelo da cópia; o que não couber cai no chão. */
	public static boolean restore(ServerPlayer player, String id) throws IOException {
		final Loaded loaded = load(player.server, id);
		if (loaded == null) return false;
		if (loaded.main != null) {
			final Inventory current = player.getInventory();
			for (int i = 0; i < loaded.main.size(); i++) {
				final ItemStack stack = loaded.main.get(i);
				if (i < current.getContainerSize()) current.setItem(i, stack);
				else player.drop(stack, false, false);
			}
		}
		MinecraftForge.EVENT_BUS.post(new InventoryEvent.Load(player, loaded.subs));
		return true;
	}

	static void onDeath(LivingDeathEvent evt) {
		if (!Config.dumpStiffsStuff || !(evt.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
		try {
			final File file = storePlayerInventory(player, "death");
			OpenBlocks.LOG.info("Storing post-mortem inventory into {}. It can be restored with command '/ob_inventory restore {} {}'",
					file.getAbsolutePath(), player.getGameProfile().getName(), fileId(file.getName()));
		} catch (Exception e) {
			OpenBlocks.LOG.error("Failed to store inventory for player {}", player.getGameProfile().getName(), e);
		}
	}
}
