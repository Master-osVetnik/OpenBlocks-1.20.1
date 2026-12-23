package openblocks.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import openblocks.OpenBlocks;
import openblocks.building.BuilderGuideBlockEntity;
import openblocks.building.BuildingContent;
import openblocks.building.CartographerEntity;
import openblocks.building.CraneRegistry;
import openblocks.building.DonationStationBlockEntity;
import openblocks.building.DonationUrls;
import openblocks.building.EmptyMapItem;
import openblocks.building.GuideBlock;
import openblocks.building.GuideBlockEntity;
import openblocks.building.GuideBlockEntity.HalfAxis;
import openblocks.building.GuideButtons;
import openblocks.building.GuideOrientation;
import openblocks.building.GuideShape;
import openblocks.building.HeightMapData;
import openblocks.building.HeightMapItem;
import openblocks.building.HeightMaps;
import openblocks.building.MagnetEntity;
import openblocks.building.MountedBlockEntity;
import openblocks.building.ProjectorBlock;
import openblocks.building.ProjectorBlockEntity;

@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class BuildingTests {
	private static final BlockPos BASE = new BlockPos(4, 4, 4);

	// ---- guias

	private static void sizes(GuideBlockEntity guide, int size) {
		for (HalfAxis axis : HalfAxis.values())
			guide.setSize(axis, size);
	}

	@GameTest(template = T.EMPTY)
	public static void guiaFormasEOrientacoes(GameTestHelper h) {
		h.setBlock(BASE, BuildingContent.GUIDE.get());
		final GuideBlockEntity guide = T.be(h, BASE);
		sizes(guide, 3);
		guide.setSize(HalfAxis.POS_Y, 5);
		final StringBuilder counts = new StringBuilder();
		for (GuideShape shape : GuideShape.values()) {
			guide.setMode(shape);
			final List<BlockPos> coords = guide.getShape();
			counts.append(shape).append('=').append(coords.size()).append(' ');
			T.check(!coords.isEmpty(), shape + " vazia");
			T.equal(coords.size(), new HashSet<>(coords).size(), shape + ": posições repetidas");
			for (BlockPos p : coords)
				T.check(!p.equals(BlockPos.ZERO) && Math.abs(p.getX()) <= 3 && p.getY() >= -3 && p.getY() <= 5 && Math.abs(p.getZ()) <= 3, shape + ": fora dos limites " + p);
		}
		OpenBlocks.LOG.info("Formas do guia: {}", counts);
		final Set<BlockPos> upright = new HashSet<>(guide.getShape());
		for (GuideOrientation o : GuideOrientation.values()) {
			h.setBlock(BASE, h.getBlockState(BASE).setValue(GuideBlock.ORIENTATION, o));
			final Set<BlockPos> expected = new HashSet<>();
			upright.forEach(p -> expected.add(o.toWorld(p)));
			T.equal(expected, new HashSet<>(T.<GuideBlockEntity>be(h, BASE).getShape()), "forma girada " + o);
		}
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void guiaBotoesESalvar(GameTestHelper h) {
		h.setBlock(BASE, BuildingContent.GUIDE.get());
		final ServerPlayer p = T.player(h, BASE.south(3));
		GuideBlockEntity guide = T.be(h, BASE);
		for (GuideButtons.Button b : GuideButtons.ALL) {
			final Vec3 center = b.box().getCenter();
			T.equal(b.name(), GuideButtons.find(center).name(), "botão em " + center);
		}
		guide.onCommand(p, "inc_pos_x");
		guide.onCommand(p, "copy_pos_x");
		guide.onCommand(p, "dec_neg_z");
		guide.onCommand(p, "inc_mode");
		T.equal(9, guide.size(HalfAxis.POS_X), "aumentar");
		T.equal(9, guide.size(HalfAxis.NEG_X), "copiar");
		T.equal(7, guide.size(HalfAxis.NEG_Z), "diminuir");
		final GuideShape mode = guide.getMode();
		T.check(mode != GuideShape.SPHERE, "trocar forma");
		T.useOn(h, p, new ItemStack(Items.RED_DYE, 3), BASE, Direction.UP);
		final int color = guide.getColor();
		T.check(color != 0xFFFFFF && p.getMainHandItem().getCount() == 3, "corante muda a cor sem ser gasto");
		final List<BlockPos> shape = guide.getShape();
		final GuideBlockEntity copy = T.reload(guide);
		T.check(copy.size(HalfAxis.NEG_Z) == 7 && copy.getMode() == mode && copy.getColor() == color && copy.getShape().equals(shape), "salvar no mundo");
		// o item quebrado leva as medidas
		final ItemStack drop = Block.getDrops(h.getBlockState(BASE), h.getLevel(), h.absolutePos(BASE), guide, p, new ItemStack(Items.DIAMOND_PICKAXE)).get(0);
		h.setBlock(BASE, Blocks.STONE);
		T.useOn(h, p, drop, BASE, Direction.UP);
		guide = T.be(h, BASE.above());
		T.check(guide.size(HalfAxis.NEG_Z) == 7 && guide.getMode() == mode && guide.getColor() == color, "salvar no item");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void guiaAprimoradoGastaOQueColoca(GameTestHelper h) {
		h.setBlock(BASE, BuildingContent.BUILDER_GUIDE.get());
		final ServerPlayer p = T.player(h, BASE.south(3).below(3));
		final BuilderGuideBlockEntity guide = T.be(h, BASE);
		sizes(guide, 2);
		final List<BlockPos> shape = guide.getShape();
		final int before = 64;
		T.useOn(h, p, new ItemStack(Items.DIRT, before), BASE, Direction.UP);
		for (BlockPos pos : shape)
			h.assertBlockNotPresent(Blocks.DIRT, BASE.offset(pos));
		h.setBlock(BASE.above(), Blocks.AIR);
		h.setBlock(BASE.below(), Blocks.REDSTONE_BLOCK);
		T.check(guide.isActive(), "sinal de redstone");
		int placed = 0;
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, before));
		for (int i = 0; i < 20; i++) {
			T.useOn(h, p, p.getMainHandItem(), BASE, Direction.UP);
			placed = (int)shape.stream().filter(c -> h.getBlockState(BASE.offset(c)).is(Blocks.DIRT)).count();
			T.equal(i + 1, placed, "um bloco por clique");
			T.equal(before - placed, p.getMainHandItem().getCount(), "blocos gastos");
			h.assertBlockPresent(Blocks.DIRT, BASE.offset(shape.get(i)));
		}
		// acabou o item: nada mais é colocado
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 1));
		T.useOn(h, p, p.getMainHandItem(), BASE, Direction.UP);
		T.check(p.getMainHandItem().isEmpty(), "último item gasto");
		T.useOn(h, p, ItemStack.EMPTY, BASE, Direction.UP);
		T.equal(21L, shape.stream().filter(c -> h.getBlockState(BASE.offset(c)).is(Blocks.DIRT)).count(), "total colocado");
		T.leave(p);
		h.succeed();
	}

	// ---- vila

	@GameTest(template = T.EMPTY, timeoutTicks = 100)
	public static void marcadorDeVila(GameTestHelper h) {
		final BlockPos marker = new BlockPos(1, 1, 1);
		h.setBlock(marker, BuildingContent.VILLAGE_HIGHLIGHTER.get());
		h.setBlock(new BlockPos(4, 0, 4), Blocks.STONE);
		h.setBlock(new BlockPos(4, 1, 4), Blocks.BELL);
		h.setBlock(new BlockPos(6, 1, 6), Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.NORTH));
		h.setBlock(new BlockPos(6, 1, 7), Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH));
		h.startSequence()
				.thenExecuteAfter(15, () -> T.equal(15, h.getLevel().getSignal(h.absolutePos(marker), Direction.NORTH), "cama sobrando"))
				.thenExecute(() -> h.spawn(EntityType.VILLAGER, new BlockPos(3, 1, 6)))
				.thenExecuteAfter(15, () -> T.equal(0, h.getLevel().getSignal(h.absolutePos(marker), Direction.NORTH), "vila cheia"))
				.thenSucceed();
	}

	// ---- guindaste

	private static final BlockPos CHEST = new BlockPos(4, 1, 5);

	private static void floor(GameTestHelper h) {
		for (int x = 0; x < 9; x++)
			for (int z = 0; z < 9; z++)
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
	}

	private static ChestBlockEntity fullChest(GameTestHelper h, BlockPos pos) {
		h.setBlock(pos, Blocks.CHEST);
		final ChestBlockEntity chest = T.be(h, pos);
		for (int i = 0; i < 27; i++)
			chest.setItem(i, new ItemStack(Items.DIAMOND, i + 1));
		chest.setCustomName(net.minecraft.network.chat.Component.literal("carga"));
		return chest;
	}

	private static final int DIAMONDS = 27 * 28 / 2;

	private static ServerPlayer craneOperator(GameTestHelper h) {
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 3));
		p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BuildingContent.CRANE_BACKPACK.get()));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildingContent.CRANE_CONTROL.get()));
		return p;
	}

	private static MagnetEntity magnet(ServerPlayer p) {
		final MagnetEntity magnet = CraneRegistry.getMagnet(p);
		T.check(magnet != null, "sem imã");
		return magnet;
	}

	private static List<MountedBlockEntity> mounted(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(MountedBlockEntity.class, T.area(h));
	}

	/** O baú inteiro está em exatamente um lugar do mundo, com tudo dentro, e nada caiu no chão. */
	private static void assertChestBack(GameTestHelper h) {
		T.equal(0, mounted(h).size(), "blocos ainda soltos");
		int chests = 0;
		final AABB area = T.area(h);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ)))
			if (h.getLevel().getBlockEntity(pos) instanceof ChestBlockEntity chest) {
				chests++;
				for (int i = 0; i < 27; i++)
					T.check(chest.getItem(i).is(Items.DIAMOND) && chest.getItem(i).getCount() == i + 1, "slot " + i + ": " + chest.getItem(i));
				T.equal("carga", chest.getName().getString(), "nome do baú");
			}
		T.equal(1, chests, "baús no mundo");
		T.equal(0, T.dropped(h, Items.DIAMOND) + T.dropped(h, Items.CHEST), "itens no chão");
	}

	/** Pega o baú, espera, solta do jeito pedido e confere. */
	private static void carry(GameTestHelper h, Consumer<ServerPlayer> release) {
		floor(h);
		fullChest(h, CHEST);
		final ServerPlayer p = craneOperator(h);
		final boolean[] gone = new boolean[1];
		h.onEachTick(() -> {
			if (!gone[0]) p.doTick();
		});
		h.startSequence()
				.thenExecuteAfter(5, () -> {
					magnet(p);
					p.swing(InteractionHand.MAIN_HAND);
					h.assertBlockPresent(Blocks.AIR, CHEST);
					T.equal(1, mounted(h).size(), "bloco no imã");
					T.check(magnet(p).isLocked(), "imã ocupado");
					T.equal(0, T.dropped(h, Items.DIAMOND), "nada cai ao erguer");
				})
				.thenExecuteAfter(10, () -> {
					T.equal(DIAMONDS, mounted(h).get(0).getBlockEntityData().getList("Items", 10).stream().mapToInt(t -> ((CompoundTag)t).getByte("Count")).sum(), "carga");
					gone[0] = true;
					release.accept(p);
				})
				.thenExecuteAfter(8, () -> {
					assertChestBack(h);
					if (!p.hasDisconnected()) T.leave(p);
				})
				.thenSucceed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteCarregaBau(GameTestHelper h) {
		carry(h, p -> {
			// anda para o lado e solta
			p.setPos(p.getX() - 2, p.getY(), p.getZ());
			for (int i = 0; i < 40; i++)
				magnet(p).tick();
			p.swing(InteractionHand.MAIN_HAND);
			T.check(!magnet(p).isLocked(), "imã livre");
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteDonoSai(GameTestHelper h) {
		carry(h, T::leave);
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteDonoMorre(GameTestHelper h) {
		carry(h, p -> p.hurt(p.damageSources().genericKill(), 1000));
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteTiraMochila(GameTestHelper h) {
		carry(h, p -> p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteSemEspacoProcuraPerto(GameTestHelper h) {
		carry(h, p -> {
			final BlockPos at = mounted(h).get(0).blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 2, 1)))
				if (h.getLevel().isEmptyBlock(pos)) h.getLevel().setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
			// apertar o botão não solta dentro de um bloco
			p.swing(InteractionHand.MAIN_HAND);
			T.check(magnet(p).isLocked(), "não solta sem espaço");
			mounted(h).get(0).hurt(p.damageSources().generic(), 5);
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 80)
	public static void guindasteSalvoComCarga(GameTestHelper h) {
		carry(h, p -> {
			// o mundo é salvo com o imã carregado e reaberto sem o dono
			final MagnetEntity magnet = magnet(p);
			final CompoundTag saved = new CompoundTag();
			T.check(magnet.save(saved), "imã salvo");
			mounted(h).forEach(Entity::discard);
			magnet.discard();
			T.leave(p);
			final ServerLevel level = h.getLevel();
			final Entity loaded = EntityType.loadEntityRecursive(saved, level, e -> e);
			T.check(level.tryAddFreshEntityWithPassengers(loaded), "imã recarregado");
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 60)
	public static void guindasteCaboEEntidade(GameTestHelper h) {
		floor(h);
		final ServerPlayer p = craneOperator(h);
		final Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(4, 1, 5));
		h.onEachTick(p::doTick);
		h.startSequence()
				.thenExecuteAfter(5, () -> {
					final double before = CraneRegistry.getData(p, true).length;
					p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
					T.check(p.isUsingItem(), "segurando o controle");
					CraneRegistry.getData(p, true).isExtending = true;
					T.equal(0.25, before, "cabo recolhido");
				})
				.thenExecuteAfter(5, () -> {
					T.check(CraneRegistry.getData(p, true).length > 0.5, "cabo desce");
					p.stopUsingItem();
					p.swing(InteractionHand.MAIN_HAND);
					T.check(sheep.getVehicle() == magnet(p), "ovelha no imã");
				})
				.thenExecuteAfter(10, () -> p.swing(InteractionHand.MAIN_HAND))
				.thenExecuteAfter(2, () -> {
					T.check(sheep.isAlive() && sheep.getVehicle() == null, "ovelha solta");
					T.leave(p);
				})
				.thenSucceed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 60)
	public static void guindasteBlocoSimples(GameTestHelper h) {
		floor(h);
		h.setBlock(CHEST, Blocks.OAK_PLANKS);
		final ServerPlayer p = craneOperator(h);
		h.onEachTick(p::doTick);
		h.startSequence()
				.thenExecuteAfter(5, () -> p.swing(InteractionHand.MAIN_HAND))
				.thenExecuteAfter(10, () -> {
					T.equal(1, mounted(h).size(), "bloco no imã");
					mounted(h).get(0).hurt(p.damageSources().generic(), 1);
				})
				.thenExecuteAfter(3, () -> {
					T.equal(0, mounted(h).size(), "entidade some");
					h.assertBlockPresent(Blocks.AIR, CHEST);
					T.equal(1, T.dropped(h, Items.OAK_PLANKS), "vira um item");
					T.leave(p);
				})
				.thenSucceed();
	}

	// ---- mapas

	@GameTest(template = T.EMPTY)
	public static void mapaSalvaDados(GameTestHelper h) {
		final HeightMapData data = new HeightMapData();
		data.centerX = -160;
		data.centerZ = 48;
		data.scale = 2;
		data.layers = new HeightMapData.Layer[] { new HeightMapData.Layer(), new HeightMapData.Layer() };
		data.layers[0].alpha = 255;
		data.layers[0].heights[77] = 319;
		data.layers[0].heights[78] = -60;
		data.layers[0].colors[77] = (byte)MapColor.DIAMOND.id;
		data.layers[1].alpha = 128;
		data.layers[1].colors[4095] = (byte)MapColor.WATER.id;
		final HeightMapData copy = HeightMapData.load(data.save(new CompoundTag()));
		T.check(copy.centerX == -160 && copy.centerZ == 48 && copy.scale == 2 && copy.layers.length == 2, "cabeçalho");
		T.check(copy.layers[0].heights[77] == 319 && copy.layers[0].heights[78] == -60 && copy.layers[0].alpha == 255 && copy.layers[1].alpha == 128, "alturas");
		T.check(copy.layers[0].colors[77] == MapColor.DIAMOND.id && copy.layers[1].colors[4095] == MapColor.WATER.id, "cores");
		final int a = HeightMaps.createNewMap(h.getLevel(), 1), b = HeightMaps.createNewMap(h.getLevel(), 0);
		T.check(a != b && HeightMaps.getServer(h.getLevel(), a).scale == 1, "ids próprios");
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 160)
	public static void cartografoMapeiaEGuarda(GameTestHelper h) {
		floor(h);
		// na superfície: o mundo dos testes pode ter um morro por cima da estrutura
		final BlockPos gold = h.getLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, h.absolutePos(new BlockPos(4, 0, 4)));
		h.getLevel().setBlockAndUpdate(gold, Blocks.GOLD_BLOCK.defaultBlockState());
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 4));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildingContent.CARTOGRAPHER.get()));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(p.getMainHandItem().isEmpty(), "item gasto");
		final CartographerEntity first = h.getLevel().getEntitiesOfClass(CartographerEntity.class, T.area(h)).get(0);
		p.setItemInHand(InteractionHand.MAIN_HAND, EmptyMapItem.create(0));
		p.setShiftKeyDown(true);
		first.interact(p, InteractionHand.MAIN_HAND);
		T.check(p.getMainHandItem().isEmpty() && first.isMapping(), "mapa entregue");
		final int mapId = HeightMapItem.getMapId(first.getMapItem());
		h.startSequence()
				.thenExecuteAfter(40, () -> {
					T.check(!first.getProgress().isEmpty(), "progresso");
					first.hurt(p.damageSources().playerAttack(p), 1);
					T.check(first.isRemoved(), "vira item");
					T.equal(1, T.dropped(h, BuildingContent.CARTOGRAPHER.get()), "um item");
					final ItemStack stack = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, T.area(h), e -> e.getItem().is(BuildingContent.CARTOGRAPHER.get())).get(0).getItem().copy();
					p.setItemInHand(InteractionHand.MAIN_HAND, stack);
					p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
					final CartographerEntity again = h.getLevel().getEntitiesOfClass(CartographerEntity.class, T.area(h)).get(0);
					T.equal(mapId, HeightMapItem.getMapId(again.getMapItem()), "mapa guardado no item");
					T.equal(first.getProgress(), again.getProgress(), "progresso guardado no item");
					T.check(again.isMapping(), "continua mapeando");
					// devolve o mapa com a mão vazia
					p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					p.setShiftKeyDown(true);
					again.interact(p, InteractionHand.MAIN_HAND);
					T.equal(mapId, HeightMapItem.getMapId(p.getMainHandItem()), "mapa devolvido");
					T.check(again.getMapItem().isEmpty() && !again.isMapping(), "cartógrafo vazio");
					again.discard();
					final HeightMapData data = HeightMaps.getServer(h.getLevel(), mapId);
					int cells = 0;
					for (byte c : data.layers[HeightMapData.LAYER_TERRAIN].colors)
						if (c != 0) cells++;
					T.check(cells > 0, "terreno desenhado");
					final int index = (gold.getZ() - data.centerZ + 32) * 64 + gold.getX() - data.centerX + 32;
					T.equal((byte)MapColor.GOLD.id, data.layers[0].colors[index], "cor no lugar certo");
					T.equal((short)gold.getY(), data.layers[0].heights[index], "altura");
					h.getLevel().removeBlock(gold, false);
					T.leave(p);
				})
				.thenSucceed();
	}

	private static CraftingContainer grid(ItemStack... stacks) {
		final CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
			@Override
			public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player player) {
				return true;
			}

			@Override
			public void slotsChanged(net.minecraft.world.Container container) {}
		}, 3, 3);
		for (int i = 0; i < stacks.length; i++)
			grid.setItem(i, stacks[i]);
		return grid;
	}

	private static ItemStack craft(GameTestHelper h, ItemStack... stacks) {
		final CraftingContainer grid = grid(stacks);
		return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).map((CraftingRecipe r) -> r.assemble(grid, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
	}

	@GameTest(template = T.EMPTY)
	public static void mapaReceitas(GameTestHelper h) {
		final ItemStack map = HeightMapItem.create(HeightMaps.createNewMap(h.getLevel(), 1));
		final ItemStack copies = craft(h, map.copy(), EmptyMapItem.create(1));
		T.check(copies.getCount() == 2 && HeightMapItem.getMapId(copies) == HeightMapItem.getMapId(map), "copiar");
		T.check(craft(h, map.copy(), EmptyMapItem.create(0)).isEmpty(), "escala diferente não copia");
		final ItemStack e = ItemStack.EMPTY, m = new ItemStack(BuildingContent.MAP_MEMORY.get());
		T.equal(3, EmptyMapItem.getScale(craft(h, e, m, e, m, EmptyMapItem.create(2), m, e, m, e)), "ampliar");
		T.check(craft(h, e, m, e, m, EmptyMapItem.create(4), m, e, m, e).isEmpty(), "escala máxima");
		T.check(craft(h, new ItemStack(Items.DIAMOND), m, e, m, EmptyMapItem.create(2), m, e, m, e).isEmpty(), "não engole outros itens");
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void projetorSlotDoMapa(GameTestHelper h) {
		h.setBlock(BASE, BuildingContent.PROJECTOR.get());
		final ProjectorBlockEntity projector = T.be(h, BASE);
		final IItemHandler items = projector.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
		T.equal(1, items.insertItem(0, new ItemStack(Items.DIRT), false).getCount(), "só aceita mapas");
		T.equal(2, items.insertItem(0, EmptyMapItem.create(2).copyWithCount(3), false).getCount(), "um mapa por vez");
		final int id = projector.getMapId();
		T.check(id >= 0 && HeightMaps.getServer(h.getLevel(), id).scale == 2, "mapa vazio vira mapa de relevo");
		h.assertBlockProperty(BASE, ProjectorBlock.ACTIVE, true);
		T.equal(10, h.getBlockState(BASE).getLightEmission(h.getLevel(), h.absolutePos(BASE)), "luz");
		projector.rotate(-1);
		final ProjectorBlockEntity copy = T.reload(projector);
		T.check(copy.getMapId() == id && copy.getRotation() == 3, "salvo");
		final ItemStack out = items.extractItem(0, 1, false);
		T.equal(id, HeightMapItem.getMapId(out), "retirado");
		h.assertBlockProperty(BASE, ProjectorBlock.ACTIVE, false);
		items.insertItem(0, out, false);
		h.setBlock(BASE, Blocks.AIR);
		h.assertBlockPresent(Blocks.AIR, BASE);
		T.equal(1, T.dropped(h, BuildingContent.HEIGHT_MAP.get()), "mapa cai ao quebrar");
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void porquinhoSlotEAutores(GameTestHelper h) {
		h.setBlock(BASE, BuildingContent.DONATION_STATION.get());
		final DonationStationBlockEntity station = T.be(h, BASE);
		final ItemStack stack = new ItemStack(BuildingContent.BEAM.get(), 5);
		station.inventory.setStackInSlot(0, stack.copy());
		T.equal(5, T.reload(station).inventory.getStackInSlot(0).getCount(), "salvo");
		T.equal("OpenBlocks", DonationUrls.findMod(stack).getModInfo().getDisplayName(), "mod");
		T.check(DonationUrls.getAuthors(DonationUrls.findMod(stack)).contains("Boq"), "autores: " + DonationUrls.getAuthors(DonationUrls.findMod(stack)));
		T.check(DonationUrls.findMod(new ItemStack(Items.STONE)) == null, "item do jogo");
		h.setBlock(BASE, Blocks.AIR);
		T.equal(5, T.dropped(h, BuildingContent.BEAM.get()), "devolvido ao quebrar");
		h.succeed();
	}

	// ---- livro

	@GameTest(template = T.EMPTY)
	public static void livroUmaVez(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE);
		// T.player limpa o inventário depois da entrada; a marca precisa ter ficado
		T.equal(0, T.count(p, BuildingContent.INFO_BOOK.get()), "inventário limpo");
		new EntityJoin(p).fire(h);
		T.equal(0, T.count(p, BuildingContent.INFO_BOOK.get()), "não ganha outro");
		p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove("OpenBlocks");
		new EntityJoin(p).fire(h);
		T.equal(1, T.count(p, BuildingContent.INFO_BOOK.get()), "ganha o primeiro");
		new EntityJoin(p).fire(h);
		T.equal(1, T.count(p, BuildingContent.INFO_BOOK.get()), "só uma vez");
		T.leave(p);
		h.succeed();
	}

	private record EntityJoin(ServerPlayer player) {
		void fire(GameTestHelper h) {
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new EntityJoinLevelEvent(player, h.getLevel()));
		}
	}
}
