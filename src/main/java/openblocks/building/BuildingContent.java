package openblocks.building;

import static openblocks.OBRegistry.*;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegistryObject;
import openblocks.Config;
import openblocks.OBRegistry;
import openblocks.network.OBNetwork;

/** Lote 4b: guias, guindaste, mapas de relevo, projetor, porquinho de doações e o livro. */
public final class BuildingContent {
	private BuildingContent() {}

	public static final RegistryObject<GuideBlock> GUIDE = block("guide", () -> new GuideBlock(false).blockEntity(BuildingContent.GUIDE_BE, true), GuideItem::new);
	public static final RegistryObject<GuideBlock> BUILDER_GUIDE = block("builder_guide", () -> new GuideBlock(true).blockEntity(BuildingContent.BUILDER_GUIDE_BE, true), GuideItem::new);
	public static final RegistryObject<VillageHighlighterBlock> VILLAGE_HIGHLIGHTER = block("village_highlighter", () -> new VillageHighlighterBlock().blockEntity(BuildingContent.VILLAGE_HIGHLIGHTER_BE, true));
	public static final RegistryObject<ProjectorBlock> PROJECTOR = block("projector", () -> new ProjectorBlock().blockEntity(BuildingContent.PROJECTOR_BE, false));
	public static final RegistryObject<DonationStationBlock> DONATION_STATION = block("donation_station", () -> new DonationStationBlock().blockEntity(BuildingContent.DONATION_STATION_BE, false));

	public static final RegistryObject<BlockEntityType<GuideBlockEntity>> GUIDE_BE = blockEntity("guide", GuideBlockEntity::new, GUIDE);
	public static final RegistryObject<BlockEntityType<BuilderGuideBlockEntity>> BUILDER_GUIDE_BE = blockEntity("builder_guide", BuilderGuideBlockEntity::new, BUILDER_GUIDE);
	public static final RegistryObject<BlockEntityType<VillageHighlighterBlockEntity>> VILLAGE_HIGHLIGHTER_BE = blockEntity("village_highlighter", VillageHighlighterBlockEntity::new, VILLAGE_HIGHLIGHTER);
	public static final RegistryObject<BlockEntityType<ProjectorBlockEntity>> PROJECTOR_BE = blockEntity("projector", ProjectorBlockEntity::new, PROJECTOR);
	public static final RegistryObject<BlockEntityType<DonationStationBlockEntity>> DONATION_STATION_BE = blockEntity("donation_station", DonationStationBlockEntity::new, DONATION_STATION);

	public static final RegistryObject<MenuType<ProjectorMenu>> PROJECTOR_MENU = blockMenu("projector", ProjectorBlockEntity.class, ProjectorMenu::new);
	public static final RegistryObject<MenuType<DonationStationMenu>> DONATION_STATION_MENU = blockMenu("donation_station", DonationStationBlockEntity.class, DonationStationMenu::new);

	public static final RegistryObject<CraneBackpackItem> CRANE_BACKPACK = item("crane_backpack", CraneBackpackItem::new);
	public static final RegistryObject<CraneControlItem> CRANE_CONTROL = item("crane_control", CraneControlItem::new);
	public static final RegistryObject<CartographerItem> CARTOGRAPHER = item("cartographer", CartographerItem::new);
	public static final RegistryObject<EmptyMapItem> EMPTY_MAP = OBRegistry.ITEMS.register("empty_map", EmptyMapItem::new);
	public static final RegistryObject<HeightMapItem> HEIGHT_MAP = OBRegistry.ITEMS.register("height_map", HeightMapItem::new);
	public static final RegistryObject<InfoBookItem> INFO_BOOK = item("info_book", InfoBookItem::new);

	// peças de fabricação
	public static final RegistryObject<Item> BEAM = part("beam");
	public static final RegistryObject<Item> CRANE_ENGINE = part("crane_engine");
	public static final RegistryObject<Item> CRANE_MAGNET = part("crane_magnet");
	public static final RegistryObject<Item> LINE = part("line");
	public static final RegistryObject<Item> MAP_CONTROLLER = part("map_controller");
	public static final RegistryObject<Item> MAP_MEMORY = part("map_memory");
	public static final RegistryObject<Item> ASSISTANT_BASE = part("assistant_base");

	public static final RegistryObject<EntityType<MagnetEntity>> MAGNET = entity("player_magnet", () -> EntityType.Builder.<MagnetEntity>of(MagnetEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(1).noSummon().fireImmune());
	public static final RegistryObject<EntityType<MountedBlockEntity>> MOUNTED_BLOCK = entity("mounted_block", () -> EntityType.Builder.<MountedBlockEntity>of(MountedBlockEntity::new, MobCategory.MISC)
			.sized(0.925F, 0.925F).clientTrackingRange(4).updateInterval(1).noSummon().fireImmune());
	public static final RegistryObject<EntityType<CartographerEntity>> CARTOGRAPHER_ENTITY = entity("cartographer", () -> EntityType.Builder.<CartographerEntity>of(CartographerEntity::new, MobCategory.MISC)
			.sized(0.2F, 0.2F).clientTrackingRange(4).updateInterval(8).noSummon().fireImmune());

	public static final RegistryObject<SimpleCraftingRecipeSerializer<MapCloneRecipe>> MAP_CLONE = OBRegistry.RECIPES.register("map_clone", () -> new SimpleCraftingRecipeSerializer<>(MapCloneRecipe::new));
	public static final RegistryObject<SimpleCraftingRecipeSerializer<MapResizeRecipe>> MAP_RESIZE = OBRegistry.RECIPES.register("map_resize", () -> new SimpleCraftingRecipeSerializer<>(MapResizeRecipe::new));

	private static RegistryObject<Item> part(String name) {
		return item(name, () -> new Item(new Item.Properties()));
	}

	public static void init() {
		inTab(EmptyMapItem::addToTab);
		OBNetwork.toServer(GuideCommandPacket.class, GuideCommandPacket::write, GuideCommandPacket::read, GuideCommandPacket::handle);
		OBNetwork.toClient(GuidePlacedPacket.class, GuidePlacedPacket::write, GuidePlacedPacket::read, () -> GuidePlacedPacket.handler);
		HeightMaps.initNetwork();
		MagnetWhitelists.init();
		Config.onReload(HeightMaps::reloadBlacklist);
		MinecraftForge.EVENT_BUS.addListener(HeightMaps::onServerTick);
		MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent evt) -> HeightMaps.onServerStopped());
		MinecraftForge.EVENT_BUS.addListener(InfoBookItem::onEntityJoin);
		FMLJavaModLoadingContext.get().getModEventBus().addListener((InterModProcessEvent evt) -> DonationUrls.receiveMessages());
	}
}
