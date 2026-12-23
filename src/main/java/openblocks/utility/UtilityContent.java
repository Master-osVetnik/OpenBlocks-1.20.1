package openblocks.utility;

import static openblocks.OBRegistry.*;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.registries.RegistryObject;
import openblocks.OBRegistry;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.network.OBNetwork;

/** Lote 1: transporte, exploração e utilidades simples. */
public final class UtilityContent {
	private UtilityContent() {}

	public static final Map<DyeColor, RegistryObject<ElevatorBlock>> ELEVATORS = colored("elevator", ElevatorBlock::new, (c, b) -> new ColoredBlockItem(b, c, "block.openblocks.elevator"), true);
	public static final Map<DyeColor, RegistryObject<ElevatorBlock.Rotating>> ROTATING_ELEVATORS = colored("rotating_elevator", ElevatorBlock.Rotating::new, (c, b) -> new ColoredBlockItem(b, c, "block.openblocks.elevator_rotating"), true);

	public static final RegistryObject<JadedLadderBlock> LADDER = block("ladder", JadedLadderBlock::new);
	public static final RegistryObject<RopeLadderBlock> ROPE_LADDER = block("rope_ladder", RopeLadderBlock::new);
	public static final RegistryObject<ScaffoldingBlock> SCAFFOLDING = block("scaffolding", ScaffoldingBlock::new, ScaffoldingBlock.Item::new);
	public static final RegistryObject<SpongeBlock> SPONGE = block("sponge", SpongeBlock::new);
	public static final RegistryObject<BigButtonBlock> BIG_BUTTON = block("big_button", () -> new BigButtonBlock(false).blockEntity(UtilityContent.BIG_BUTTON_BE, false));
	public static final RegistryObject<BigButtonBlock> BIG_BUTTON_WOOD = block("big_button_wood", () -> new BigButtonBlock(true).blockEntity(UtilityContent.BIG_BUTTON_BE, false));
	public static final RegistryObject<PathBlock> PATH = block("path", PathBlock::new);
	public static final Map<DyeColor, RegistryObject<FlagBlock>> FLAGS = colored("flag", c -> new FlagBlock(c).blockEntity(UtilityContent.FLAG_BE, false), (c, b) -> new FlagItem(b, c), false);

	public static final RegistryObject<BlockEntityType<BigButtonBlockEntity>> BIG_BUTTON_BE = blockEntity("big_button", BigButtonBlockEntity::new, BIG_BUTTON, BIG_BUTTON_WOOD);
	public static final RegistryObject<BlockEntityType<FlagBlockEntity>> FLAG_BE = blockEntity("flag", FlagBlockEntity::new, FLAGS);
	public static final RegistryObject<MenuType<BigButtonMenu>> BIG_BUTTON_MENU = blockMenu("big_button", BigButtonBlockEntity.class, BigButtonMenu::new);

	public static final RegistryObject<HangGliderItem> HANG_GLIDER = item("hang_glider", HangGliderItem::new);
	public static final RegistryObject<Item> GLIDER_WING = item("glider_wing", () -> new Item(new Item.Properties()));
	public static final RegistryObject<SleepingBagItem> SLEEPING_BAG = item("sleeping_bag", SleepingBagItem::new);
	public static final RegistryObject<SpongeOnAStickItem> SPONGE_ON_A_STICK = item("sponge_on_a_stick", SpongeOnAStickItem::new);
	public static final RegistryObject<SlimalyzerItem> SLIMALYZER = item("slimalyzer", SlimalyzerItem::new);
	public static final RegistryObject<PedometerItem> PEDOMETER = item("pedometer", PedometerItem::new);
	public static final RegistryObject<WrenchItem> WRENCH = item("wrench", WrenchItem::new);

	public static final RegistryObject<EntityType<HangGliderEntity>> HANG_GLIDER_ENTITY = entity("hang_glider", () -> EntityType.Builder.<HangGliderEntity>of(HangGliderEntity::new, MobCategory.MISC)
			.sized(0.6F, 1.8F).clientTrackingRange(4).updateInterval(1).noSave().noSummon().fireImmune());

	private static Set<EntityType<?>> disabledMobs;

	public static void init() {
		OBRegistry.tabIcon(() -> new ItemStack(FLAGS.get(DyeColor.LIME).get()));
		inTab(out -> out.accept(new ItemStack(FLAGS.get(DyeColor.LIME).get())));
		OBNetwork.toServer(ElevatorHandler.MovementPacket.class, ElevatorHandler.MovementPacket::write, ElevatorHandler.MovementPacket::new, ElevatorHandler.MovementPacket::handle);
		Config.onReload(ElevatorRules::reset);
		Config.onReload(() -> disabledMobs = null);
		MinecraftForge.EVENT_BUS.addListener(SleepingBagItem::onBedCheck);
		MinecraftForge.EVENT_BUS.addListener(UtilityContent::blockDisabledMobs);
	}

	private static void blockDisabledMobs(EntityJoinLevelEvent evt) {
		if (disabledMobs == null) {
			final Set<EntityType<?>> result = new HashSet<>();
			for (String name : Config.disableMobNames) {
				final ResourceLocation id = ResourceLocation.tryParse(name);
				if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) result.add(BuiltInRegistries.ENTITY_TYPE.get(id));
				else OpenBlocks.LOG.warn("Mob desconhecido em disableMobNames: {}", name);
			}
			disabledMobs = result;
		}
		if (disabledMobs.contains(evt.getEntity().getType())) evt.setCanceled(true);
	}
}
