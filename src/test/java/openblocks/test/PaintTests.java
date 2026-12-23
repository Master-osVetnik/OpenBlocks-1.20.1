package openblocks.test;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.paint.CanvasBlock;
import openblocks.paint.CanvasBlockEntity;
import openblocks.paint.CrayonGlassesItem;
import openblocks.paint.DrawingTableBlockEntity;
import openblocks.paint.DrawingTableMenu;
import openblocks.paint.GlyphEntity;
import openblocks.paint.GlyphItem;
import openblocks.paint.ImaginaryBlockEntity;
import openblocks.paint.ImaginaryItem;
import openblocks.paint.PaintBrushItem;
import openblocks.paint.PaintCanBlockEntity;
import openblocks.paint.PaintCanItem;
import openblocks.paint.PaintContent;
import openblocks.paint.PaintMixerBlockEntity;
import openblocks.paint.PaintMixerMenu;
import openblocks.paint.SkyBlock;
import openblocks.paint.StencilItem;
import openblocks.paint.StencilPattern;

@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class PaintTests {
	private static final BlockPos BASE = new BlockPos(4, 1, 4);
	private static final int RED = 0xD04020;

	private static ItemStack brush(int color) {
		final ItemStack stack = new ItemStack(PaintContent.PAINTBRUSH.get());
		PaintBrushItem.setColor(stack, color);
		return stack;
	}

	private static void paint(GameTestHelper h, ServerPlayer p, BlockPos pos, Direction side) {
		T.check(T.useOn(h, p, brush(RED), pos, side).consumesAction(), "o pincel deveria pintar " + h.getBlockState(pos));
	}

	private static ItemStack squeegee() {
		return new ItemStack(PaintContent.SQUEEGEE.get());
	}

	private static void breakBlock(GameTestHelper h, ServerPlayer p, BlockPos pos, ItemStack tool) {
		p.setItemInHand(InteractionHand.MAIN_HAND, tool);
		T.check(p.gameMode.destroyBlock(h.absolutePos(pos)), "não quebrou");
	}

	private static int allDrops(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, T.area(h)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	// ---- lona

	@GameTest(template = T.EMPTY)
	public static void lonaConverteERestaura(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		final BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.WATERLOGGED, true);
		for (BlockState original : List.of(Blocks.STONE.defaultBlockState(), Blocks.GLASS.defaultBlockState(), stairs, Blocks.OAK_LOG.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState())) {
			h.setBlock(BASE, original);
			paint(h, p, BASE, Direction.NORTH);
			paint(h, p, BASE, Direction.UP);
			final Block expected = original.canOcclude() && original.isCollisionShapeFullBlock(h.getLevel(), h.absolutePos(BASE))? PaintContent.CANVAS.get() : PaintContent.CANVAS_GLASS.get();
			h.assertBlockPresent(expected, BASE);
			final BlockPos abs = h.absolutePos(BASE);
			final BlockState canvas = h.getBlockState(BASE);
			T.equal(original.getLightEmission(), canvas.getLightEmission(h.getLevel(), abs), "luz de " + original);
			T.equal(original.getFluidState().isEmpty(), canvas.getFluidState().isEmpty(), "água de " + original);
			T.equal(original.getCollisionShape(h.getLevel(), abs).bounds(), canvas.getCollisionShape(h.getLevel(), abs).bounds(), "forma de " + original);
			T.useOn(h, p, squeegee(), BASE, Direction.NORTH);
			h.assertBlockPresent(expected, BASE);
			T.useOn(h, p, squeegee(), BASE, Direction.UP);
			T.equal(original, h.getBlockState(BASE), "bloco restaurado");
		}
		T.equal(0, allDrops(h), "itens no chão");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void lonaQuebradaSoltaOBlocoCerto(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, Blocks.STONE);
		paint(h, p, BASE, Direction.UP);
		breakBlock(h, p, BASE, new ItemStack(Items.DIAMOND_PICKAXE));
		T.equal(1, T.dropped(h, Items.COBBLESTONE), "pedregulho");
		h.setBlock(BASE, Blocks.OAK_PLANKS);
		paint(h, p, BASE, Direction.UP);
		breakBlock(h, p, BASE, ItemStack.EMPTY);
		T.equal(1, T.dropped(h, Items.OAK_PLANKS), "tábua");
		h.setBlock(BASE, Blocks.DIAMOND_ORE);
		paint(h, p, BASE, Direction.UP);
		breakBlock(h, p, BASE, new ItemStack(Items.IRON_PICKAXE));
		T.equal(1, T.dropped(h, Items.DIAMOND), "diamante");
		h.setBlock(BASE, PaintContent.CANVAS.get());
		paint(h, p, BASE, Direction.UP);
		breakBlock(h, p, BASE, ItemStack.EMPTY);
		T.equal(1, T.dropped(h, PaintContent.CANVAS.get().asItem()), "lona comum");
		// quebra sem jogador, como faria outra máquina
		h.setBlock(BASE, Blocks.BRICKS);
		paint(h, p, BASE, Direction.UP);
		h.getLevel().destroyBlock(h.absolutePos(BASE), true);
		T.equal(1, T.dropped(h, Items.BRICKS), "tijolos");
		T.equal(5, allDrops(h), "total de itens");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void lonaNuncaConverteBlocoComDados(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
		T.<ChestBlockEntity>be(h, BASE).setItem(0, new ItemStack(Items.DIAMOND, 7));
		for (Block b : List.of(Blocks.FURNACE, Blocks.HOPPER, Blocks.SPAWNER, Blocks.WATER, Blocks.LAVA)) {
			h.setBlock(BASE.above(3), b);
			p.setShiftKeyDown(true);
			T.useOn(h, p, brush(RED), BASE.above(3), Direction.NORTH);
			T.useOn(h, p, StencilItem.create(StencilPattern.CREEPER_FACE, 1), BASE.above(3), Direction.NORTH);
			h.assertBlockPresent(b, BASE.above(3));
		}
		T.useOn(h, p, brush(RED), BASE, Direction.NORTH);
		final ItemStack stencil = StencilItem.create(StencilPattern.CREEPER_FACE, 1);
		T.useOn(h, p, stencil, BASE, Direction.NORTH);
		h.assertBlockPresent(Blocks.CHEST, BASE);
		T.equal(7, T.<ChestBlockEntity>be(h, BASE).getItem(0).getCount(), "diamantes no baú");
		T.equal(1, p.getMainHandItem().getCount(), "estêncil não gasto");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void lonaNaoDerrubaTochaVizinha(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(3, 0, 3));
		h.setBlock(BASE, Blocks.STONE);
		h.setBlock(BASE.above(), Blocks.TORCH);
		h.setBlock(BASE.east(), Blocks.OAK_FENCE);
		h.setBlock(BASE.west(), Blocks.REDSTONE_BLOCK);
		paint(h, p, BASE, Direction.NORTH);
		h.assertBlockPresent(Blocks.TORCH, BASE.above());
		paint(h, p, BASE.west(), Direction.NORTH);
		T.equal(15, h.getLevel().getSignal(h.absolutePos(BASE.west()), Direction.WEST), "sinal do bloco de redstone pintado");
		T.useOn(h, p, squeegee(), BASE, Direction.NORTH);
		h.assertBlockPresent(Blocks.STONE, BASE);
		h.assertBlockPresent(Blocks.TORCH, BASE.above());
		T.equal(0, allDrops(h), "itens no chão");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void lonaSalvaERecarrega(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, Blocks.OAK_STAIRS);
		T.useOn(h, p, StencilItem.create(StencilPattern.MUSIC, 1), BASE, Direction.UP);
		paint(h, p, BASE, Direction.UP);
		paint(h, p, BASE, Direction.EAST);
		final CanvasBlockEntity before = T.be(h, BASE);
		final CanvasBlockEntity after = T.reload(before);
		T.equal(Blocks.OAK_STAIRS.defaultBlockState(), after.getPainted(), "bloco guardado");
		final CanvasBlockEntity.Look a = before.getModelData().get(CanvasBlockEntity.LOOK);
		final CanvasBlockEntity.Look b = after.getModelData().get(CanvasBlockEntity.LOOK);
		T.equal(a, b, "aparência");
		T.equal(2, b.paint().size(), "faces pintadas");
		final long painted = java.util.Arrays.stream(after.getSide(Direction.UP).compose()).filter(c -> c != 0).count();
		T.check(painted > 0 && painted < 256, "o estêncil deveria deixar parte sem tinta: " + painted);
		T.leave(p);
		h.succeed();
	}

	// ---- estêncil

	@GameTest(template = T.EMPTY)
	public static void estencilEntraGiraESai(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		final Item item = PaintContent.STENCIL.get();
		h.setBlock(BASE, Blocks.STONE);
		T.useOn(h, p, StencilItem.create(StencilPattern.CREEPER_FACE, 3), BASE, Direction.NORTH);
		T.equal(2, p.getMainHandItem().getCount(), "gasta um");
		T.useOn(h, p, p.getMainHandItem(), BASE, Direction.NORTH);
		T.equal(2, p.getMainHandItem().getCount(), "face ocupada não gasta outro");
		final CanvasBlockEntity canvas = T.be(h, BASE);
		T.useOn(h, p, ItemStack.EMPTY, BASE, Direction.NORTH);
		T.equal(1, canvas.getSide(Direction.NORTH).getCover().rotation(), "girado");
		p.setShiftKeyDown(true);
		T.useOn(h, p, ItemStack.EMPTY, BASE, Direction.NORTH);
		T.equal(1, T.dropped(h, item), "devolvido");
		T.check(canvas.getSide(Direction.NORTH).getCover() == null, "deveria ter saído");
		p.setShiftKeyDown(false);
		// o rodo também devolve
		T.useOn(h, p, StencilItem.create(StencilPattern.CREEPER_FACE, 1), BASE, Direction.UP);
		T.check(p.getMainHandItem().isEmpty(), "último estêncil gasto");
		T.useOn(h, p, squeegee(), BASE, Direction.UP);
		h.assertBlockPresent(Blocks.STONE, BASE);
		T.equal(2, T.dropped(h, item), "devolvido pelo rodo");
		// e quebrar o bloco também, junto com o bloco original
		T.useOn(h, p, StencilItem.create(StencilPattern.BORDER, 1), BASE, Direction.UP);
		T.useOn(h, p, StencilItem.create(StencilPattern.BORDER, 1), BASE, Direction.EAST);
		breakBlock(h, p, BASE, new ItemStack(Items.IRON_PICKAXE));
		T.equal(4, T.dropped(h, item), "devolvidos ao quebrar");
		T.equal(1, T.dropped(h, Items.COBBLESTONE), "pedregulho");
		T.leave(p);
		h.succeed();
	}

	// ---- pincel e lata

	@GameTest(template = T.EMPTY)
	public static void pincelGastaUsosEMolhaNaLata(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, PaintContent.CANVAS.get());
		T.check(!T.useOn(h, p, new ItemStack(PaintContent.PAINTBRUSH.get()), BASE, Direction.UP).consumesAction(), "pincel limpo não pinta");
		ItemStack brush = brush(RED);
		int uses = 0;
		while (PaintBrushItem.getColor(brush) != null && uses < 100) {
			T.useOn(h, p, brush, BASE, Direction.UP);
			brush = p.getMainHandItem();
			uses++;
		}
		T.equal(25, uses, "usos por pincel");
		T.check(!brush.isEmpty(), "o pincel não some");

		T.useOn(h, p, PaintCanItem.create(0x123456, 2), BASE, Direction.UP);
		final BlockPos canPos = BASE.above();
		final PaintCanBlockEntity can = T.be(h, canPos);
		T.equal(2, can.getAmount(), "tinta na lata");
		T.useOn(h, p, brush, canPos, Direction.UP);
		T.equal(0x123456, PaintBrushItem.getColor(p.getMainHandItem()), "cor do pincel");
		T.equal(1, can.getAmount(), "tinta gasta");
		T.equal(1, T.reload(can).getAmount(), "tinta depois de recarregar");
		T.useOn(h, p, p.getMainHandItem(), canPos, Direction.UP);
		h.assertBlockPresent(Blocks.AIR, canPos);
		T.equal(1, T.dropped(h, Items.BUCKET), "balde vazio");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void lataQuebradaGuardaTinta(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, Blocks.STONE);
		T.useOn(h, p, PaintCanItem.create(0x445566, 17), BASE, Direction.UP);
		breakBlock(h, p, BASE.above(), ItemStack.EMPTY);
		final List<net.minecraft.world.entity.item.ItemEntity> items = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, T.area(h));
		T.equal(1, items.size(), "itens");
		T.equal(17, PaintCanItem.getAmount(items.get(0).getItem()), "quantidade");
		T.equal(0x445566, PaintCanItem.getColor(items.get(0).getItem()), "cor");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void pincelRecoloreBlocoTingido(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 2));
		h.setBlock(BASE, Blocks.WHITE_WOOL);
		T.useOn(h, p, brush(openblocks.core.ColorMeta.values()[1].rgb), BASE, Direction.UP);
		final Block recolored = h.getBlockState(BASE).getBlock();
		T.check(recolored != Blocks.WHITE_WOOL && !(recolored instanceof CanvasBlock), "lã deveria só trocar de cor: " + recolored);
		T.leave(p);
		h.succeed();
	}

	// ---- misturador

	private static void put(IItemHandler inv, int slot, Item item, int count) {
		T.check(inv.insertItem(slot, new ItemStack(item, count), false).isEmpty(), item + " deveria entrar no slot " + slot);
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 400)
	public static void misturadorGastaCorantes(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.PAINT_MIXER.get());
		final PaintMixerBlockEntity mixer = T.be(h, BASE);
		final IItemHandler inv = mixer.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
		T.check(!inv.insertItem(0, new ItemStack(Items.WATER_BUCKET), true).isEmpty(), "balde de água não é tinta");
		T.check(!inv.insertItem(1, new ItemStack(Items.MILK_BUCKET), true).isEmpty(), "slot reservado");
		put(inv, 0, Items.MILK_BUCKET, 1);
		put(inv, 3, Items.MAGENTA_DYE, 5);
		put(inv, 4, Items.YELLOW_DYE, 5);
		mixer.changeColor(0xFF0000);
		h.runAfterDelay(100, () -> {
			T.check(mixer.getProgress() > 50, "misturando");
			final PaintMixerBlockEntity copy = T.reload(mixer);
			T.equal(mixer.getProgress(), copy.getProgress(), "progresso salvo");
			T.equal(1, copy.inventory.getStackInSlot(0).getCount(), "balde salvo");
			T.equal(mixer.getInk(PaintMixerBlockEntity.Ink.MAGENTA), copy.getInk(PaintMixerBlockEntity.Ink.MAGENTA), "tinta salva");
		});
		h.runAfterDelay(320, () -> {
			final ItemStack can = inv.getStackInSlot(0);
			T.equal(PaintContent.PAINT_CAN_ITEM.get(), can.getItem(), "resultado");
			T.equal(0xFF0000, PaintCanItem.getColor(can), "cor");
			T.equal(PaintCanItem.FULL_CAN_SIZE, PaintCanItem.getAmount(can), "quantidade");
			for (int slot = 3; slot <= 4; slot++) {
				final float level = mixer.getInk(PaintMixerBlockEntity.Ink.values()[slot - 2]);
				// nada some: corante restante + nível + o gasto na mistura
				T.equal(5F, inv.getStackInSlot(slot).getCount() + level + 1, "corante do slot " + slot);
			}
			T.equal(0F, mixer.getInk(PaintMixerBlockEntity.Ink.CYAN), "ciano");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void misturadorSemCoranteNaoGastaNada(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.PAINT_MIXER.get());
		final PaintMixerBlockEntity mixer = T.be(h, BASE);
		mixer.inventory.setStackInSlot(0, new ItemStack(Items.MILK_BUCKET));
		mixer.inventory.setStackInSlot(3, new ItemStack(Items.MAGENTA_DYE, 1));
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 0));
		mixer.changeColor(0xFF0000);
		h.runAfterDelay(20, () -> {
			T.equal(0, mixer.getProgress(), "parado");
			T.equal(Items.MILK_BUCKET, mixer.inventory.getStackInSlot(0).getItem(), "balde intacto");
			breakBlock(h, p, BASE, new ItemStack(Items.IRON_PICKAXE));
			T.equal(1, T.dropped(h, Items.MILK_BUCKET), "balde no chão");
			final ItemStack drop = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, T.area(h), e -> e.getItem().is(PaintContent.PAINT_MIXER.get().asItem())).get(0).getItem();
			T.equal(1F, drop.getTag().getFloat("lvlMagenta"), "nível de tinta no item");
			h.setBlock(BASE.below(), Blocks.STONE);
			T.useOn(h, p, drop.copy(), BASE.below(), Direction.UP);
			T.equal(1F, T.<PaintMixerBlockEntity>be(h, BASE).getInk(PaintMixerBlockEntity.Ink.MAGENTA), "nível de volta no bloco");
			T.leave(p);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void misturadorMenuMoveItens(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.PAINT_MIXER.get());
		final PaintMixerBlockEntity mixer = T.be(h, BASE);
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 0));
		final Item[] items = { Items.MILK_BUCKET, Items.CYAN_DYE, Items.MAGENTA_DYE, Items.YELLOW_DYE, Items.BLACK_DYE, Items.RED_DYE };
		for (int i = 0; i < items.length; i++)
			p.getInventory().setItem(9 + i, new ItemStack(items[i]));
		final PaintMixerMenu menu = (PaintMixerMenu)mixer.createMenu(1, p.getInventory(), p);
		for (int i = 0; i < items.length; i++)
			menu.clicked(5 + i, 0, ClickType.QUICK_MOVE, p);
		for (int i = 0; i < 5; i++)
			T.equal(items[i], menu.slots.get(i).getItem().getItem(), "slot " + i);
		T.equal(1, T.count(p, Items.RED_DYE), "corante vermelho não entra");
		T.leave(p);
		h.succeed();
	}

	// ---- mesa de desenho

	private static void action(AbstractContainerMenu menu, ServerPlayer p, int action, String text) {
		final CompoundTag tag = new CompoundTag();
		tag.putString("text", text);
		((DrawingTableMenu)menu).receiveAction(p, action, tag);
	}

	@GameTest(template = T.EMPTY)
	public static void mesaDeDesenho(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.DRAWING_TABLE.get());
		final DrawingTableBlockEntity table = T.be(h, BASE);
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 0));
		final Item blank = PaintContent.UNPREPARED_STENCIL.get();
		final Item stencil = PaintContent.STENCIL.get();
		final Item glyph = PaintContent.GLYPH.get();
		p.getInventory().setItem(9, new ItemStack(blank, 20));
		final DrawingTableMenu menu = (DrawingTableMenu)table.createMenu(1, p.getInventory(), p);
		menu.clicked(2, 0, ClickType.QUICK_MOVE, p);
		T.equal(20, menu.slots.get(0).getItem().getCount(), "entrada");
		T.equal(20, menu.slots.get(1).getItem().getCount(), "saída espelha a entrada");
		// um clique direito leva metade
		menu.clicked(1, 1, ClickType.PICKUP, p);
		T.equal(10, menu.getCarried().getCount(), "na mão");
		T.equal(10, menu.slots.get(0).getItem().getCount(), "restante");
		// com o mesmo item na mão, clicar na saída leva o resto; ela não aceita nada de volta
		menu.clicked(1, 0, ClickType.PICKUP, p);
		T.equal(20, menu.getCarried().getCount(), "nada duplicado nem perdido");
		T.check(menu.slots.get(0).getItem().isEmpty(), "entrada gasta");
		menu.clicked(1, 0, ClickType.PICKUP, p);
		T.equal(20, menu.getCarried().getCount(), "a saída não aceita itens");
		menu.clicked(20, 0, ClickType.PICKUP, p);
		T.equal(20, T.count(p, stencil), "estênceis no inventário");
		table.input.setStackInSlot(0, new ItemStack(blank, 10));
		final StencilPattern first = StencilItem.getPattern(menu.slots.get(1).getItem());
		action(menu, p, DrawingTableMenu.ACTION_UP, "");
		T.check(StencilItem.getPattern(menu.slots.get(1).getItem()) != first, "outro desenho");
		final int left = menu.slots.get(0).getItem().getCount();
		action(menu, p, DrawingTableMenu.ACTION_MODE, "");
		T.equal(glyph, menu.slots.get(1).getItem().getItem(), "modo de letras");
		// inventário quase cheio: só sai o que cabe
		for (int i = 0; i < 36; i++)
			if (p.getInventory().getItem(i).isEmpty()) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		p.getInventory().setItem(0, GlyphItem.create(GlyphItem.indexOf('A'), 62));
		menu.clicked(1, 0, ClickType.QUICK_MOVE, p);
		T.equal(left - 2, menu.slots.get(0).getItem().getCount(), "só duas letras couberam");
		T.equal(64, T.count(p, glyph), "letras");
		T.equal(30, T.count(p, stencil) + T.count(p, glyph) - 62 + menu.slots.get(0).getItem().getCount(), "total depois do shift-clique");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void mesaImprimeTexto(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.DRAWING_TABLE.get());
		final DrawingTableBlockEntity table = T.be(h, BASE);
		final ServerPlayer p = T.player(h, BASE.offset(2, 0, 0));
		table.input.setStackInSlot(0, new ItemStack(PaintContent.UNPREPARED_STENCIL.get(), 4));
		final DrawingTableMenu menu = (DrawingTableMenu)table.createMenu(1, p.getInventory(), p);
		action(menu, p, 3, "ABC");
		T.equal(4, table.input.getStackInSlot(0).getCount(), "no modo de estêncil não imprime");
		action(menu, p, DrawingTableMenu.ACTION_MODE, "");
		action(menu, p, 3, "AB\u4e2dC");
		T.equal(2, table.input.getStackInSlot(0).getCount(), "duas letras impressas");
		T.equal(2, T.dropped(h, PaintContent.GLYPH.get()), "letras no chão");
		T.equal("\u4e2dC", table.getText(), "texto que sobrou");
		action(menu, p, 3, "HELLO");
		T.equal("LLO", table.getText(), "acabou o material");
		T.equal(4, T.dropped(h, PaintContent.GLYPH.get()), "letras no chão");
		table.input.setStackInSlot(0, new ItemStack(PaintContent.UNPREPARED_STENCIL.get(), 3));
		T.equal(3, T.reload(table).input.getStackInSlot(0).getCount(), "entrada salva");
		breakBlock(h, p, BASE, ItemStack.EMPTY);
		T.equal(3, T.dropped(h, PaintContent.UNPREPARED_STENCIL.get()), "só a entrada cai");
		T.equal(0, T.dropped(h, PaintContent.STENCIL.get()), "a saída não cai");
		T.leave(p);
		h.succeed();
	}

	// ---- letras

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void letraNaParede(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE.offset(0, 0, 3));
		h.setBlock(BASE, Blocks.STONE);
		T.check(!T.useOn(h, p, GlyphItem.create(GlyphItem.indexOf('Q'), 5), BASE, Direction.UP).consumesAction(), "não vai no chão");
		T.useOn(h, p, p.getMainHandItem(), BASE, Direction.SOUTH);
		T.equal(4, p.getMainHandItem().getCount(), "gasta uma");
		final List<GlyphEntity> glyphs = h.getLevel().getEntitiesOfClass(GlyphEntity.class, T.area(h));
		T.equal(1, glyphs.size(), "letras");
		final GlyphEntity glyph = glyphs.get(0);
		final Vec3 center = Vec3.atCenterOf(h.absolutePos(BASE)).add(0, 0, 0.5 + 0.25 / 16);
		T.check(glyph.getBoundingBox().getCenter().distanceTo(center) < 0.01, "posição " + glyph.getBoundingBox().getCenter() + " x " + center);
		T.check(glyph.survives(), "presa");
		final CompoundTag tag = new CompoundTag();
		glyph.saveWithoutId(tag);
		final GlyphEntity copy = new GlyphEntity(PaintContent.GLYPH_ENTITY.get(), h.getLevel());
		copy.load(tag);
		T.check(copy.getBoundingBox().getCenter().distanceTo(center) < 0.01, "posição depois de recarregar " + copy.getBoundingBox().getCenter());
		T.equal(glyph.getPos(), copy.getPos(), "bloco de apoio");
		T.equal(GlyphItem.indexOf('Q'), GlyphItem.getIndex(copy.getStack()), "caractere");
		h.setBlock(BASE, Blocks.AIR);
		h.runAfterDelay(110, () -> {
			T.check(glyph.isRemoved(), "deveria cair sem apoio");
			T.equal(1, T.dropped(h, PaintContent.GLYPH.get()), "letra no chão");
			T.leave(p);
			h.succeed();
		});
	}

	// ---- blocos imaginários

	private static boolean solid(GameTestHelper h, Player p, BlockPos pos) {
		return !h.getBlockState(pos).getCollisionShape(h.getLevel(), h.absolutePos(pos), CollisionContext.of(p)).isEmpty();
	}

	private static void wear(ServerPlayer p, ItemStack helmet) {
		p.setItemSlot(EquipmentSlot.HEAD, helmet);
	}

	private static BlockPos draw(GameTestHelper h, ServerPlayer p, int x, Integer color, ImaginaryItem.Mode mode) {
		final BlockPos floor = new BlockPos(x, 1, 2);
		h.setBlock(floor, Blocks.STONE);
		T.check(T.useOn(h, p, ImaginaryItem.create(color, mode), floor, Direction.UP).consumesAction(), "desenhar " + mode);
		h.assertBlockPresent(PaintContent.IMAGINARY.get(), floor.above());
		return floor.above();
	}

	@GameTest(template = T.EMPTY)
	public static void imaginarioConformeOsOculos(GameTestHelper h) {
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 7));
		final BlockPos pencil = draw(h, p, 1, null, ImaginaryItem.Mode.BLOCK);
		final BlockPos crayon = draw(h, p, 3, RED, ImaginaryItem.Mode.BLOCK);
		final BlockPos inverted = draw(h, p, 5, RED, ImaginaryItem.Mode.INV_BLOCK);
		final BlockPos panel = draw(h, p, 7, null, ImaginaryItem.Mode.HALF_PANEL);
		T.check(solid(h, p, pencil), "lápis é sólido para qualquer um");
		T.check(!solid(h, p, crayon), "giz sem óculos");
		T.check(solid(h, p, inverted), "giz invertido sem óculos");
		wear(p, CrayonGlassesItem.create(RED));
		T.check(solid(h, p, crayon), "giz com óculos da cor");
		T.check(!solid(h, p, inverted), "giz invertido com óculos da cor");
		wear(p, CrayonGlassesItem.create(0x00FF00));
		T.check(!solid(h, p, crayon), "giz com óculos de outra cor");
		final ImaginaryBlockEntity be = T.be(h, crayon);
		wear(p, new ItemStack(PaintContent.TECHNICOLOR_GLASSES.get()));
		T.check(be.is(ImaginaryBlockEntity.Property.VISIBLE, p) && !be.is(ImaginaryBlockEntity.Property.SELECTABLE, p), "óculos coloridos só mostram");
		wear(p, new ItemStack(PaintContent.SERIOUS_GLASSES.get()));
		T.check(solid(h, p, crayon) && be.is(ImaginaryBlockEntity.Property.SELECTABLE, p), "óculos sérios");
		wear(p, new ItemStack(PaintContent.PENCIL_GLASSES.get()));
		T.check(T.<ImaginaryBlockEntity>be(h, pencil).is(ImaginaryBlockEntity.Property.VISIBLE, p), "óculos de lápis");
		T.check(!be.is(ImaginaryBlockEntity.Property.VISIBLE, p), "óculos de lápis não mostram giz");
		final AABB bounds = h.getBlockState(panel).getCollisionShape(h.getLevel(), h.absolutePos(panel), CollisionContext.of(p)).bounds();
		T.check(Math.abs(bounds.maxY - 0.5) < 1e-6 && Math.abs(bounds.minY - 0.4) < 1e-6, "meio painel " + bounds);
		T.check(h.getBlockState(pencil).getCollisionShape(h.getLevel(), h.absolutePos(pencil)).isEmpty(), "só jogadores esbarram");
		final ImaginaryBlockEntity copy = T.reload(be);
		T.equal(RED, copy.getColor(), "cor salva");
		T.check(!copy.isPencil() && !copy.isInverted(), "tipo salvo");
		T.check(T.reload(T.<ImaginaryBlockEntity>be(h, pencil)).isPencil(), "lápis salvo");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void gizGastaUsos(GameTestHelper h) {
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 7));
		h.setBlock(BASE, Blocks.STONE);
		final float uses = Config.imaginaryItemUseCount;
		T.useOn(h, p, ImaginaryItem.create(RED, ImaginaryItem.Mode.INV_STAIRS), BASE, Direction.UP);
		T.equal(uses - 1.25F, ImaginaryItem.getUses(p.getMainHandItem()), "usos");
		h.setBlock(BASE.above(), Blocks.AIR);
		T.useOn(h, p, ImaginaryItem.create(RED, ImaginaryItem.Mode.BLOCK, 0.5F), BASE, Direction.UP);
		h.assertBlockPresent(Blocks.AIR, BASE.above());
		T.equal(0.5F, ImaginaryItem.getUses(p.getMainHandItem()), "usos insuficientes não gastam");
		p.setShiftKeyDown(true);
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.equal(ImaginaryItem.Mode.PANEL, ImaginaryItem.getMode(p.getMainHandItem()), "agachado troca o modo");
		p.setShiftKeyDown(false);
		T.useOn(h, p, p.getMainHandItem(), BASE, Direction.UP);
		h.assertBlockPresent(PaintContent.IMAGINARY.get(), BASE.above());
		T.check(p.getMainHandItem().isEmpty(), "acabou");
		breakBlock(h, p, BASE.above(), ItemStack.EMPTY);
		T.equal(0, allDrops(h), "desenho não solta nada");
		T.leave(p);
		h.succeed();
	}

	private static final AbstractContainerMenu NO_MENU = new AbstractContainerMenu(null, 0) {
		@Override
		public ItemStack quickMoveStack(Player player, int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}
	};

	private static CraftingContainer grid(ItemStack... stacks) {
		final CraftingContainer result = new TransientCraftingContainer(NO_MENU, 3, 3);
		for (int i = 0; i < stacks.length; i++)
			result.setItem(i, stacks[i]);
		return result;
	}

	private static CraftingRecipe recipe(GameTestHelper h, CraftingContainer grid) {
		final List<CraftingRecipe> found = h.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, grid, h.getLevel());
		T.equal(1, found.size(), "receitas possíveis");
		return found.get(0);
	}

	private static ItemStack craft(GameTestHelper h, CraftingContainer grid) {
		return recipe(h, grid).assemble(grid, h.getLevel().registryAccess());
	}

	@GameTest(template = T.EMPTY)
	public static void receitasDeGiz(GameTestHelper h) {
		final ImaginaryItem.Mode block = ImaginaryItem.Mode.BLOCK;
		final CraftingContainer same = grid(ImaginaryItem.create(RED, block, 3), ImaginaryItem.create(RED, block, 4.5F));
		T.equal(7.5F, ImaginaryItem.getUses(craft(h, same)), "usos somados");
		T.check(recipe(h, same).getRemainingItems(same).stream().allMatch(ItemStack::isEmpty), "nada sobra na soma");
		T.equal(5F, ImaginaryItem.getUses(craft(h, grid(ImaginaryItem.create(null, block, 2), ImaginaryItem.create(null, block, 3)))), "lápis somados");
		final CraftingContainer mix = grid(ImaginaryItem.create(0xFF0000, block, 3), ImaginaryItem.create(0x0000FF, block, 1));
		final ItemStack mixed = craft(h, mix);
		T.equal(0x7F007F, ImaginaryItem.getColor(mixed), "cor média");
		T.equal(1.8F, ImaginaryItem.getUses(mixed), "usos da mistura");
		final NonNullList<ItemStack> rest = recipe(h, mix).getRemainingItems(mix);
		T.equal(2F, ImaginaryItem.getUses(rest.get(0)), "sobra do primeiro");
		T.check(rest.get(1).isEmpty(), "o segundo acabou");
		final CraftingContainer glasses = grid(ImaginaryItem.create(RED, block, 3), new ItemStack(Items.PAPER));
		final ItemStack made = craft(h, glasses);
		T.equal(PaintContent.CRAYON_GLASSES.get(), made.getItem(), "óculos");
		T.equal(RED, CrayonGlassesItem.getGlassesColor(made), "cor dos óculos");
		T.equal(2F, ImaginaryItem.getUses(recipe(h, glasses).getRemainingItems(glasses).get(0)), "sobra do giz");
		h.succeed();
	}

	/** As receitas em JSON deste lote precisam carregar e dar um item. */
	@GameTest(template = T.EMPTY)
	public static void receitasCarregadas(GameTestHelper h) {
		for (Item item : List.of(PaintContent.CANVAS.get().asItem(), PaintContent.PAINT_MIXER.get().asItem(), PaintContent.DRAWING_TABLE.get().asItem(), PaintContent.SKY.get().asItem(), PaintContent.SKY_INVERTED.get().asItem(),
				PaintContent.PAINTBRUSH.get(), PaintContent.SQUEEGEE.get(), PaintContent.UNPREPARED_STENCIL.get(), PaintContent.SKETCHING_PENCIL.get(), PaintContent.PENCIL.get(), PaintContent.CRAYON.get(), PaintContent.PENCIL_GLASSES.get()))
			T.check(h.getLevel().getRecipeManager().getRecipes().stream().anyMatch(r -> r.getResultItem(h.getLevel().registryAccess()).is(item)), "sem receita: " + item);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void oculosColoridosNoBau(GameTestHelper h) {
		final LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
		for (String name : List.of("chests/simple_dungeon", "chests/abandoned_mineshaft")) {
			int found = 0;
			for (int i = 0; i < 3000; i++)
				for (ItemStack stack : h.getLevel().getServer().getLootData().getLootTable(new ResourceLocation(name)).getRandomItems(params))
					if (stack.is(PaintContent.TECHNICOLOR_GLASSES.get())) found++;
			T.check(found > 0, "nenhum par de óculos em " + name);
		}
		h.succeed();
	}

	// ---- bloco de céu

	@GameTest(template = T.EMPTY)
	public static void blocoDeCeuLigaComRedstone(GameTestHelper h) {
		h.setBlock(BASE, PaintContent.SKY.get());
		h.setBlock(BASE.above(3), PaintContent.SKY_INVERTED.get());
		T.check(!SkyBlock.isActive(h.getBlockState(BASE)) && SkyBlock.isActive(h.getBlockState(BASE.above(3))), "sem sinal");
		h.setBlock(BASE.east(), Blocks.REDSTONE_BLOCK);
		h.setBlock(BASE.above(3).east(), Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(4, () -> {
			T.check(SkyBlock.isActive(h.getBlockState(BASE)) && !SkyBlock.isActive(h.getBlockState(BASE.above(3))), "com sinal");
			h.setBlock(BASE.east(), Blocks.AIR);
		});
		h.runAfterDelay(8, () -> {
			T.check(!SkyBlock.isActive(h.getBlockState(BASE)), "sinal desligado");
			h.succeed();
		});
	}
}
