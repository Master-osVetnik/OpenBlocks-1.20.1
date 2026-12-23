package openblocks.curio.trophy;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import openblocks.OpenBlocks;
import openblocks.curio.CurioContent;

/** Tipos de troféu. Wither e dragão ficam de fora, como no original. */
public final class Trophy {
	public static final String TAG_ENTITY = "entity_id";

	private static final Map<EntityType<?>, Trophy> BY_TYPE = new LinkedHashMap<>();

	static {
		add(EntityType.WOLF);
		add(EntityType.CHICKEN, TrophyBehaviors.drop(10000, Items.EGG, SoundEvents.CHICKEN_EGG));
		add(EntityType.COW, TrophyBehaviors.drop(20000, Items.LEATHER));
		add(EntityType.CREEPER, TrophyBehaviors.CREEPER);
		add(EntityType.SKELETON, TrophyBehaviors.SKELETON);
		add(EntityType.ZOMBIFIED_PIGLIN, TrophyBehaviors.drop(20000, Items.GOLD_NUGGET));
		add(EntityType.BAT, 1.0, -0.3, TrophyBehaviors.NONE);
		add(EntityType.ZOMBIE);
		add(EntityType.WITCH, 0.35, 0, TrophyBehaviors.WITCH);
		add(EntityType.VILLAGER);
		add(EntityType.OCELOT);
		add(EntityType.SHEEP);
		add(EntityType.BLAZE, TrophyBehaviors.BLAZE);
		add(EntityType.SILVERFISH);
		add(EntityType.SPIDER);
		add(EntityType.CAVE_SPIDER, TrophyBehaviors.CAVE_SPIDER);
		add(EntityType.SLIME, 0.6, 0, TrophyBehaviors.NONE);
		add(EntityType.GHAST, 0.1, 0.3, TrophyBehaviors.NONE);
		add(EntityType.ENDERMAN, 0.3, 0, TrophyBehaviors.ENDERMAN);
		add(EntityType.MAGMA_CUBE, 0.6, 0, TrophyBehaviors.NONE);
		add(EntityType.SQUID, 0.3, 0.5, TrophyBehaviors.SQUID);
		add(EntityType.MOOSHROOM, TrophyBehaviors.MOOSHROOM);
		add(EntityType.IRON_GOLEM, 0.3, 0, TrophyBehaviors.NONE);
		add(EntityType.SNOW_GOLEM, TrophyBehaviors.SNOWMAN);
		add(EntityType.PIG, TrophyBehaviors.drop(20000, Items.PORKCHOP));
		add(EntityType.ENDERMITE);
		add(EntityType.GUARDIAN, TrophyBehaviors.GUARDIAN);
		add(EntityType.RABBIT, TrophyBehaviors.drop(20000, Items.CARROT));
		add(EntityType.POLAR_BEAR, TrophyBehaviors.drop(20000, Items.COD));
		add(EntityType.SHULKER, TrophyBehaviors.SHULKER);
		add(EntityType.HORSE, 0.35, 0, TrophyBehaviors.drop(20000, Items.WHEAT));
		add(EntityType.SKELETON_HORSE, 0.35, 0, TrophyBehaviors.drop(20000, Items.BONE));
		add(EntityType.ZOMBIE_HORSE, 0.35, 0, TrophyBehaviors.drop(20000, Items.ROTTEN_FLESH));
		add(EntityType.DONKEY, 0.35, 0, TrophyBehaviors.drop(20000, Items.WHEAT));
		add(EntityType.MULE, 0.35, 0, TrophyBehaviors.drop(20000, Items.WHEAT));
		add(EntityType.LLAMA, 0.35, 0, TrophyBehaviors.LLAMA);
		add(EntityType.ELDER_GUARDIAN, 0.2, 0.3, TrophyBehaviors.GUARDIAN);
		add(EntityType.WITHER_SKELETON, TrophyBehaviors.drop(50000, Items.WITHER_SKELETON_SKULL));
		add(EntityType.STRAY, TrophyBehaviors.SKELETON);
		add(EntityType.HUSK, TrophyBehaviors.drop(20000, Items.FEATHER));
		add(EntityType.ZOMBIE_VILLAGER);
		add(EntityType.EVOKER, TrophyBehaviors.EVOKER);
		add(EntityType.VEX);
		add(EntityType.VINDICATOR, TrophyBehaviors.drop(20000, Items.IRON_AXE));
	}

	private static void add(EntityType<? extends Mob> type) {
		add(type, TrophyBehaviors.NONE);
	}

	private static void add(EntityType<? extends Mob> type, TrophyBehaviors.Behavior behavior) {
		add(type, 0.4, 0, behavior);
	}

	private static void add(EntityType<? extends Mob> type, double scale, double offset, TrophyBehaviors.Behavior behavior) {
		BY_TYPE.put(type, new Trophy(type, scale, offset, behavior));
	}

	public final EntityType<? extends Mob> type;
	public final double scale;
	public final double verticalOffset;
	private final TrophyBehaviors.Behavior behavior;

	private Trophy(EntityType<? extends Mob> type, double scale, double verticalOffset, TrophyBehaviors.Behavior behavior) {
		this.type = type;
		this.scale = scale;
		this.verticalOffset = verticalOffset;
		this.behavior = behavior;
	}

	public static Collection<Trophy> all() {
		return Collections.unmodifiableCollection(BY_TYPE.values());
	}

	/** Os gatos de vila eram jaguatiricas até a 1.13, então dão o troféu dela. */
	public static Trophy byType(EntityType<?> type) {
		return BY_TYPE.get(type == EntityType.CAT? EntityType.OCELOT : type);
	}

	public static Trophy byId(String id) {
		final ResourceLocation location = ResourceLocation.tryParse(id);
		if (location == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(location)) return null;
		return BY_TYPE.get(BuiltInRegistries.ENTITY_TYPE.get(location));
	}

	public static Trophy fromStack(ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		return tag == null? null : byId(tag.getString(TAG_ENTITY));
	}

	public String id() {
		return EntityType.getKey(type).toString();
	}

	public ItemStack toStack() {
		final ItemStack stack = new ItemStack(CurioContent.TROPHY.get());
		stack.getOrCreateTag().putString(TAG_ENTITY, id());
		return stack;
	}

	/** Entidade solta (fora do mundo), para desenhar ou tocar o som. */
	public Mob createEntity(Level level) {
		try {
			return type.create(level);
		} catch (Exception e) {
			OpenBlocks.LOG.warn("Failed to create dummy entity for trophy {}", id(), e);
			return null;
		}
	}

	void playSound(Level level, BlockPos pos) {
		final Mob mob = createEntity(level);
		if (mob == null) return;
		mob.setPos(pos.getX(), pos.getY(), pos.getZ());
		mob.playAmbientSound();
	}

	/** Devolve quantos ticks até poder ativar de novo. */
	int activate(TrophyBlockEntity tile, net.minecraft.server.level.ServerPlayer player) {
		return behavior.activate(tile.getLevel(), tile.getBlockPos(), player);
	}
}
