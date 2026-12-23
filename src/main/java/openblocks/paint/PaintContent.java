package openblocks.paint;

import static openblocks.OBRegistry.block;
import static openblocks.OBRegistry.blockEntity;
import static openblocks.OBRegistry.blockMenu;
import static openblocks.OBRegistry.blockOnly;
import static openblocks.OBRegistry.entity;
import static openblocks.OBRegistry.inTab;
import static openblocks.OBRegistry.item;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.registries.RegistryObject;
import openblocks.Config;
import openblocks.OBRegistry;

/** Pintura, desenho e imaginação: lona, tintas, estênceis, letras, blocos imaginários e blocos de céu. */
public final class PaintContent {
	private PaintContent() {}

	public static final RegistryObject<CanvasBlock> CANVAS = block("canvas", () -> new CanvasBlock(true).blockEntity(PaintContent.CANVAS_BE, false));
	public static final RegistryObject<CanvasBlock> CANVAS_GLASS = blockOnly("canvas_glass", () -> new CanvasBlock(false).blockEntity(PaintContent.CANVAS_BE, false));
	public static final RegistryObject<PaintCanBlock> PAINT_CAN = blockOnly("paint_can", () -> new PaintCanBlock().blockEntity(PaintContent.PAINT_CAN_BE, false));
	public static final RegistryObject<PaintMixerBlock> PAINT_MIXER = block("paint_mixer", () -> new PaintMixerBlock().blockEntity(PaintContent.PAINT_MIXER_BE, true));
	public static final RegistryObject<DrawingTableBlock> DRAWING_TABLE = block("drawing_table", () -> new DrawingTableBlock().blockEntity(PaintContent.DRAWING_TABLE_BE, false));
	public static final RegistryObject<ImaginaryBlock> IMAGINARY = blockOnly("imaginary", () -> new ImaginaryBlock().blockEntity(PaintContent.IMAGINARY_BE, false));
	public static final RegistryObject<SkyBlock> SKY = block("sky", () -> new SkyBlock(false).blockEntity(PaintContent.SKY_BE, false));
	public static final RegistryObject<SkyBlock> SKY_INVERTED = block("sky_inverted", () -> new SkyBlock(true).blockEntity(PaintContent.SKY_BE, false));

	public static final RegistryObject<BlockEntityType<CanvasBlockEntity>> CANVAS_BE = blockEntity("canvas", CanvasBlockEntity::new, CANVAS, CANVAS_GLASS);
	public static final RegistryObject<BlockEntityType<PaintCanBlockEntity>> PAINT_CAN_BE = blockEntity("paint_can", PaintCanBlockEntity::new, PAINT_CAN);
	public static final RegistryObject<BlockEntityType<PaintMixerBlockEntity>> PAINT_MIXER_BE = blockEntity("paint_mixer", PaintMixerBlockEntity::new, PAINT_MIXER);
	public static final RegistryObject<BlockEntityType<DrawingTableBlockEntity>> DRAWING_TABLE_BE = blockEntity("drawing_table", DrawingTableBlockEntity::new, DRAWING_TABLE);
	public static final RegistryObject<BlockEntityType<ImaginaryBlockEntity>> IMAGINARY_BE = blockEntity("imaginary", ImaginaryBlockEntity::new, IMAGINARY);
	public static final RegistryObject<BlockEntityType<SkyBlockEntity>> SKY_BE = blockEntity("sky", SkyBlockEntity::new, SKY, SKY_INVERTED);

	public static final RegistryObject<MenuType<PaintMixerMenu>> PAINT_MIXER_MENU = blockMenu("paint_mixer", PaintMixerBlockEntity.class, PaintMixerMenu::new);
	public static final RegistryObject<MenuType<DrawingTableMenu>> DRAWING_TABLE_MENU = blockMenu("drawing_table", DrawingTableBlockEntity.class, DrawingTableMenu::new);

	/** Só obtido pelo botão do meio no modo criativo, como no original; fora da aba. */
	public static final RegistryObject<Item> CANVAS_GLASS_ITEM = OBRegistry.ITEMS.register("canvas_glass", () -> new BlockItem(CANVAS_GLASS.get(), new Item.Properties()));
	public static final RegistryObject<PaintCanItem> PAINT_CAN_ITEM = OBRegistry.ITEMS.register("paint_can", () -> new PaintCanItem(PAINT_CAN.get()));
	public static final RegistryObject<PaintBrushItem> PAINTBRUSH = OBRegistry.ITEMS.register("paintbrush", PaintBrushItem::new);
	public static final RegistryObject<StencilItem> STENCIL = OBRegistry.ITEMS.register("stencil", StencilItem::new);
	public static final RegistryObject<SqueegeeItem> SQUEEGEE = item("squeegee", SqueegeeItem::new);
	public static final RegistryObject<Item> UNPREPARED_STENCIL = item("unprepared_stencil", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> SKETCHING_PENCIL = item("sketching_pencil", () -> new Item(new Item.Properties()));
	public static final RegistryObject<GlyphItem> GLYPH = OBRegistry.ITEMS.register("glyph", GlyphItem::new);
	public static final RegistryObject<ImaginaryItem> CRAYON = OBRegistry.ITEMS.register("crayon", () -> new ImaginaryItem(true));
	public static final RegistryObject<ImaginaryItem> PENCIL = OBRegistry.ITEMS.register("pencil", () -> new ImaginaryItem(false));
	public static final RegistryObject<ImaginationGlassesItem> PENCIL_GLASSES = item("pencil_glasses", () -> new ImaginationGlassesItem(ImaginationGlassesItem.Kind.PENCIL));
	public static final RegistryObject<CrayonGlassesItem> CRAYON_GLASSES = OBRegistry.ITEMS.register("crayon_glasses", CrayonGlassesItem::new);
	public static final RegistryObject<ImaginationGlassesItem> TECHNICOLOR_GLASSES = item("technicolor_glasses", () -> new ImaginationGlassesItem(ImaginationGlassesItem.Kind.TECHNICOLOR));
	public static final RegistryObject<ImaginationGlassesItem> SERIOUS_GLASSES = item("serious_glasses", () -> new ImaginationGlassesItem(ImaginationGlassesItem.Kind.ADMIN));

	public static final RegistryObject<EntityType<GlyphEntity>> GLYPH_ENTITY = entity("glyph", () -> EntityType.Builder.<GlyphEntity>of(GlyphEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).setShouldReceiveVelocityUpdates(false));

	public static final RegistryObject<RecipeSerializer<CrayonRecipes.Merge>> CRAYON_MERGE = OBRegistry.RECIPES.register("crayon_merge", () -> new SimpleCraftingRecipeSerializer<>(CrayonRecipes.Merge::new));
	public static final RegistryObject<RecipeSerializer<CrayonRecipes.Mix>> CRAYON_MIX = OBRegistry.RECIPES.register("crayon_mix", () -> new SimpleCraftingRecipeSerializer<>(CrayonRecipes.Mix::new));
	public static final RegistryObject<RecipeSerializer<CrayonRecipes.Glasses>> CRAYON_GLASSES_RECIPE = OBRegistry.RECIPES.register("crayon_glasses", () -> new SimpleCraftingRecipeSerializer<>(CrayonRecipes.Glasses::new));

	public static void init() {
		inTab(PaintCanItem::addToTab);
		inTab(PaintBrushItem::addToTab);
		inTab(StencilItem::addToTab);
		inTab(GlyphItem::addToTab);
		inTab(out -> {
			if (Config.showGlypsInSearch) GlyphItem.addToSearch(out);
		});
		inTab(ImaginaryItem::addToTab);
		inTab(CrayonGlassesItem::addToTab);
		Config.onReload(CanvasRules::reset);
		MinecraftForge.EVENT_BUS.addListener(PaintContent::addLoot);
	}

	private static final Set<ResourceLocation> GLASSES_CHESTS = Set.of(BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.SIMPLE_DUNGEON);

	private static void addLoot(LootTableLoadEvent evt) {
		if (Config.technicolorGlassesLoot && GLASSES_CHESTS.contains(evt.getName()))
			evt.getTable().addPool(LootPool.lootPool().name("openblocks_technicolor_glasses").add(LootTableReference.lootTableReference(OBRegistry.id("inject/technicolor_glasses"))).build());
	}
}
