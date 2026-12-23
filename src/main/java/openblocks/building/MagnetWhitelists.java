package openblocks.building;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.Config;

/** O que o imã aceita: as regras do original mais as três listas da configuração. */
public final class MagnetWhitelists {
	private MagnetWhitelists() {}

	private static Set<ResourceLocation> entities = Set.of();
	private static Set<ResourceLocation> blocks = Set.of();
	private static Set<ResourceLocation> blockEntities = Set.of();

	static void init() {
		Config.onReload(MagnetWhitelists::reload);
	}

	public static void reload() {
		entities = parse(Config.magnetEntityWhitelist);
		blocks = parse(Config.magnetBlockWhitelist);
		blockEntities = parse(Config.magnetTileEntityWhitelist);
	}

	private static Set<ResourceLocation> parse(String[] names) {
		final Set<ResourceLocation> result = new HashSet<>();
		for (String name : names) {
			final ResourceLocation id = ResourceLocation.tryParse(name);
			if (id != null) result.add(id);
		}
		return Set.copyOf(result);
	}

	/** Entidades vivas são sempre aceitas; isto decide as demais. */
	public static boolean testEntity(Entity e) {
		return e instanceof ItemEntity || e instanceof Boat || e instanceof AbstractMinecart || entities.contains(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
	}

	public static boolean testBlock(Level level, BlockPos pos) {
		final BlockState state = level.getBlockState(pos);
		if (state.isAir()) return false;
		if (state.hasBlockEntity()) {
			final BlockEntity be = level.getBlockEntity(pos);
			return be != null && testBlockEntity(be);
		}
		if (state.getDestroySpeed(level, pos) < 0) return false;
		return state.getRenderShape() == RenderShape.MODEL || blocks.contains(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
	}

	private static boolean testBlockEntity(BlockEntity be) {
		return be instanceof BeaconBlockEntity || be instanceof BrewingStandBlockEntity || be instanceof ChestBlockEntity || be instanceof CommandBlockEntity
				|| be instanceof DispenserBlockEntity || be instanceof EnchantmentTableBlockEntity || be instanceof EnderChestBlockEntity
				|| be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity || be instanceof JukeboxBlockEntity
				|| blockEntities.contains(ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType()));
	}
}
