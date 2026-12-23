package openblocks.curio.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import openblocks.OpenBlocks;

/**
 * Ícone de cada som para os óculos sônicos (SoundIconRegistry). A tabela do original foi passada para os nomes de som
 * da 1.20; blocos e criaturas que não existiam usam a mesma regra, com a textura do bloco ou as cores do ovo.
 */
final class SoundIcons {
	private SoundIcons() {}

	private static final int WHITE = 0xFFFFFF;
	private static final int RED = 0xFF0000;
	private static final int BLUE = 0x0000FF;

	/** Uma textura do atlas de blocos, com cor e tamanho relativos ao ícone inteiro. */
	record Layer(ResourceLocation texture, int color, float scale) {
		@SuppressWarnings("deprecation")
		TextureAtlasSprite sprite() {
			return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
		}
	}

	/** Camadas do fundo para a frente. */
	record Icon(List<Layer> layers) {
		static Icon of(ResourceLocation texture, int color) {
			return new Icon(List.of(new Layer(texture, color, 1)));
		}

		/** Este ícone na frente de outro, que encolhe na proporção dada. */
		Icon over(Icon back, float ratio) {
			final List<Layer> result = new ArrayList<>();
			for (Layer l : back.layers)
				result.add(new Layer(l.texture, l.color, l.scale * ratio));
			result.addAll(layers);
			return new Icon(result);
		}

		Icon framed(int frameColor) {
			return ob("frame", frameColor).over(this, 0.6f);
		}
	}

	private static Icon ob(String name, int color) {
		return Icon.of(new ResourceLocation(OpenBlocks.MODID, "item/sound_" + name), color);
	}

	private static Icon mc(String texture) {
		return Icon.of(new ResourceLocation(texture), WHITE);
	}

	private static final Icon GENERIC = ob("generic", WHITE);
	private static final Icon UNKNOWN = ob("unknown", WHITE);
	private static final Icon CLICK = ob("click", WHITE);

	/** Prefixo do som (até um ponto) → ícone; vale o prefixo mais longo. */
	private static final Map<String, Icon> PREFIXES = new HashMap<>();
	private static final Map<ResourceLocation, Icon> CACHE = new HashMap<>();

	private static void framed(String prefix, String texture) {
		PREFIXES.put(prefix, mc(texture).framed(WHITE));
	}

	private static void action(String prefix, String texture) {
		PREFIXES.put(prefix, CLICK.over(mc(texture), 1));
	}

	static {
		framed("block.brewing_stand", "block/brewing_stand");
		framed("block.chest", "block/oak_planks");
		framed("block.barrel", "block/oak_planks");
		framed("block.chorus_flower", "block/chorus_flower");
		framed("block.comparator", "block/comparator_on");
		framed("block.dispenser", "block/dispenser_front");
		framed("block.enchantment_table", "block/enchanting_table_top");
		framed("block.end_gateway", "item/end_crystal");
		framed("block.ender_chest", "item/ender_eye");
		framed("block.fence_gate", "block/oak_planks");
		framed("block.fire", "block/fire_0");
		framed("block.furnace", "block/furnace_front_on");
		framed("block.iron_door", "item/iron_door");
		framed("block.iron_trapdoor", "block/iron_trapdoor");
		framed("block.lava", "block/lava_flow");
		framed("block.piston", "block/piston_side");
		framed("block.portal", "block/nether_portal");
		framed("block.redstone_torch", "block/redstone_torch");
		framed("block.tripwire", "block/tripwire_hook");
		framed("block.water", "block/water_flow");
		framed("block.lily_pad", "block/lily_pad");
		framed("block.wooden_door", "item/oak_door");
		framed("block.wooden_trapdoor", "block/oak_trapdoor");
		action("block.metal_pressure_plate", "block/iron_block");
		action("block.stone_button", "block/stone");
		action("block.stone_pressure_plate", "block/stone");
		action("block.wooden_button", "block/oak_planks");
		action("block.wooden_pressure_plate", "block/oak_planks");
		action("block.lever", "block/lever");

		PREFIXES.put("block.note_block", ob("note", WHITE));
		PREFIXES.put("block.note_block.basedrum", ob("note", 0x00FFFF));
		PREFIXES.put("block.note_block.bass", ob("note", 0x0000FF));
		PREFIXES.put("block.note_block.harp", ob("note", 0xFF0000));
		PREFIXES.put("block.note_block.hat", ob("note", 0x00FF00));
		PREFIXES.put("block.note_block.pling", ob("note", 0xFF00FF));
		PREFIXES.put("block.note_block.snare", ob("note", 0xFFFFFF));

		final Icon player = ob("player", WHITE);
		PREFIXES.put("entity.player", player.framed(WHITE));
		framed("entity.player.burp", "item/baked_potato");
		framed("entity.player.levelup", "item/experience_bottle");
		PREFIXES.put("entity.player.death", ob("mob_death", WHITE).framed(WHITE).over(player, 1).framed(RED));
		PREFIXES.put("entity.player.hurt", ob("mob_hurt", WHITE).framed(WHITE).over(player, 1).framed(RED));

		framed("entity.experience_orb", "item/experience_bottle");
		framed("entity.arrow", "item/arrow");
		framed("entity.egg", "item/egg");
		framed("entity.ender_eye", "item/ender_eye");
		framed("entity.ender_pearl", "item/ender_pearl");
		framed("entity.experience_bottle", "item/experience_bottle");
		framed("entity.firework_rocket", "item/firework_rocket");
		PREFIXES.put("entity.item", CLICK);
		framed("entity.item_frame", "item/item_frame");
		framed("entity.leash_knot", "item/lead");
		PREFIXES.put("entity.lightning_bolt", CLICK);
		framed("entity.lingering_potion", "item/lingering_potion");
		framed("entity.minecart", "item/minecart");
		framed("entity.painting", "item/painting");
		framed("entity.snowball", "item/snowball");
		framed("entity.splash_potion", "item/splash_potion");
		framed("entity.tnt", "block/tnt_side");
		framed("entity.armor_stand", "item/armor_stand");
		framed("entity.fishing_bobber", "item/fishing_rod_cast");
		framed("entity.evoker_fangs", "item/fishing_rod_cast");
		PREFIXES.put("entity.generic", GENERIC);
		framed("entity.generic.burn", "block/fire_0");
		PREFIXES.put("entity.generic.death", ob("mob_death", WHITE));
		framed("entity.generic.drink", "item/potion");
		framed("entity.generic.eat", "item/baked_potato");
		PREFIXES.put("entity.generic.extinguish_fire", ob("fizz", WHITE));
		PREFIXES.put("entity.generic.hurt", ob("mob_hurt", WHITE));
		PREFIXES.put("entity.generic.small_fall", ob("mob_hurt", WHITE));
		PREFIXES.put("entity.generic.splash", ob("rain", WHITE));
		PREFIXES.put("entity.generic.swim", ob("fizz", WHITE));

		framed("item.armor.equip_chain", "item/chainmail_chestplate");
		framed("item.armor.equip_diamond", "item/diamond_chestplate");
		framed("item.armor.equip_gold", "item/golden_chestplate");
		framed("item.armor.equip_iron", "item/iron_chestplate");
		framed("item.armor.equip_leather", "item/leather_chestplate");
		framed("item.armor.equip_netherite", "item/netherite_chestplate");
		framed("item.armor.equip_generic", "item/empty_armor_slot_chestplate");
		framed("item.armor.equip_elytra", "item/elytra");
		framed("item.bottle", "item/glass_bottle");
		framed("item.bucket", "item/bucket");
		framed("item.chorus_fruit", "item/popped_chorus_fruit");
		framed("item.elytra", "item/elytra");
		framed("item.firecharge", "item/fire_charge");
		framed("item.flintandsteel", "item/flint_and_steel");
		framed("item.hoe", "item/wooden_hoe");
		framed("item.shield", "item/empty_armor_slot_shield");
		framed("item.shovel", "item/wooden_shovel");

		for (String disc : new String[] { "13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward", "11", "wait", "otherside", "5", "pigstep", "relic" })
			PREFIXES.put("music_disc." + disc, mc("item/music_disc_" + disc).framed(BLUE));
		PREFIXES.put("weather", ob("rain", BLUE));
		PREFIXES.put("ui", CLICK);
	}

	private static final Map<String, Block> BLOCK_ALIASES = Map.of("grass", Blocks.DIRT, "wood", Blocks.OAK_LOG, "metal", Blocks.IRON_BLOCK, "wool", Blocks.WHITE_WOOL);

	static Icon get(ResourceLocation sound) {
		return CACHE.computeIfAbsent(sound, SoundIcons::find);
	}

	private static Icon find(ResourceLocation sound) {
		final String path = sound.getPath();
		if (sound.getNamespace().equals(OpenBlocks.MODID)) {
			if (path.startsWith("elevator.")) return mc("item/ender_pearl").framed(WHITE);
			if (path.startsWith("luggage.eat.item")) return mc("item/apple").framed(WHITE);
			if (path.startsWith("luggage.eat.food")) return mc("item/baked_potato").framed(WHITE);
			if (path.startsWith("crayon.place")) return mc("item/writable_book").framed(WHITE);
			return GENERIC;
		}
		if (!sound.getNamespace().equals("minecraft")) return UNKNOWN;
		for (String prefix = path; !prefix.isEmpty(); prefix = prefix.substring(0, Math.max(0, prefix.lastIndexOf('.')))) {
			final Icon icon = PREFIXES.get(prefix);
			if (icon != null) return icon;
		}
		final String[] parts = path.split("\\.");
		if (parts.length < 3) return UNKNOWN;
		return switch (parts[0]) {
			case "block" -> block(parts[1], parts[2]);
			case "entity" -> entity(parts[1], parts[2]);
			default -> UNKNOWN;
		};
	}

	private static Icon block(String name, String action) {
		final ResourceLocation id = new ResourceLocation(name);
		final Block block = BLOCK_ALIASES.containsKey(name)? BLOCK_ALIASES.get(name) : BuiltInRegistries.BLOCK.get(id);
		if (block == Blocks.AIR) return UNKNOWN;
		@SuppressWarnings("deprecation")
		final ResourceLocation texture = Minecraft.getInstance().getBlockRenderer().getBlockModel(block.defaultBlockState()).getParticleIcon().contents().name();
		final Icon icon = Icon.of(texture, WHITE);
		return switch (action) {
			case "break" -> mc("block/destroy_stage_5").over(icon, 1).framed(WHITE);
			case "fall" -> ob("mob_hurt", WHITE).over(icon, 1).framed(WHITE);
			case "hit" -> mc("item/diamond_shovel").over(icon, 1).framed(WHITE);
			case "place" -> icon.framed(WHITE);
			case "step" -> mc("item/diamond_boots").over(icon, 1).framed(WHITE);
			default -> UNKNOWN.over(icon, 1);
		};
	}

	private static Icon entity(String name, String action) {
		final ResourceLocation id = new ResourceLocation(name);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return UNKNOWN;
		final EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
		final SpawnEggItem egg = SpawnEggItem.byId(type);
		final int primary = egg == null? WHITE : egg.getColor(0);
		final int secondary = egg == null? 0 : egg.getColor(1);
		final boolean hostile = type.getCategory() == MobCategory.MONSTER && type != EntityType.ZOMBIFIED_PIGLIN;
		final String texture = action.startsWith("death")? "mob_death" : action.startsWith("hurt")? "mob_hurt" : hostile? "mob_hostile" : "mob_friendly";
		return ob(texture, primary).framed(secondary);
	}
}
