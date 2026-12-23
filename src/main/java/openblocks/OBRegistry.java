package openblocks;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registros do mod e atalhos usados pelos módulos de conteúdo. */
public final class OBRegistry {
	private OBRegistry() {}

	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, OpenBlocks.MODID);
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, OpenBlocks.MODID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, OpenBlocks.MODID);
	public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, OpenBlocks.MODID);
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, OpenBlocks.MODID);
	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, OpenBlocks.MODID);
	public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, OpenBlocks.MODID);
	public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, OpenBlocks.MODID);
	public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, OpenBlocks.MODID);
	public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, OpenBlocks.MODID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OpenBlocks.MODID);

	private static final List<Consumer<CreativeModeTab.Output>> TAB_CONTENTS = new ArrayList<>();
	private static Supplier<ItemStack> tabIcon = () -> ItemStack.EMPTY;

	static {
		TABS.register("openblocks", () -> CreativeModeTab.builder()
				.title(Component.translatable("itemGroup.tabOpenBlocks"))
				.icon(() -> tabIcon.get())
				.displayItems((params, out) -> fillTab(out))
				.build());
	}

	static void register(IEventBus bus) {
		for (DeferredRegister<?> r : List.of(BLOCKS, ITEMS, BLOCK_ENTITIES, ENTITIES, MENUS, SOUNDS, ENCHANTMENTS, RECIPES, FLUIDS, FLUID_TYPES, TABS))
			r.register(bus);
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(OpenBlocks.MODID, path);
	}

	// ---- aba criativa

	/** Tudo o que aparece na aba do criativo. */
	public static void fillTab(CreativeModeTab.Output out) {
		TAB_CONTENTS.forEach(c -> c.accept(out));
	}

	public static void tabIcon(Supplier<ItemStack> icon) {
		tabIcon = icon;
	}

	public static void inTab(Supplier<? extends Item> item) {
		TAB_CONTENTS.add(out -> out.accept(item.get()));
	}

	/** Conteúdo variável da aba (itens com NBT, livros encantados etc). */
	public static void inTab(Consumer<CreativeModeTab.Output> contents) {
		TAB_CONTENTS.add(contents);
	}

	// ---- blocos e itens

	/** Bloco sem item. */
	public static <B extends Block> RegistryObject<B> blockOnly(String name, Supplier<B> block) {
		return BLOCKS.register(name, block);
	}

	/** Bloco com BlockItem comum, já incluído na aba criativa. */
	public static <B extends Block> RegistryObject<B> block(String name, Supplier<B> block) {
		return block(name, block, b -> new BlockItem(b, new Item.Properties()));
	}

	/** Bloco com item próprio, já incluído na aba criativa. */
	public static <B extends Block> RegistryObject<B> block(String name, Supplier<B> block, Function<B, ? extends Item> item) {
		final RegistryObject<B> result = BLOCKS.register(name, block);
		inTab(ITEMS.register(name, () -> item.apply(result.get())));
		return result;
	}

	/** 16 blocos coloridos com ids "&lt;cor&gt;_&lt;sufixo&gt;" (no original era um único id com metadados). */
	public static <B extends Block> Map<DyeColor, RegistryObject<B>> colored(String suffix, Function<DyeColor, B> block, BiFunction<DyeColor, B, ? extends Item> item, boolean allInTab) {
		final Map<DyeColor, RegistryObject<B>> result = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			final String name = color.getName() + "_" + suffix;
			final RegistryObject<B> b = BLOCKS.register(name, () -> block.apply(color));
			final RegistryObject<Item> i = ITEMS.register(name, () -> item.apply(color, b.get()));
			if (allInTab) inTab(i);
			result.put(color, b);
		}
		return result;
	}

	public static <I extends Item> RegistryObject<I> item(String name, Supplier<I> item) {
		final RegistryObject<I> result = ITEMS.register(name, item);
		inTab(result);
		return result;
	}

	// ---- demais registros

	@SafeVarargs
	public static <T extends BlockEntity> RegistryObject<BlockEntityType<T>> blockEntity(String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block>... blocks) {
		return BLOCK_ENTITIES.register(name, () -> {
			final Block[] valid = new Block[blocks.length];
			for (int i = 0; i < blocks.length; i++)
				valid[i] = blocks[i].get();
			return BlockEntityType.Builder.of(factory, valid).build(null);
		});
	}

	public static <T extends BlockEntity> RegistryObject<BlockEntityType<T>> blockEntity(String name, BlockEntityType.BlockEntitySupplier<T> factory, Map<?, ? extends Supplier<? extends Block>> blocks) {
		return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(factory, blocks.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));
	}

	@FunctionalInterface
	public interface MenuFactory<M extends AbstractContainerMenu, T extends BlockEntity> {
		M create(int id, Inventory inventory, T owner);
	}

	/** Menu ligado a um BlockEntity: o servidor deve abrir com NetworkHooks.openScreen(player, provider, pos). */
	public static <M extends AbstractContainerMenu, T extends BlockEntity> RegistryObject<MenuType<M>> blockMenu(String name, Class<T> cls, MenuFactory<M, T> factory) {
		return MENUS.register(name, () -> IForgeMenuType.create((id, inv, buf) -> {
			final BlockPos pos = buf.readBlockPos();
			final BlockEntity be = inv.player.level().getBlockEntity(pos);
			if (!cls.isInstance(be)) throw new IllegalStateException("BlockEntity inesperado em " + pos + ": " + be);
			return factory.create(id, inv, cls.cast(be));
		}));
	}

	public static <T extends net.minecraft.world.entity.Entity> RegistryObject<EntityType<T>> entity(String name, Supplier<EntityType.Builder<T>> builder) {
		return ENTITIES.register(name, () -> builder.get().build(OpenBlocks.MODID + ":" + name));
	}

	public static RegistryObject<SoundEvent> sound(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
	}

	/** Verdadeiro se o estado pertence a algum bloco do mapa colorido. */
	public static boolean isAny(Map<?, ? extends Supplier<? extends Block>> blocks, BlockState state) {
		for (Supplier<? extends Block> b : blocks.values())
			if (state.is(b.get())) return true;
		return false;
	}
}
