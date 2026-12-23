package openblocks.test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.api.FlimFlam;
import openblocks.api.GraveDropsEvent;
import openblocks.api.GraveSpawnEvent;
import openblocks.core.XpUtils;
import openblocks.curio.BrickManager;
import openblocks.curio.CurioContent;
import openblocks.curio.CursorItem;
import openblocks.curio.DevNullItem;
import openblocks.curio.DevNullMenu;
import openblocks.curio.FlyingBlockEntity;
import openblocks.curio.GoldenEggBlockEntity;
import openblocks.curio.GoldenEyeEntity;
import openblocks.curio.GoldenEyeItem;
import openblocks.curio.LuggageEntity;
import openblocks.curio.LuggageItem;
import openblocks.curio.LuggageMenu;
import openblocks.curio.MiniMeEntity;
import openblocks.curio.flimflam.FlimFlamHandler;
import openblocks.curio.flimflam.LoreFlimFlam;
import openblocks.curio.flimflam.LoreGenerator;
import openblocks.curio.grave.GraveBlockEntity;
import openblocks.curio.grave.GraveHandler;
import openblocks.curio.grave.PlayerInventoryStore;
import openblocks.curio.trophy.Trophy;
import openblocks.curio.trophy.TrophyBlockEntity;

@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class CurioTests {
	private static final BlockPos MID = new BlockPos(4, 1, 4);

	private static void floor(GameTestHelper h) {
		for (int x = 0; x < 9; x++)
			for (int z = 0; z < 9; z++)
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
	}

	private static void kill(ServerPlayer p) {
		p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
		T.check(p.isDeadOrDying(), "o jogador deveria ter morrido");
	}

	// ---------------------------------------------------------------- túmulos

	private static List<GraveBlockEntity> graves(GameTestHelper h) {
		final List<GraveBlockEntity> result = new ArrayList<>();
		final BlockPos a = h.absolutePos(BlockPos.ZERO), b = h.absolutePos(new BlockPos(8, 13, 8));
		for (BlockPos pos : BlockPos.betweenClosed(a.getX(), h.getLevel().getMinBuildHeight(), a.getZ(), b.getX(), b.getY(), b.getZ()))
			if (h.getLevel().getBlockEntity(pos) instanceof GraveBlockEntity g) result.add(g);
		return result;
	}

	private static GraveBlockEntity grave(GameTestHelper h) {
		final List<GraveBlockEntity> found = graves(h);
		T.equal(1, found.size(), "quantidade de túmulos");
		return found.get(0);
	}

	private static ItemStack namedSword() {
		final ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(Enchantments.SHARPNESS, 3);
		sword.setDamageValue(17);
		sword.setHoverName(Component.literal("Fio"));
		return sword;
	}

	/** Um pouco de tudo: mochila, barra, armadura, mão secundária e NBT. */
	private static List<ItemStack> equip(ServerPlayer p) {
		p.getInventory().setItem(0, namedSword());
		p.getInventory().setItem(8, new ItemStack(Items.ENDER_PEARL, 16));
		p.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 64));
		p.getInventory().setItem(21, new ItemStack(Items.COBBLESTONE, 37));
		p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
		p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		final List<ItemStack> all = new ArrayList<>();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++)
			if (!p.getInventory().getItem(i).isEmpty()) all.add(p.getInventory().getItem(i).copy());
		T.equal(8, all.size(), "itens equipados");
		return all;
	}

	private static int total(List<ItemStack> stacks, ItemStack like) {
		return stacks.stream().filter(s -> ItemStack.isSameItemSameTags(s, like)).mapToInt(ItemStack::getCount).sum();
	}

	private static void sameItems(List<ItemStack> expected, List<ItemStack> actual, String what) {
		for (ItemStack s : expected)
			T.equal(total(expected, s), total(actual, s), what + ": " + s);
		T.equal(expected.stream().mapToInt(ItemStack::getCount).sum(), actual.stream().mapToInt(ItemStack::getCount).sum(), what + ": total de itens");
	}

	private static List<ItemStack> ground(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h)).stream().map(ItemEntity::getItem).toList();
	}

	private static void deathTest(GameTestHelper h, Consumer<ServerPlayer> setup, java.util.function.BiConsumer<ServerPlayer, List<ItemStack>> check) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final List<ItemStack> items = equip(p);
		setup.accept(p);
		kill(p);
		h.runAfterDelay(2, () -> {
			check.accept(p, items);
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloGuardaTudoEDevolveAoCavar(GameTestHelper h) {
		deathTest(h, p -> {}, (p, items) -> {
			final GraveBlockEntity g = grave(h);
			sameItems(items, g.getLoot(), "no túmulo");
			T.check(ground(h).isEmpty(), "nada deveria cair");
			T.equal(p.getGameProfile().getName(), g.getUsername(), "nome na lápide");
			T.check(g.getDeathMessage() != null, "mensagem da morte");
			sameItems(items, T.<GraveBlockEntity>reload(g).getLoot(), "depois de salvar e carregar");
			T.check(!g.getUpdateTag().contains("Items"), "o conteúdo não pode ir para o cliente");

			final ServerPlayer other = T.player(h, MID.offset(2, 0, 0));
			// o chão do teste fica perto do fundo do mundo, e o limite de altura pode subir o túmulo
			final BlockPos rel = MID.above(g.getBlockPos().getY() - h.absolutePos(MID).getY());
			T.equal(h.absolutePos(rel), g.getBlockPos(), "coluna em que a pessoa morreu");
			T.useOn(h, other, ItemStack.EMPTY, rel, Direction.UP);
			sameItems(items, g.getLoot(), "clicar sem pá não mexe");
			T.useOn(h, other, new ItemStack(Items.IRON_SHOVEL), rel, Direction.UP);
			T.equal(2, other.getMainHandItem().getDamageValue(), "desgaste da pá");
			T.check(g.getLoot().isEmpty(), "túmulo esvaziado");
			sameItems(items, ground(h), "no chão");
			h.getLevel().destroyBlock(g.getBlockPos(), true);
			T.equal(0, T.dropped(h, CurioContent.GRAVE.get().asItem()), "a lápide não cai, como no original");
			T.equal(items.stream().mapToInt(ItemStack::getCount).sum(), ground(h).stream().mapToInt(ItemStack::getCount).sum(), "sem duplicar ao quebrar");
			T.leave(other);
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloQuebradoDerrubaTudo(GameTestHelper h) {
		deathTest(h, p -> {}, (p, items) -> {
			h.getLevel().destroyBlock(grave(h).getBlockPos(), false);
			sameItems(items, ground(h), "no chão");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloIncluiItensDeOutrosMods(GameTestHelper h) {
		final ServerPlayer[] who = new ServerPlayer[1];
		final Consumer<LivingDropsEvent> listener = evt -> {
			if (evt.getEntity() != who[0]) return;
			evt.getDrops().add(new ItemEntity(h.getLevel(), who[0].getX(), who[0].getY(), who[0].getZ(), new ItemStack(Items.TOTEM_OF_UNDYING)));
		};
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, LivingDropsEvent.class, listener);
		deathTest(h, p -> who[0] = p, (p, items) -> {
			MinecraftForge.EVENT_BUS.unregister(listener);
			final List<ItemStack> all = new ArrayList<>(items);
			all.add(new ItemStack(Items.TOTEM_OF_UNDYING));
			sameItems(all, grave(h).getLoot(), "no túmulo");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloEventoCancelado(GameTestHelper h) {
		final ServerPlayer[] who = new ServerPlayer[1];
		final Consumer<LivingDropsEvent> listener = evt -> {
			if (evt.getEntity() == who[0]) evt.setCanceled(true);
		};
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDropsEvent.class, listener);
		deathTest(h, p -> who[0] = p, (p, items) -> {
			MinecraftForge.EVENT_BUS.unregister(listener);
			T.check(graves(h).isEmpty(), "outro mod cuidou dos itens: sem túmulo");
			T.check(ground(h).isEmpty(), "sem itens duplicados");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloKeepInventory(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final List<ItemStack> items = equip(p);
		final GameRules.BooleanValue keep = h.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
		keep.set(true, h.getLevel().getServer());
		try {
			kill(p);
		} finally {
			keep.set(false, h.getLevel().getServer());
		}
		h.runAfterDelay(2, () -> {
			T.check(graves(h).isEmpty() && ground(h).isEmpty(), "sem túmulo nem itens no chão");
			final List<ItemStack> kept = new ArrayList<>();
			for (int i = 0; i < p.getInventory().getContainerSize(); i++)
				kept.add(p.getInventory().getItem(i));
			sameItems(items, kept.stream().filter(s -> !s.isEmpty()).toList(), "inventário mantido");
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloRegraDesligada(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final List<ItemStack> items = equip(p);
		final GameRules.BooleanValue rule = h.getLevel().getGameRules().getRule(GraveHandler.spawnGraves);
		rule.set(false, h.getLevel().getServer());
		try {
			kill(p);
		} finally {
			rule.set(true, h.getLevel().getServer());
		}
		h.runAfterDelay(2, () -> {
			T.check(graves(h).isEmpty(), "sem túmulo");
			sameItems(items, ground(h), "no chão");
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloNoVazio(GameTestHelper h) {
		deathTest(h, p -> p.setPos(p.getX(), h.getLevel().getMinBuildHeight() - 30, p.getZ()), (p, items) -> {
			final GraveBlockEntity g = grave(h);
			T.check(g.getBlockPos().getY() >= h.getLevel().getMinBuildHeight() + Config.minGraveY, "acima do fundo do mundo: " + g.getBlockPos());
			sameItems(items, g.getLoot(), "no túmulo");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloNaLava(GameTestHelper h) {
		deathTest(h, p -> {
			for (int x = 3; x <= 5; x++)
				for (int z = 3; z <= 5; z++)
					h.setBlock(new BlockPos(x, 1, z), Blocks.LAVA);
		}, (p, items) -> sameItems(items, grave(h).getLoot(), "no túmulo"));
	}

	private static void blocked(GameTestHelper h, boolean cancel) {
		final ServerPlayer[] who = new ServerPlayer[1];
		final Consumer<GraveSpawnEvent> listener = evt -> {
			if (evt.getEntity() != who[0]) return;
			if (cancel) evt.setCanceled(true);
			else evt.location = null;
		};
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, GraveSpawnEvent.class, listener);
		deathTest(h, p -> who[0] = p, (p, items) -> {
			MinecraftForge.EVENT_BUS.unregister(listener);
			T.check(graves(h).isEmpty(), "sem túmulo");
			sameItems(items, ground(h), "no chão");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloSemLugarDerrubaItens(GameTestHelper h) {
		blocked(h, false);
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloRecusadoDerrubaItens(GameTestHelper h) {
		blocked(h, true);
	}

	/** Sem espaço de verdade: raio zero e o jogador dentro da pedra. */
	@GameTest(template = T.EMPTY, batch = "tumuloRaioZero")
	public static void tumuloCercadoDePedra(GameTestHelper h) {
		final int range = Config.graveSpawnRange;
		Config.graveSpawnRange = 0;
		final BlockPos up = MID.above(6);
		h.setBlock(up, Blocks.STONE);
		deathTest(h, p -> p.setPos(Vec3.atBottomCenterOf(h.absolutePos(up))), (p, items) -> {
			Config.graveSpawnRange = range;
			T.check(graves(h).isEmpty(), "sem túmulo");
			h.assertBlockPresent(Blocks.STONE, up);
			sameItems(items, ground(h), "no chão");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tumuloEscolheItemPorItem(GameTestHelper h) {
		final ServerPlayer[] who = new ServerPlayer[1];
		final Consumer<GraveDropsEvent> listener = evt -> {
			if (evt.player != who[0]) return;
			evt.drops.replaceAll(a -> a.item().getItem().is(Items.SHIELD)? new GraveDropsEvent.ItemAction(a.item(), GraveDropsEvent.Action.DROP) : a);
		};
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, GraveDropsEvent.class, listener);
		deathTest(h, p -> who[0] = p, (p, items) -> {
			MinecraftForge.EVENT_BUS.unregister(listener);
			T.equal(1, T.dropped(h, Items.SHIELD), "escudo no chão");
			final List<ItemStack> all = new ArrayList<>(grave(h).getLoot());
			all.addAll(ground(h));
			sameItems(items, all, "túmulo mais chão");
		});
	}

	@GameTest(template = T.EMPTY, batch = "tumuloExigido")
	public static void tumuloExigidoNoInventario(GameTestHelper h) {
		floor(h);
		final ServerPlayer without = T.player(h, new BlockPos(1, 1, 1));
		final ServerPlayer with = T.player(h, new BlockPos(7, 1, 7));
		without.getInventory().setItem(3, new ItemStack(Items.APPLE, 5));
		with.getInventory().setItem(3, new ItemStack(Items.BREAD, 5));
		with.getInventory().setItem(4, new ItemStack(CurioContent.GRAVE.get(), 2));
		Config.requiresGraveInInv = true;
		try {
			kill(without);
			kill(with);
		} finally {
			Config.requiresGraveInInv = false;
		}
		h.runAfterDelay(2, () -> {
			T.equal(5, T.dropped(h, Items.APPLE), "maçãs no chão");
			sameItems(List.of(new ItemStack(Items.BREAD, 5), new ItemStack(CurioContent.GRAVE.get())), grave(h).getLoot(), "no túmulo, com uma lápide gasta");
			T.leave(without);
			T.leave(with);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void copiaDoInventarioERestauracao(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		final List<ItemStack> items = equip(p);
		try {
			final File file = PlayerInventoryStore.storePlayerInventory(p, "teste");
			T.check(file.isFile(), "arquivo gravado");
			final String id = PlayerInventoryStore.fileId(file.getName());
			T.check(PlayerInventoryStore.getDumps(p.server).contains(id), "arquivo listado");
			final ItemStack helmet = p.getItemBySlot(EquipmentSlot.HEAD).copy();
			p.getInventory().clearContent();
			p.getInventory().setItem(5, new ItemStack(Items.DIRT));
			T.check(PlayerInventoryStore.restore(p, id), "restaurado");
			final List<ItemStack> now = new ArrayList<>();
			for (int i = 0; i < p.getInventory().getContainerSize(); i++)
				if (!p.getInventory().getItem(i).isEmpty()) now.add(p.getInventory().getItem(i));
			sameItems(items, now, "inventário");
			T.check(ItemStack.matches(helmet, p.getItemBySlot(EquipmentSlot.HEAD)), "capacete no lugar");
			T.equal(Items.SHIELD, p.getOffhandItem().getItem(), "mão secundária");
			T.check(file.delete(), "limpeza");
		} catch (java.io.IOException e) {
			throw new net.minecraft.gametest.framework.GameTestAssertException(e.toString());
		}
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void morteGravaCopias(GameTestHelper h) {
		deathTest(h, p -> {}, (p, items) -> {
			final String name = p.getGameProfile().getName();
			final List<String> files = PlayerInventoryStore.getDumps(p.server).stream().filter(s -> s.contains(name)).toList();
			T.check(files.stream().anyMatch(s -> s.contains("death")), "cópia da morte: " + files);
			T.check(files.stream().anyMatch(s -> s.contains("grave")), "cópia do túmulo: " + files);
			try {
				final ServerPlayer other = T.player(h, MID);
				T.check(PlayerInventoryStore.restore(other, files.stream().filter(s -> s.contains("death")).findFirst().get()), "restaurar");
				T.equal(101, T.count(other, Items.COBBLESTONE), "pedregulho restaurado");
				T.leave(other);
			} catch (java.io.IOException e) {
				throw new net.minecraft.gametest.framework.GameTestAssertException(e.toString());
			}
		});
	}

	// ---------------------------------------------------------------- /dev/null

	private static ItemStack devNull(ItemStack contained) {
		final ItemStack result = new ItemStack(CurioContent.DEV_NULL.get());
		DevNullItem.setContained(result, contained);
		return result;
	}

	private static ItemEntity drop(GameTestHelper h, ServerPlayer p, ItemStack stack) {
		final ItemEntity e = new ItemEntity(h.getLevel(), p.getX(), p.getY(), p.getZ(), stack);
		e.setNoPickUpDelay();
		h.getLevel().addFreshEntity(e);
		return e;
	}

	@GameTest(template = T.EMPTY)
	public static void devNullColeta(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.getInventory().setItem(4, devNull(new ItemStack(Items.COBBLESTONE, 60)));
		p.getInventory().setItem(9, devNull(new ItemStack(Items.COBBLESTONE, 63)));
		p.getInventory().setItem(10, devNull(ItemStack.EMPTY));
		ItemEntity e = drop(h, p, new ItemStack(Items.COBBLESTONE, 3));
		e.playerTouch(p);
		T.check(e.isRemoved(), "item recolhido");
		T.equal(63, DevNullItem.getContained(p.getInventory().getItem(4)).getCount(), "primeiro /dev/null");
		T.equal(0, T.count(p, Items.COBBLESTONE), "nada solto no inventário");
		e = drop(h, p, new ItemStack(Items.COBBLESTONE, 40));
		e.playerTouch(p);
		T.check(e.isRemoved(), "excesso some");
		T.equal(64, DevNullItem.getContained(p.getInventory().getItem(4)).getCount(), "primeiro cheio");
		T.equal(64, DevNullItem.getContained(p.getInventory().getItem(9)).getCount(), "segundo cheio");
		T.check(DevNullItem.getContained(p.getInventory().getItem(10)).isEmpty(), "vazio não recolhe");
		T.equal(0, T.count(p, Items.COBBLESTONE), "nada solto no inventário");

		// itens diferentes, ou com outro NBT, vão para o inventário
		final ItemStack named = new ItemStack(Items.COBBLESTONE, 2);
		named.setHoverName(Component.literal("Rocha"));
		drop(h, p, named).playerTouch(p);
		drop(h, p, new ItemStack(Items.DIRT, 7)).playerTouch(p);
		T.equal(2, T.count(p, Items.COBBLESTONE), "com nome fica inteiro");
		T.equal(7, T.count(p, Items.DIRT), "terra");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void devNullRespeitaDonoDoItem(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.getInventory().setItem(4, devNull(new ItemStack(Items.DIAMOND, 64)));
		final ItemEntity e = drop(h, p, new ItemStack(Items.DIAMOND, 5));
		e.setTarget(java.util.UUID.randomUUID());
		e.playerTouch(p);
		T.check(!e.isRemoved() && e.getItem().getCount() == 5, "item reservado para outra pessoa");
		e.setTarget(p.getUUID());
		e.playerTouch(p);
		T.check(e.isRemoved(), "o dono recolhe");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void devNullAninhado(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		ItemStack stack = devNull(namedSword());
		for (int i = 0; i < 3; i++)
			stack = devNull(stack);
		T.equal(4, DevNullItem.getContents(stack).depth(), "profundidade");
		T.check(ItemStack.matches(namedSword(), DevNullItem.getContents(stack).stack()), "NBT da espada");
		T.check(DevNullItem.canContain(stack), "o quarto ainda entra em outro");
		T.check(ItemStack.matches(stack, ItemStack.of(stack.save(new CompoundTag()))), "salvar e carregar");

		p.getInventory().setItem(p.getInventory().selected, devNull(ItemStack.EMPTY));
		final DevNullMenu menu = new DevNullMenu(5, p.getInventory(), p.getInventory().selected);
		p.containerMenu = menu;
		menu.setCarried(stack.copy());
		menu.clicked(0, 0, ClickType.PICKUP, p);
		T.check(menu.getCarried().isEmpty(), "guardado");
		final ItemStack five = p.getMainHandItem();
		T.equal(5, DevNullItem.getContents(five).depth(), "cinco níveis");
		T.check(!DevNullItem.canContain(five), "cinco não entram em outro");
		final var adv = p.server.getAdvancements().getAllAdvancements().stream().filter(a -> a.getId().getPath().endsWith("tma2")).findFirst();
		T.check(adv.isPresent(), "avanço existe");
		T.check(p.getAdvancements().getOrStartProgress(adv.get()).isDone(), "avanço concedido");
		menu.clicked(0, 0, ClickType.PICKUP, p);
		T.check(ItemStack.matches(stack, menu.getCarried()), "volta igual");
		T.check(DevNullItem.getContained(p.getMainHandItem()).isEmpty(), "sem cópia dentro");
		menu.setCarried(five.copy());
		menu.clicked(0, 0, ClickType.PICKUP, p);
		menu.setCarried(ItemStack.EMPTY);
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void devNullTela(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.getInventory().selected = 2;
		p.getInventory().setItem(2, devNull(new ItemStack(Items.SAND, 10)));
		p.getInventory().setItem(12, new ItemStack(Items.SAND, 60));
		p.getInventory().setItem(5, new ItemStack(Items.APPLE, 3));
		final DevNullMenu menu = new DevNullMenu(5, p.getInventory(), 2);
		p.containerMenu = menu;
		final int sandSlot = slotOf(menu, p, 12), locked = slotOf(menu, p, 2);
		menu.clicked(sandSlot, 0, ClickType.QUICK_MOVE, p);
		T.equal(64, DevNullItem.getContained(p.getMainHandItem()).getCount(), "completa a pilha");
		T.equal(6, p.getInventory().getItem(12).getCount(), "resto fica");
		// coleta com a tela aberta
		menu.clicked(0, 1, ClickType.PICKUP, p);
		T.equal(32, menu.getCarried().getCount(), "metade no cursor");
		drop(h, p, new ItemStack(Items.SAND, 4)).playerTouch(p);
		T.equal(36, menu.slots.get(0).getItem().getCount(), "a tela vê a coleta");
		menu.clicked(0, 0, ClickType.PICKUP, p);
		T.equal(4, menu.getCarried().getCount(), "sobra no cursor");
		T.equal(64, DevNullItem.getContained(p.getMainHandItem()).getCount(), "cheio de novo");
		menu.setCarried(ItemStack.EMPTY);
		// o próprio /dev/null não sai do lugar
		menu.clicked(locked, 0, ClickType.PICKUP, p);
		menu.clicked(locked, 0, ClickType.QUICK_MOVE, p);
		menu.clicked(locked, 0, ClickType.THROW, p);
		menu.clicked(0, 2, ClickType.SWAP, p);
		menu.clicked(sandSlot, 2, ClickType.SWAP, p);
		T.check(menu.getCarried().isEmpty() && p.getMainHandItem().getItem() instanceof DevNullItem, "travado");
		T.equal(64, DevNullItem.getContained(p.getMainHandItem()).getCount(), "conteúdo intacto");
		menu.clicked(0, 0, ClickType.QUICK_MOVE, p);
		T.check(DevNullItem.getContained(p.getMainHandItem()).isEmpty(), "esvaziado");
		T.equal(70, T.count(p, Items.SAND), "areia toda no inventário");
		p.getInventory().setItem(2, ItemStack.EMPTY);
		T.check(!menu.stillValid(p), "fecha sem o item");
		T.leave(p);
		h.succeed();
	}

	private static int slotOf(AbstractContainerMenu menu, ServerPlayer p, int inventoryIndex) {
		return menu.slots.stream().filter(s -> s.container == p.getInventory() && s.getContainerSlot() == inventoryIndex).findFirst().get().index;
	}

	@GameTest(template = T.EMPTY)
	public static void devNullColocaBlocos(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(1, 1, 1));
		final InteractionResult result = T.useOn(h, p, devNull(new ItemStack(Items.OAK_PLANKS, 2)), new BlockPos(4, 0, 4), Direction.UP);
		T.check(result.consumesAction(), "colocou: " + result);
		h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(4, 1, 4));
		T.equal(1, DevNullItem.getContained(p.getMainHandItem()).getCount(), "gastou um");
		T.useOn(h, p, p.getMainHandItem(), new BlockPos(6, 0, 4), Direction.UP);
		h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(6, 1, 4));
		T.check(p.getMainHandItem().getItem() instanceof DevNullItem && DevNullItem.getContained(p.getMainHandItem()).isEmpty(), "vazio, mas continua na mão");
		T.leave(p);
		h.succeed();
	}

	// ---------------------------------------------------------------- bagagem

	private static LuggageEntity luggage(GameTestHelper h) {
		final List<LuggageEntity> found = h.getLevel().getEntitiesOfClass(LuggageEntity.class, T.area(h));
		T.equal(1, found.size(), "bagagens");
		return found.get(0);
	}

	private static LuggageEntity place(GameTestHelper h, ServerPlayer p, ItemStack stack) {
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(p.getMainHandItem().isEmpty(), "gastou o item");
		return luggage(h);
	}

	private static ItemStack recover(GameTestHelper h, ServerPlayer p, LuggageEntity l) {
		p.setShiftKeyDown(true);
		p.interactOn(l, InteractionHand.MAIN_HAND);
		p.setShiftKeyDown(false);
		for (int i = 0; i < p.getInventory().getContainerSize(); i++)
			if (p.getInventory().getItem(i).getItem() instanceof LuggageItem) return p.getInventory().removeItemNoUpdate(i);
		return ItemStack.EMPTY;
	}

	@GameTest(template = T.EMPTY)
	public static void bagagemGuardaItens(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final ItemStack item = new ItemStack(CurioContent.LUGGAGE.get());
		item.setHoverName(Component.literal("Mala"));
		LuggageEntity l = place(h, p, item);
		T.equal(p.getUUID(), l.getOwnerUUID(), "dono");
		T.equal("Mala", l.getName().getString(), "nome");
		l.getInventory().setStackInSlot(0, namedSword());
		l.getInventory().setStackInSlot(26, new ItemStack(Items.GOLD_INGOT, 64));

		final ItemStack recovered = recover(h, p, l);
		T.check(l.isRemoved(), "bagagem recolhida");
		T.check(!recovered.isEmpty(), "item no inventário");
		l = place(h, p, recovered);
		T.check(ItemStack.matches(namedSword(), l.getInventory().getStackInSlot(0)), "espada com NBT");
		T.equal(64, l.getInventory().getStackInSlot(26).getCount(), "ouro");
		T.equal("Mala", l.getName().getString(), "nome mantido");

		// salvar e carregar o mundo
		final CompoundTag tag = new CompoundTag();
		T.check(l.save(tag), "salvou");
		final LuggageEntity copy = (LuggageEntity)EntityType.create(tag, h.getLevel()).get();
		T.check(ItemStack.matches(namedSword(), copy.getInventory().getStackInSlot(0)), "espada depois de carregar");
		T.equal(64, copy.getInventory().getStackInSlot(26).getCount(), "ouro depois de carregar");
		T.equal(p.getUUID(), copy.getOwnerUUID(), "dono depois de carregar");

		// inventário cheio: não recolhe
		for (int i = 0; i < 36; i++)
			p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		T.check(recover(h, p, l).isEmpty() && !l.isRemoved(), "sem espaço, continua no mundo");
		p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
		T.check(recover(h, p, l).isEmpty() && !l.isRemoved(), "nem no criativo");
		T.equal(64, l.getInventory().getStackInSlot(26).getCount(), "com tudo dentro");
		l.discard();
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void bagagemEspecial(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		LuggageEntity l = place(h, p, new ItemStack(CurioContent.LUGGAGE.get()));
		l.getInventory().setStackInSlot(5, new ItemStack(Items.EMERALD, 9));
		final LuggageMenu open = new LuggageMenu(3, p.getInventory(), l, l.getInventory());
		final LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(h.getLevel());
		l.thunderHit(h.getLevel(), bolt);
		T.check(l.isSpecial() && l.isAlive() && !l.isOnFire(), "virou especial sem se ferir");
		T.equal(54, l.getInventory().getSlots(), "espaços");
		T.equal(9, open.slots.get(5).getItem().getCount(), "tela aberta continua valendo");
		l.getInventory().setStackInSlot(53, new ItemStack(Items.DIAMOND, 3));
		final ItemStack item = recover(h, p, l);
		T.check(item.hasFoil(), "brilho no item");
		l = place(h, p, item);
		T.check(l.isSpecial(), "continua especial");
		T.equal(9, l.getInventory().getStackInSlot(5).getCount(), "esmeraldas");
		T.equal(3, l.getInventory().getStackInSlot(53).getCount(), "diamantes");
		final CompoundTag tag = new CompoundTag();
		l.save(tag);
		T.equal(3, ((LuggageEntity)EntityType.create(tag, h.getLevel()).get()).getInventory().getStackInSlot(53).getCount(), "diamantes depois de carregar");
		l.discard();
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void bagagemIndestrutivel(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final LuggageEntity l = place(h, p, new ItemStack(CurioContent.LUGGAGE.get()));
		for (var source : List.of(l.damageSources().genericKill(), l.damageSources().fellOutOfWorld(), l.damageSources().lava(), l.damageSources().playerAttack(p)))
			l.hurt(source, 1000);
		l.kill();
		T.check(l.isAlive() && !l.isRemoved(), "sobrevive a tudo");
		T.check(!l.removeWhenFarAway(1e6) && l.isPersistenceRequired(), "não some com a distância");
		l.getInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND));
		final ItemStack item = recover(h, p, l);
		final ItemEntity e = drop(h, p, item);
		e.hurt(e.damageSources().lava(), 100);
		e.hurt(e.damageSources().explosion(null, null), 100);
		T.check(!e.isRemoved(), "item com conteúdo não queima nem explode");
		T.check(net.minecraftforge.event.ForgeEventFactory.onItemExpire(e, e.getItem()) > 1000000, "item não expira");
		e.discard();
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void bagagemNoVazio(GameTestHelper h) {
		final LuggageEntity l = CurioContent.LUGGAGE_ENTITY.get().create(h.getLevel());
		l.getInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 8));
		final Vec3 pos = Vec3.atBottomCenterOf(h.absolutePos(MID));
		l.setPos(pos.x, h.getLevel().getMinBuildHeight() - 60, pos.z);
		h.getLevel().addFreshEntity(l);
		h.runAfterDelay(60, () -> {
			T.check(l.isAlive() && l.getY() > h.getLevel().getMinBuildHeight() - 70, "parou de cair: " + l.getY());
			T.equal(8, l.getInventory().getStackInSlot(0).getCount(), "itens");
			l.discard();
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void bagagemRecolheDoChao(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		final LuggageEntity l = place(h, p, new ItemStack(CurioContent.LUGGAGE.get()));
		for (int i = 0; i < 26; i++)
			l.getInventory().setStackInSlot(i, new ItemStack(Items.DIRT, 64));
		l.getInventory().setStackInSlot(26, new ItemStack(Items.CARROT, 60));
		final ItemEntity e = new ItemEntity(h.getLevel(), p.getX() - 3, p.getY(), p.getZ() - 3, new ItemStack(Items.CARROT, 10), 0, 0, 0);
		e.setNeverPickUp();
		h.getLevel().addFreshEntity(e);
		h.succeedWhen(() -> {
			T.equal(64, l.getInventory().getStackInSlot(26).getCount(), "cenouras guardadas");
			T.check(e.isAlive() && e.getItem().getCount() == 6, "sobra continua no chão: " + e.getItem());
			l.discard();
			if (!p.hasDisconnected()) T.leave(p);
		});
	}

	// ---------------------------------------------------------------- troféus

	@GameTest(template = T.EMPTY)
	public static void trofeuCaiDoMob(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		final String formula = Config.trophyDropChanceFormula;
		final Mob byPlayer = h.spawn(EntityType.CREEPER, new BlockPos(2, 2, 2));
		final Mob alone = h.spawn(EntityType.BLAZE, new BlockPos(6, 2, 6));
		Config.trophyDropChanceFormula = "1";
		try {
			byPlayer.hurt(p.damageSources().playerAttack(p), 1000);
			alone.kill();
		} finally {
			Config.trophyDropChanceFormula = formula;
		}
		final List<ItemStack> trophies = ground(h).stream().filter(s -> s.is(CurioContent.TROPHY_ITEM.get())).toList();
		T.equal(1, trophies.size(), "só o morto por jogador");
		T.equal("minecraft:creeper", trophies.get(0).getTag().getString("entity_id"), "tipo");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void trofeuGuardaTipoEEspera(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(1, 1, 1));
		T.useOn(h, p, Trophy.byType(EntityType.COW).toStack(), new BlockPos(4, 0, 4), Direction.UP);
		TrophyBlockEntity be = T.be(h, MID);
		T.equal(EntityType.COW, be.getTrophy().type, "tipo colocado");
		T.useOn(h, p, ItemStack.EMPTY, MID, Direction.UP);
		T.useOn(h, p, ItemStack.EMPTY, MID, Direction.UP);
		T.equal(1, T.dropped(h, Items.LEATHER), "um couro só");
		T.check(be.getCooldown() > 19000, "espera");
		be = T.reload(be);
		T.equal(EntityType.COW, be.getTrophy().type, "tipo salvo");
		T.check(be.getCooldown() > 19000, "espera salva");
		p.gameMode.destroyBlock(h.absolutePos(MID));
		h.assertBlockPresent(Blocks.AIR, MID);
		h.setBlock(MID, CurioContent.TROPHY.get());
		h.getLevel().destroyBlock(h.absolutePos(MID), true);
		T.check(ground(h).stream().anyMatch(s -> Trophy.fromStack(s) != null && Trophy.fromStack(s).type == EntityType.ZOMBIFIED_PIGLIN), "troféu padrão cai");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, batch = "trofeus")
	public static void trofeusTodosFuncionam(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(1, 1, 1));
		T.equal(44, Trophy.all().size(), "quantidade de troféus");
		for (Trophy t : Trophy.all()) {
			T.check(t.createEntity(h.getLevel()) != null, "entidade de " + t.id());
			T.useOn(h, p, t.toStack(), new BlockPos(4, 0, 4), Direction.UP);
			final TrophyBlockEntity be = T.be(h, MID);
			T.equal(t, be.getTrophy(), "colocado");
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			T.check(T.useOn(h, p, ItemStack.EMPTY, MID, Direction.UP).consumesAction(), "ativar " + t.id());
			p.setHealth(20);
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(2, 1, 2), new BlockPos(6, 3, 6)))
				h.setBlock(pos, Blocks.AIR);
		}
		T.check(p.hasEffect(MobEffects.LEVITATION) && p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.BLINDNESS), "efeitos aplicados");
		h.getLevel().getEntities(p, T.area(h)).forEach(Entity::discard);
		T.leave(p);
		h.succeed();
	}

	// ---------------------------------------------------------------- ovo dourado

	@GameTest(template = T.EMPTY)
	public static void blocoVoadorLevaConteudo(GameTestHelper h) {
		floor(h);
		h.setBlock(MID, Blocks.CHEST);
		T.<ChestBlockEntity>be(h, MID).setItem(3, namedSword());
		final FlyingBlockEntity e = FlyingBlockEntity.pickUp(h.getLevel(), h.absolutePos(MID));
		T.check(e != null, "levantou");
		h.assertBlockPresent(Blocks.AIR, MID);
		T.check(ground(h).isEmpty(), "nada derramado");
		final CompoundTag tag = new CompoundTag();
		e.saveAsPassenger(tag);
		final Entity loaded = EntityType.create(tag, h.getLevel()).get();
		loaded.setPos(loaded.getX(), loaded.getY() + 3, loaded.getZ());
		h.getLevel().addFreshEntity(loaded);
		h.succeedWhen(() -> {
			T.check(loaded.isRemoved(), "pousou");
			T.check(ItemStack.matches(namedSword(), T.<ChestBlockEntity>be(h, MID).getItem(3)), "espada no baú");
			T.check(ground(h).isEmpty(), "nada no chão");
		});
	}

	@GameTest(template = T.EMPTY)
	public static void blocoVoadorSemLugarViraItens(GameTestHelper h) {
		floor(h);
		h.setBlock(MID, Blocks.CHEST);
		T.<ChestBlockEntity>be(h, MID).setItem(3, new ItemStack(Items.DIAMOND, 5));
		final FlyingBlockEntity e = FlyingBlockEntity.pickUp(h.getLevel(), h.absolutePos(MID));
		h.getLevel().addFreshEntity(e);
		e.hurt(e.damageSources().generic(), 1);
		T.check(e.isRemoved(), "destruído");
		T.equal(1, T.dropped(h, Items.CHEST), "baú");
		T.equal(5, T.dropped(h, Items.DIAMOND), "conteúdo");
		h.succeed();
	}

	@GameTest(template = T.EMPTY, batch = "ovo", timeoutTicks = 700)
	public static void ovoDouradoCicloCompleto(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(1, 1, 1));
		T.useOn(h, p, new ItemStack(CurioContent.GOLDEN_EGG.get()), new BlockPos(4, 0, 4), Direction.UP);
		final GoldenEggBlockEntity egg = T.be(h, MID);
		T.equal(GoldenEggBlockEntity.State.INERT, egg.getState(), "etapa inicial");
		egg.enter(GoldenEggBlockEntity.State.FLOATING);
		T.equal(GoldenEggBlockEntity.State.FLOATING, T.<GoldenEggBlockEntity>reload(egg).getState(), "etapa salva");
		final AABB around = T.area(h).inflate(14);
		final int[] lifted = { 0 };
		h.onEachTick(() -> lifted[0] = Math.max(lifted[0], h.getLevel().getEntitiesOfClass(FlyingBlockEntity.class, around).size()));
		h.succeedWhen(() -> {
			T.check(egg.isRemoved(), "o ovo ainda não explodiu");
			T.check(lifted[0] > 3, "blocos levantados: " + lifted[0]);
			final List<MiniMeEntity> minis = h.getLevel().getEntitiesOfClass(MiniMeEntity.class, around);
			T.equal(1, minis.size(), "Mini Me");
			T.equal(p.getUUID(), minis.get(0).getOwner().getId(), "dono");
			T.check(h.getLevel().getEntitiesOfClass(FlyingBlockEntity.class, around).isEmpty(), "blocos ainda caindo");
			minis.get(0).discard();
			T.leave(p);
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 300)
	public static void miniMeCarregaODono(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(6, 1, 6));
		final MiniMeEntity mini = CurioContent.MINI_ME.get().create(h.getLevel());
		mini.setOwner(p.getGameProfile(), false);
		mini.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
		h.getLevel().addFreshEntity(mini);
		h.setBlock(new BlockPos(0, 1, 0), Blocks.AIR);
		final CompoundTag tag = new CompoundTag();
		mini.save(tag);
		T.equal(p.getUUID(), ((MiniMeEntity)EntityType.create(tag, h.getLevel()).get()).getOwner().getId(), "dono salvo");
		h.succeedWhen(() -> {
			T.check(p.getVehicle() == mini, "ainda não pegou o dono");
			p.stopRiding();
			mini.discard();
			T.leave(p);
		});
	}

	// ---------------------------------------------------------------- outros itens

	@GameTest(template = T.EMPTY, timeoutTicks = 120)
	public static void olhoDouradoVoaEVolta(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		final ItemStack eye = new ItemStack(CurioContent.GOLDEN_EYE.get());
		eye.setDamageValue(98);
		p.setItemInHand(InteractionHand.MAIN_HAND, eye);
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.equal(1, T.count(p, CurioContent.GOLDEN_EYE.get()), "sem estrutura travada não sai da mão");
		GoldenEyeItem.lock(p.getMainHandItem(), "Village", h.absolutePos(MID));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.equal(0, T.count(p, CurioContent.GOLDEN_EYE.get()), "lançado");
		final List<GoldenEyeEntity> eyes = h.getLevel().getEntitiesOfClass(GoldenEyeEntity.class, T.area(h).inflate(6));
		T.equal(1, eyes.size(), "entidade");
		final CompoundTag tag = new CompoundTag();
		eyes.get(0).save(tag);
		T.equal(99, ((GoldenEyeEntity)EntityType.create(tag, h.getLevel()).get()).getItem().getDamageValue(), "item salvo com a entidade");
		h.succeedWhen(() -> {
			final List<ItemEntity> back = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h).inflate(6), e -> e.getItem().is(CurioContent.GOLDEN_EYE.get()));
			T.equal(1, back.size(), "voltou como item");
			T.equal(99, back.get(0).getItem().getDamageValue(), "desgaste");
			T.equal("Village", back.get(0).getItem().getTag().getString("Structure"), "ainda travado");
			back.get(0).discard();
			T.leave(p);
		});
	}

	@GameTest(template = T.EMPTY, batch = "olhoAprende")
	public static void olhoDouradoAprende(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CurioContent.GOLDEN_EYE.get()));
		p.setShiftKeyDown(true);
		final long start = System.currentTimeMillis();
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		OpenBlocks.LOG.info("OLHO: {} ms, estruturas {}, {}", System.currentTimeMillis() - start, h.getLevel().getServer().getWorldData().worldGenOptions().generateStructures(), p.getMainHandItem().getTag());
		T.equal(1, T.count(p, CurioContent.GOLDEN_EYE.get()), "continua na mão");
		T.leave(p);
		h.succeed();
	}

	private static ItemStack craft(GameTestHelper h, List<ItemStack> grid, List<ItemStack> remaining) {
		final CraftingContainer inv = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
			@Override
			public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player player) {
				return true;
			}
		}, 3, 3);
		for (int i = 0; i < grid.size(); i++)
			inv.setItem(i, grid.get(i));
		final CraftingRecipe recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, inv, h.getLevel()).orElse(null);
		if (recipe == null) return ItemStack.EMPTY;
		if (remaining != null) remaining.addAll(recipe.getRemainingItems(inv));
		return recipe.assemble(inv, h.getLevel().registryAccess());
	}

	private static ItemStack damaged(Item item, int damage) {
		final ItemStack stack = new ItemStack(item);
		stack.setDamageValue(damage);
		return stack;
	}

	@GameTest(template = T.EMPTY)
	public static void receitasEspeciais(GameTestHelper h) {
		final Item eye = CurioContent.GOLDEN_EYE.get();
		final ItemStack pearl = new ItemStack(Items.ENDER_PEARL);
		final ItemStack locked = damaged(eye, 35);
		GoldenEyeItem.lock(locked, "Mansion", BlockPos.ZERO);
		final ItemStack charged = craft(h, List.of(locked, pearl, pearl), null);
		T.equal(15, charged.getDamageValue(), "duas pérolas");
		T.equal("Mansion", charged.getTag().getString("Structure"), "mantém a estrutura");
		T.check(craft(h, List.of(damaged(eye, 15), pearl, pearl), null).isEmpty(), "pérolas demais");

		final ItemStack sword = namedSword();
		LoreFlimFlam.addLore(sword, LoreGenerator.generateLore("Fulano", "sword"));
		final CompoundTag display = sword.getTagElement("display");
		T.check(!display.getList("SillyLore", 8).isEmpty(), "história escrita");
		final ListTag lore = new ListTag();
		lore.add(StringTag.valueOf("\"x\""));
		display.put("Lore", lore);
		final List<ItemStack> remaining = new ArrayList<>();
		final Item eraser = CurioContent.EPIC_ERASER.get();
		T.check(ItemStack.matches(namedSword(), craft(h, List.of(damaged(eraser, 3), sword), remaining)), "apagou só a descrição");
		T.equal(4, remaining.get(0).getDamageValue(), "desgaste da borracha");
		remaining.clear();
		craft(h, List.of(damaged(eraser, 14), sword), remaining);
		T.check(remaining.get(0).isEmpty(), "último uso gasta a borracha");
		T.check(craft(h, List.of(new ItemStack(eraser), namedSword()), null).isEmpty(), "sem descrição não há receita");

		final ItemStack book = craft(h, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.EMERALD)), null);
		T.equal(1, net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(book).getOrDefault(CurioContent.FLIM_FLAM.get(), 0), "livro de falcatrua");
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void cursorClicaDeLonge(GameTestHelper h) {
		floor(h);
		final BlockPos lever = new BlockPos(6, 1, 5);
		h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		final ServerPlayer p = T.player(h, new BlockPos(1, 1, 1));
		T.useOn(h, p, new ItemStack(CurioContent.CURSOR.get()), lever, Direction.UP);
		T.check(p.getMainHandItem().getItem() instanceof CursorItem, "cursor na mão");
		// o clique normal na alavanca vem antes do item, então grava agachado
		h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		p.setShiftKeyDown(true);
		T.useOn(h, p, p.getMainHandItem(), lever, Direction.UP);
		p.setShiftKeyDown(false);
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(!h.getBlockState(lever).getValue(LeverBlock.POWERED), "sem XP não clica");
		XpUtils.addPlayerXP(p, 500);
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(h.getBlockState(lever).getValue(LeverBlock.POWERED), "clicou de longe");
		T.check(XpUtils.getPlayerXP(p) < 500 && XpUtils.getPlayerXP(p) > 460, "cobrou XP: " + XpUtils.getPlayerXP(p));
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tijolos(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		Config.soSerious = false;
		try {
			new ItemStack(CurioContent.TASTY_CLAY.get()).finishUsingItem(h.getLevel(), p);
			new ItemStack(CurioContent.TASTY_CLAY.get()).finishUsingItem(h.getLevel(), p);
			T.equal(2, BrickManager.getBricks(p), "argila comida");
			new BrickManager.BooPacket().handle(p);
			T.equal(1, T.dropped(h, Items.BRICK), "um tijolo");
			new BrickManager.BooPacket().handle(p);
			new BrickManager.BooPacket().handle(p);
			T.equal(2, T.dropped(h, Items.BRICK), "acabou a argila");
			T.equal(2, p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(CurioContent.BRICK_STAT.get())), "estatística");
			final var adv = p.server.getAdvancements().getAllAdvancements().stream().filter(a -> a.getId().getNamespace().equals("openblocks") && a.getId().getPath().endsWith("oops")).findFirst();
			T.check(adv.isPresent() && p.getAdvancements().getOrStartProgress(adv.get()).isDone(), "avanço");
		} finally {
			Config.soSerious = true;
		}
		new BrickManager.BooPacket().handle(p);
		T.equal(2, T.dropped(h, Items.BRICK), "desligado na configuração séria");
		T.leave(p);
		h.succeed();
	}

	// ---------------------------------------------------------------- encantamentos

	private static ItemStack armor(Item item, net.minecraft.world.item.enchantment.Enchantment ench, int level) {
		final ItemStack stack = new ItemStack(item);
		stack.enchant(ench, level);
		return stack;
	}

	@GameTest(template = T.EMPTY)
	public static void ultimoSuspiro(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.setItemSlot(EquipmentSlot.CHEST, armor(Items.IRON_CHESTPLATE, CurioContent.LAST_STAND.get(), 2));
		p.setItemSlot(EquipmentSlot.HEAD, armor(Items.IRON_HELMET, CurioContent.LAST_STAND.get(), 2));
		XpUtils.addPlayerXP(p, 200);
		// 50 * (1 - (20 - 25)) / 4 = 75
		p.hurt(p.damageSources().fellOutOfWorld(), 25);
		T.equal(1f, p.getHealth(), "meio coração");
		T.check(Math.abs(125 - XpUtils.getPlayerXP(p)) <= 1, "XP cobrada: " + XpUtils.getPlayerXP(p));
		p.setHealth(20);
		p.invulnerableTime = 0;
		p.hurt(p.damageSources().fellOutOfWorld(), 5);
		T.equal(15f, p.getHealth(), "dano comum passa");
		p.invulnerableTime = 0;
		p.hurt(p.damageSources().fellOutOfWorld(), 100);
		T.check(p.isDeadOrDying(), "sem XP bastante, morre");
		h.runAfterDelay(2, () -> {
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, batch = "explosao", timeoutTicks = 100)
	public static void encantamentoInstavel(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		p.setItemSlot(EquipmentSlot.FEET, armor(Items.IRON_BOOTS, CurioContent.EXPLOSIVE.get(), 2));
		p.setItemSlot(EquipmentSlot.CHEST, armor(Items.IRON_CHESTPLATE, CurioContent.EXPLOSIVE.get(), 1));
		p.getInventory().setItem(9, new ItemStack(Items.GUNPOWDER, 4));
		T.check(ForgeHooks.onLivingFall(p, 3, 1) != null, "queda pequena não ativa");
		T.equal(4, T.count(p, Items.GUNPOWDER), "pólvora");
		T.check(ForgeHooks.onLivingFall(p, 10, 1) == null, "queda anulada");
		T.equal(2, T.count(p, Items.GUNPOWDER), "duas pólvoras");
		T.equal(1, p.getItemBySlot(EquipmentSlot.FEET).getDamageValue(), "desgaste da bota");
		h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 0, 4));
		// a proteção de quem acabou de entrar dura 60 ticks
		h.runAfterDelay(65, () -> {
			final Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(5, 1, 4));
			final float before = z.getHealth();
			p.setHealth(20);
			p.hurt(p.damageSources().mobAttack(z), 1);
			T.equal(1, T.count(p, Items.GUNPOWDER), "uma pólvora na armadura");
			T.check(z.getHealth() < before, "o atacante se feriu");
			z.discard();
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void encantamentosDesligaveis(GameTestHelper h) {
		final ItemStack boots = new ItemStack(Items.IRON_BOOTS);
		T.check(CurioContent.EXPLOSIVE.get().canEnchant(boots) && CurioContent.LAST_STAND.get().canEnchant(boots), "armadura");
		T.check(!CurioContent.LAST_STAND.get().canEnchant(new ItemStack(Items.IRON_SWORD)), "espada não");
		T.check(CurioContent.FLIM_FLAM.get().canEnchant(new ItemStack(Items.BOW)) && !CurioContent.FLIM_FLAM.get().canApplyAtEnchantingTable(new ItemStack(Items.BOW)), "falcatrua no arco só na bigorna");
		Config.explosiveEnchantmentEnabled = false;
		try {
			T.check(!CurioContent.EXPLOSIVE.get().canEnchant(boots) && !CurioContent.EXPLOSIVE.get().isDiscoverable(), "desligado");
		} finally {
			Config.explosiveEnchantmentEnabled = true;
		}
		T.check(EnchantmentCategory.ARMOR.canEnchant(Items.IRON_BOOTS), "categoria");
		h.succeed();
	}

	private static boolean flimFlam(String name, ServerPlayer p) {
		final FlimFlam f = FlimFlamHandler.byName(name);
		T.check(f != null, "falcatrua " + name);
		return f.action.execute(p);
	}

	private static int inventoryTotal(ServerPlayer p) {
		int count = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++)
			count += p.getInventory().getItem(i).getCount();
		return count;
	}

	@GameTest(template = T.EMPTY, batch = "falcatruas")
	public static void falcatruasNaoPerdemItens(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		equip(p);
		p.setItemInHand(InteractionHand.MAIN_HAND, namedSword());
		final int before = inventoryTotal(p);
		T.check(flimFlam("inventory-shuffle", p), "embaralhar");
		T.equal(before, inventoryTotal(p), "embaralhar mantém tudo");
		for (int i = 0; i < 20; i++)
			flimFlam("disarm", p);
		T.equal(before, inventoryTotal(p) + ground(h).stream().mapToInt(ItemStack::getCount).sum(), "desarmar só joga no chão");
		h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h)).forEach(Entity::discard);

		T.check(flimFlam("useless-tool", p), "ferramenta inútil");
		final List<ItemStack> tool = ground(h);
		T.equal(1, tool.size(), "ferramenta no chão");
		T.check(tool.get(0).isEnchanted() && tool.get(0).getDamageValue() == tool.get(0).getMaxDamage(), "encantada e quase quebrada: " + tool.get(0));

		p.getInventory().clearContent();
		T.check(!flimFlam("bane", p) && !flimFlam("epic-lore", p) && !flimFlam("disarm", p), "nada a fazer de mãos vazias");
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		T.check(flimFlam("bane", p), "ruína dos artrópodes");
		T.equal(5, p.getMainHandItem().getEnchantmentLevel(Enchantments.BANE_OF_ARTHROPODS), "no balde");
		T.check(flimFlam("epic-lore", p) && p.getMainHandItem().getTagElement("display").contains(LoreFlimFlam.TAG_NAME), "história no item");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, batch = "falcatruas")
	public static void falcatruasNoMundo(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = T.player(h, MID);
		// bichos do terreno ou de uma execução anterior também poderiam ser sorteados
		h.getLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(45)).forEach(Entity::discard);
		final Sheep sheep = h.spawn(EntityType.SHEEP, new BlockPos(2, 1, 2));
		T.check(flimFlam("sheep-dye", p) && flimFlam("living-rename", p) && flimFlam("invisible-mobs", p) && flimFlam("sound", p), "ovelha, nome, invisível e som");
		T.check(sheep.hasCustomName(), "nome na ovelha");
		T.check(flimFlam("effect", p), "efeitos");
		T.equal(2, p.getActiveEffects().size(), "dois efeitos");
		p.removeAllEffects();
		T.check(flimFlam("snowballs", p), "bolas de neve");
		final List<Snowball> balls = h.getLevel().getEntitiesOfClass(Snowball.class, T.area(h).inflate(4));
		T.equal(200, balls.size(), "duzentas");
		balls.forEach(Entity::discard);
		T.check(flimFlam("creepers", p), "creepers");
		final List<Creeper> creepers = h.getLevel().getEntitiesOfClass(Creeper.class, T.area(h).inflate(15), Creeper::isPowered);
		// alguns podem nascer em chunks vizinhos ainda não carregados
		T.check(creepers.size() >= 8 && creepers.size() <= 15, "até quinze: " + creepers.size());
		final CompoundTag tag = new CompoundTag();
		creepers.get(0).addAdditionalSaveData(tag);
		T.check(tag.getByte("ExplosionRadius") == 0 && creepers.get(0).isPowered(), "inofensivos e carregados");
		creepers.forEach(Entity::discard);
		T.check(flimFlam("squid", p) && flimFlam("mount", p), "lula e montaria");
		T.check(p.isPassenger(), "montado");
		p.stopRiding();
		p.connection.teleport(h.absoluteVec(Vec3.atBottomCenterOf(MID)).x, h.absolutePos(MID).getY(), h.absoluteVec(Vec3.atBottomCenterOf(MID)).z, 0, 0);
		T.check(flimFlam("encase", p), "caixa");
		h.assertBlockPresent(Blocks.DIRT, MID.east());
		h.assertBlockPresent(Blocks.DIRT, MID.above(2));
		T.check(flimFlam("teleport", p), "pérola");
		// acima do terreno natural do mundo de teste
		p.setPos(p.getX(), 150, p.getZ());
		final BlockPos sky = BlockPos.containing(p.getX(), 300, p.getZ());
		// o mundo de teste é reaproveitado: tira o gelo da execução anterior
		for (BlockPos pos : BlockPos.betweenClosed(sky.offset(-1, -1, -1), sky.offset(1, 1, 1)))
			h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		T.check(flimFlam("skyblock", p), "ilha no céu");
		T.check(p.getY() > 290, "no alto: " + p.getY());
		T.check(h.getLevel().getBlockState(p.blockPosition().below()).is(Blocks.ICE) || h.getLevel().getBlockState(p.blockPosition().below(2)).is(Blocks.ICE), "gelo embaixo");
		h.getLevel().getEntities((Entity)null, T.area(h).inflate(10), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void azarEntregaFalcatrua(GameTestHelper h) {
		final ServerPlayer p = T.player(h, MID);
		p.getInventory().setItem(0, new ItemStack(Items.WATER_BUCKET));
		final String[] list = Config.flimFlamList;
		T.equal(-40, FlimFlamHandler.modifyLuck(p, -40), "sorte");
		// a história só exige azar de 10
		Config.flimFlamList = new String[] { "epic-lore" };
		Config.flimFlamWhitelist = true;
		FlimFlamHandler.reloadList();
		try {
			FlimFlamHandler.forceNext(p);
			FlimFlamHandler.deliverKarma(p);
		} finally {
			Config.flimFlamList = list;
			Config.flimFlamWhitelist = false;
			FlimFlamHandler.reloadList();
		}
		T.check(p.getMainHandItem().getTagElement("display") != null, "história escrita");
		T.equal(-30, FlimFlamHandler.getLuck(p), "azar gasto");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 100)
	public static void espadaDeFalcatruaTiraSorte(GameTestHelper h) {
		final ServerPlayer a = T.player(h, MID), b = T.player(h, MID.east(2));
		a.setItemInHand(InteractionHand.MAIN_HAND, armor(Items.IRON_SWORD, CurioContent.FLIM_FLAM.get(), 2));
		h.runAfterDelay(65, () -> {
			// o servidor de teste não permite combate entre jogadores
			ForgeHooks.onLivingHurt(b, b.damageSources().playerAttack(a), 1);
			final int luck = FlimFlamHandler.getLuck(b);
			T.check(luck <= -2 && luck >= -40, "azar da vítima: " + luck);
			T.equal(0, FlimFlamHandler.getLuck(a), "sorte do atacante");
			T.leave(a);
			T.leave(b);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void geradorDeHistorias(GameTestHelper h) {
		for (int i = 0; i < 300; i++) {
			T.check(!LoreGenerator.generateLore("a", "b").isBlank(), "história");
			T.check(!LoreGenerator.generateName().isBlank(), "nome");
		}
		h.succeed();
	}
}
