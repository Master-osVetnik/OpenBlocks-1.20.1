package openblocks.curio;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import openblocks.OBRegistry;
import openblocks.OpenBlocks;
import openblocks.curio.flimflam.ExplosiveHandler;
import openblocks.curio.flimflam.FlimFlamCommands;
import openblocks.curio.flimflam.FlimFlamHandler;
import openblocks.curio.flimflam.LastStandHandler;
import openblocks.curio.flimflam.OBEnchantments;
import openblocks.curio.grave.GraveBlock;
import openblocks.curio.grave.GraveBlockEntity;
import openblocks.curio.grave.GraveHandler;
import openblocks.curio.trophy.Trophy;
import openblocks.curio.trophy.TrophyBlock;
import openblocks.curio.trophy.TrophyBlockEntity;
import openblocks.curio.trophy.TrophyDrops;
import openblocks.curio.trophy.TrophyItem;
import openblocks.network.OBNetwork;

/** Túmulos, troféus, /dev/null, bagagem, ovo dourado, encantamentos e outras curiosidades. */
public final class CurioContent {
	private CurioContent() {}

	// ---- blocos

	public static final RegistryObject<GraveBlock> GRAVE = OBRegistry.block("grave", () -> new GraveBlock().blockEntity(CurioContent.GRAVE_BE, true));
	public static final RegistryObject<BlockEntityType<GraveBlockEntity>> GRAVE_BE = OBRegistry.blockEntity("grave", GraveBlockEntity::new, GRAVE);

	public static final RegistryObject<TrophyBlock> TROPHY = OBRegistry.blockOnly("trophy", () -> new TrophyBlock().blockEntity(CurioContent.TROPHY_BE, true));
	public static final RegistryObject<Item> TROPHY_ITEM = OBRegistry.ITEMS.register("trophy", () -> new TrophyItem(TROPHY.get()));
	public static final RegistryObject<BlockEntityType<TrophyBlockEntity>> TROPHY_BE = OBRegistry.blockEntity("trophy", TrophyBlockEntity::new, TROPHY);

	public static final RegistryObject<GoldenEggBlock> GOLDEN_EGG = OBRegistry.block("golden_egg", () -> new GoldenEggBlock().blockEntity(CurioContent.GOLDEN_EGG_BE, true));
	public static final RegistryObject<BlockEntityType<GoldenEggBlockEntity>> GOLDEN_EGG_BE = OBRegistry.blockEntity("golden_egg", GoldenEggBlockEntity::new, GOLDEN_EGG);

	// ---- itens

	public static final RegistryObject<DevNullItem> DEV_NULL = OBRegistry.item("dev_null", DevNullItem::new);
	public static final RegistryObject<LuggageItem> LUGGAGE = OBRegistry.item("luggage", LuggageItem::new);
	public static final RegistryObject<GoldenEyeItem> GOLDEN_EYE = OBRegistry.ITEMS.register("golden_eye", GoldenEyeItem::new);
	public static final RegistryObject<Item> TASTY_CLAY = OBRegistry.item("tasty_clay", BrickManager.TastyClayItem::new);
	public static final RegistryObject<CursorItem> CURSOR = OBRegistry.item("cursor", CursorItem::new);
	public static final RegistryObject<EpicEraserItem> EPIC_ERASER = OBRegistry.item("epic_eraser", EpicEraserItem::new);
	public static final RegistryObject<SonicGlassesItem> SONIC_GLASSES = OBRegistry.item("sonic_glasses", SonicGlassesItem::new);

	// ---- telas

	public static final RegistryObject<MenuType<DevNullMenu>> DEV_NULL_MENU = OBRegistry.MENUS.register("dev_null", () -> IForgeMenuType.create(DevNullMenu::new));
	public static final RegistryObject<MenuType<LuggageMenu>> LUGGAGE_MENU = OBRegistry.MENUS.register("luggage", () -> IForgeMenuType.create(LuggageMenu::new));

	// ---- entidades

	public static final RegistryObject<EntityType<LuggageEntity>> LUGGAGE_ENTITY = OBRegistry.entity("luggage",
			() -> EntityType.Builder.<LuggageEntity>of(LuggageEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).fireImmune().clientTrackingRange(4).updateInterval(1));
	public static final RegistryObject<EntityType<MiniMeEntity>> MINI_ME = OBRegistry.entity("mini_me",
			() -> EntityType.Builder.<MiniMeEntity>of(MiniMeEntity::new, MobCategory.MISC).sized(0.6F, 0.95F).clientTrackingRange(4).updateInterval(1));
	public static final RegistryObject<EntityType<GoldenEyeEntity>> GOLDEN_EYE_ENTITY = OBRegistry.entity("golden_eye",
			() -> EntityType.Builder.<GoldenEyeEntity>of(GoldenEyeEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(1).setShouldReceiveVelocityUpdates(true));
	public static final RegistryObject<EntityType<FlyingBlockEntity>> FLYING_BLOCK = OBRegistry.entity("block",
			() -> EntityType.Builder.<FlyingBlockEntity>of(FlyingBlockEntity::new, MobCategory.MISC).sized(0.925F, 0.925F).fireImmune().clientTrackingRange(4).updateInterval(1).setShouldReceiveVelocityUpdates(true));

	// ---- encantamentos e receitas

	public static final RegistryObject<Enchantment> EXPLOSIVE = OBRegistry.ENCHANTMENTS.register("explosive", OBEnchantments.Explosive::new);
	public static final RegistryObject<Enchantment> LAST_STAND = OBRegistry.ENCHANTMENTS.register("last_stand", OBEnchantments.LastStand::new);
	public static final RegistryObject<Enchantment> FLIM_FLAM = OBRegistry.ENCHANTMENTS.register("flim_flam", OBEnchantments.FlimFlam::new);

	public static final RegistryObject<RecipeSerializer<EpicEraserItem.Recipe>> ERASER_RECIPE = OBRegistry.RECIPES.register("epic_eraser", () -> new SimpleCraftingRecipeSerializer<>(EpicEraserItem.Recipe::new));
	public static final RegistryObject<RecipeSerializer<GoldenEyeRechargeRecipe>> EYE_RECHARGE_RECIPE = OBRegistry.RECIPES.register("golden_eye_recharge", () -> new SimpleCraftingRecipeSerializer<>(GoldenEyeRechargeRecipe::new));

	private static final DeferredRegister<ResourceLocation> STATS = DeferredRegister.create(Registries.CUSTOM_STAT, OpenBlocks.MODID);
	public static final RegistryObject<ResourceLocation> BRICK_STAT = STATS.register("bricks_dropped", () -> OBRegistry.id("bricks_dropped"));

	public static void init() {
		OBRegistry.inTab(out -> {
			out.accept(GOLDEN_EYE.get());
			final ItemStack drained = new ItemStack(GOLDEN_EYE.get());
			drained.setDamageValue(GoldenEyeItem.MAX_DAMAGE);
			out.accept(drained);
			Trophy.all().forEach(t -> out.accept(t.toStack()));
			for (Supplier<Enchantment> e : java.util.List.<Supplier<Enchantment>>of(EXPLOSIVE, LAST_STAND, FLIM_FLAM)) {
				if (!e.get().isAllowedOnBooks()) continue;
				for (int level = 1; level <= e.get().getMaxLevel(); level++)
					out.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e.get(), level)));
			}
		});
		OBNetwork.toServer(BrickManager.BooPacket.class, BrickManager.BooPacket::write, BrickManager.BooPacket::new, BrickManager.BooPacket::handle);
		FlimFlamHandler.init();
		GraveHandler.init();
		TrophyDrops.init();

		final IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		STATS.register(modBus);
		modBus.addListener((EntityAttributeCreationEvent evt) -> {
			evt.put(LUGGAGE_ENTITY.get(), LuggageEntity.attributes().build());
			evt.put(MINI_ME.get(), MiniMeEntity.attributes().build());
		});
		modBus.addListener((FMLCommonSetupEvent evt) -> evt.enqueueWork(() -> {
			Triggers.init();
			Stats.CUSTOM.get(BRICK_STAT.get(), StatFormatter.DEFAULT);
		}));

		final IEventBus bus = MinecraftForge.EVENT_BUS;
		// por último: se outro mod recusar ou recolher o item, o /dev/null não mexe nele
		bus.addListener(EventPriority.LOWEST, DevNullItem::onPickup);
		bus.addListener(LuggageItem::onJoin);
		bus.addListener(LuggageItem::onExpire);
		bus.addListener(BrickManager::onDrops);
		bus.addListener(LastStandHandler::onHurt);
		bus.addListener(ExplosiveHandler::onFall);
		bus.addListener(ExplosiveHandler::onJump);
		bus.addListener(ExplosiveHandler::onAttack);
		bus.addListener(FlimFlamHandler::onHurt);
		bus.addListener(FlimFlamHandler::onPlayerTick);
		bus.addListener((RegisterCommandsEvent evt) -> FlimFlamCommands.register(evt.getDispatcher()));
	}
}
