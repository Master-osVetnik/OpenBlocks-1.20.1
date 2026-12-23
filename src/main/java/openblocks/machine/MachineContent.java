package openblocks.machine;

import static openblocks.OBRegistry.*;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import openblocks.Config;
import openblocks.core.OBBlock;

/** Lote 2: máquinas, tanques e experiência líquida. */
public final class MachineContent {
	private MachineContent() {}

	public static final RegistryObject<OBBlock> HEAL = block("heal", () -> new OBBlock(OBBlock.rock()).blockEntity(MachineContent.HEAL_BE, true));
	public static final RegistryObject<TargetBlock> TARGET = block("target", () -> new TargetBlock().blockEntity(MachineContent.TARGET_BE, true));
	public static final RegistryObject<TankBlock> TANK = block("tank", () -> new TankBlock().blockEntity(MachineContent.TANK_BE, true), TankBlockItem::new);
	public static final RegistryObject<FanBlock> FAN = block("fan", () -> new FanBlock().blockEntity(MachineContent.FAN_BE, true));
	public static final RegistryObject<XpDrainBlock> XP_DRAIN = block("xp_drain", () -> new XpDrainBlock().blockEntity(MachineContent.XP_DRAIN_BE, true));
	public static final RegistryObject<XpShowerBlock> XP_SHOWER = block("xp_shower", () -> new XpShowerBlock().blockEntity(MachineContent.XP_SHOWER_BE, true));
	public static final RegistryObject<OBBlock.Four> XP_BOTTLER = block("xp_bottler", () -> new OBBlock.Four(OBBlock.rock()).blockEntity(MachineContent.XP_BOTTLER_BE, true));
	public static final RegistryObject<VacuumHopperBlock> VACUUM_HOPPER = block("vacuum_hopper", () -> new VacuumHopperBlock().blockEntity(MachineContent.VACUUM_HOPPER_BE, true));
	public static final RegistryObject<SprinklerBlock> SPRINKLER = block("sprinkler", () -> new SprinklerBlock().blockEntity(MachineContent.SPRINKLER_BE, true));
	public static final RegistryObject<AutoAnvilBlock> AUTO_ANVIL = block("auto_anvil", () -> new AutoAnvilBlock().blockEntity(MachineContent.AUTO_ANVIL_BE, true));
	public static final RegistryObject<AutoEnchantmentTableBlock> AUTO_ENCHANTMENT_TABLE = block("auto_enchantment_table", () -> new AutoEnchantmentTableBlock().blockEntity(MachineContent.AUTO_ENCHANTMENT_TABLE_BE, true));
	public static final RegistryObject<BlockManipulatorBlock> BLOCK_BREAKER = block("block_breaker", () -> new BlockManipulatorBlock().blockEntity(MachineContent.BLOCK_BREAKER_BE, true));
	public static final RegistryObject<BlockManipulatorBlock> BLOCK_PLACER = block("block_placer", () -> new BlockManipulatorBlock().blockEntity(MachineContent.BLOCK_PLACER_BE, true));
	public static final RegistryObject<OBBlock.Six> ITEM_DROPPER = block("item_dropper", () -> new OBBlock.Six(OBBlock.rock()).blockEntity(MachineContent.ITEM_DROPPER_BE, false));
	public static final RegistryObject<CannonBlock> CANNON = block("cannon", () -> new CannonBlock().blockEntity(MachineContent.CANNON_BE, true), CannonBlockItem::new);
	public static final RegistryObject<BearTrapBlock> BEAR_TRAP = block("beartrap", () -> new BearTrapBlock().blockEntity(MachineContent.BEAR_TRAP_BE, true));

	public static final RegistryObject<PointerItem> POINTER = item("pointer", PointerItem::new);
	public static final RegistryObject<XpBucketItem> XP_BUCKET = ITEMS.register("xp_bucket", XpBucketItem::new);

	public static final RegistryObject<BlockEntityType<HealBlockEntity>> HEAL_BE = blockEntity("heal", HealBlockEntity::new, HEAL);
	public static final RegistryObject<BlockEntityType<TargetBlockEntity>> TARGET_BE = blockEntity("target", TargetBlockEntity::new, TARGET);
	public static final RegistryObject<BlockEntityType<TankBlockEntity>> TANK_BE = blockEntity("tank", TankBlockEntity::new, TANK);
	public static final RegistryObject<BlockEntityType<FanBlockEntity>> FAN_BE = blockEntity("fan", FanBlockEntity::new, FAN);
	public static final RegistryObject<BlockEntityType<XpDrainBlockEntity>> XP_DRAIN_BE = blockEntity("xp_drain", XpDrainBlockEntity::new, XP_DRAIN);
	public static final RegistryObject<BlockEntityType<XpShowerBlockEntity>> XP_SHOWER_BE = blockEntity("xp_shower", XpShowerBlockEntity::new, XP_SHOWER);
	public static final RegistryObject<BlockEntityType<XpBottlerBlockEntity>> XP_BOTTLER_BE = blockEntity("xp_bottler", XpBottlerBlockEntity::new, XP_BOTTLER);
	public static final RegistryObject<BlockEntityType<VacuumHopperBlockEntity>> VACUUM_HOPPER_BE = blockEntity("vacuum_hopper", VacuumHopperBlockEntity::new, VACUUM_HOPPER);
	public static final RegistryObject<BlockEntityType<SprinklerBlockEntity>> SPRINKLER_BE = blockEntity("sprinkler", SprinklerBlockEntity::new, SPRINKLER);
	public static final RegistryObject<BlockEntityType<AutoAnvilBlockEntity>> AUTO_ANVIL_BE = blockEntity("auto_anvil", AutoAnvilBlockEntity::new, AUTO_ANVIL);
	public static final RegistryObject<BlockEntityType<AutoEnchantmentTableBlockEntity>> AUTO_ENCHANTMENT_TABLE_BE = blockEntity("auto_enchantment_table", AutoEnchantmentTableBlockEntity::new, AUTO_ENCHANTMENT_TABLE);
	public static final RegistryObject<BlockEntityType<BlockBreakerBlockEntity>> BLOCK_BREAKER_BE = blockEntity("block_breaker", BlockBreakerBlockEntity::new, BLOCK_BREAKER);
	public static final RegistryObject<BlockEntityType<BlockPlacerBlockEntity>> BLOCK_PLACER_BE = blockEntity("block_placer", BlockPlacerBlockEntity::new, BLOCK_PLACER);
	public static final RegistryObject<BlockEntityType<ItemDropperBlockEntity>> ITEM_DROPPER_BE = blockEntity("item_dropper", ItemDropperBlockEntity::new, ITEM_DROPPER);
	public static final RegistryObject<BlockEntityType<CannonBlockEntity>> CANNON_BE = blockEntity("cannon", CannonBlockEntity::new, CANNON);
	public static final RegistryObject<BlockEntityType<BearTrapBlockEntity>> BEAR_TRAP_BE = blockEntity("beartrap", BearTrapBlockEntity::new, BEAR_TRAP);

	public static final RegistryObject<MenuType<MachineMenus.XpBottler>> XP_BOTTLER_MENU = blockMenu("xp_bottler", XpBottlerBlockEntity.class, MachineMenus.XpBottler::new);
	public static final RegistryObject<MenuType<MachineMenus.VacuumHopper>> VACUUM_HOPPER_MENU = blockMenu("vacuum_hopper", VacuumHopperBlockEntity.class, MachineMenus.VacuumHopper::new);
	public static final RegistryObject<MenuType<MachineMenus.Sprinkler>> SPRINKLER_MENU = blockMenu("sprinkler", SprinklerBlockEntity.class, MachineMenus.Sprinkler::new);
	public static final RegistryObject<MenuType<MachineMenus.AutoAnvil>> AUTO_ANVIL_MENU = blockMenu("auto_anvil", AutoAnvilBlockEntity.class, MachineMenus.AutoAnvil::new);
	public static final RegistryObject<MenuType<MachineMenus.AutoEnchantmentTable>> AUTO_ENCHANTMENT_TABLE_MENU = blockMenu("auto_enchantment_table", AutoEnchantmentTableBlockEntity.class, MachineMenus.AutoEnchantmentTable::new);
	public static final RegistryObject<MenuType<MachineMenus.BlockPlacer>> BLOCK_PLACER_MENU = blockMenu("block_placer", BlockPlacerBlockEntity.class, MachineMenus.BlockPlacer::new);
	public static final RegistryObject<MenuType<MachineMenus.ItemDropper>> ITEM_DROPPER_MENU = blockMenu("item_dropper", ItemDropperBlockEntity.class, MachineMenus.ItemDropper::new);

	public static final RegistryObject<EntityType<XpOrbNoFlyEntity>> XP_ORB_NO_FLY = entity("xp_orb_no_fly", () -> EntityType.Builder.<XpOrbNoFlyEntity>of(XpOrbNoFlyEntity::new, MobCategory.MISC)
			.sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(1));
	public static final RegistryObject<EntityType<ItemProjectileEntity>> ITEM_PROJECTILE = entity("item_projectile", () -> EntityType.Builder.<ItemProjectileEntity>of(ItemProjectileEntity::new, MobCategory.MISC)
			.sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(1));

	public static void init() {
		XpJuice.init();
		inTab(out -> {
			if (Config.showXpBucketInCreative) out.accept(new ItemStack(XP_BUCKET.get()));
		});
		inTab(MachineContent::addFilledTanks);
		Config.onReload(FluidXpUtils::reset);
		Config.onReload(BucketHandlers::reset);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, BucketHandlers::onXpBucketFill);
		MinecraftForge.EVENT_BUS.addListener(BucketHandlers::onTankBucketFill);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, DropCapture::onEntityJoin);
	}

	/** Tanques cheios só aparecem na busca do criativo. */
	private static void addFilledTanks(CreativeModeTab.Output out) {
		if (!Config.displayAllFilledTanks) return;
		for (Fluid fluid : ForgeRegistries.FLUIDS.getValues()) {
			final ItemStack stack = TankBlockItem.filled(fluid);
			if (!stack.isEmpty()) out.accept(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
		}
	}
}
