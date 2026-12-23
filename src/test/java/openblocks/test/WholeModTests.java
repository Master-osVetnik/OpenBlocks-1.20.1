package openblocks.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.OBRegistry;
import openblocks.OpenBlocks;

/** Conferências sobre o mod inteiro, com todos os lotes juntos. */
@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class WholeModTests {
	/** Itens que o original também não mostrava na aba. */
	private static final Set<String> HIDDEN = Set.of("canvas_glass", "xp_bucket", "height_map");

	@GameTest(template = T.EMPTY)
	public static void criativoMostraTudo(GameTestHelper h) {
		final Set<Item> shown = new HashSet<>();
		OBRegistry.fillTab((ItemStack stack, CreativeModeTab.TabVisibility v) -> {
			T.check(!stack.isEmpty() && stack.getCount() == 1, "item inválido na aba: " + stack);
			shown.add(stack.getItem());
		});
		final Set<String> missing = new TreeSet<>();
		ForgeRegistries.ITEMS.getEntries().forEach(e -> {
			final ResourceLocation id = e.getKey().location();
			if (id.getNamespace().equals(OpenBlocks.MODID) && !shown.contains(e.getValue()) && !HIDDEN.contains(id.getPath()) && !id.getPath().endsWith("_flag")) missing.add(id.getPath());
		});
		T.check(missing.isEmpty(), "fora da aba do criativo: " + missing);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void receitasTodasCarregam(GameTestHelper h) {
		final var files = h.getLevel().getServer().getResourceManager().listResources("recipes", l -> l.getNamespace().equals(OpenBlocks.MODID) && l.getPath().endsWith(".json"));
		T.check(files.size() > 50, "poucas receitas: " + files.size());
		final Set<String> broken = new TreeSet<>();
		for (ResourceLocation file : files.keySet()) {
			final String name = file.getPath().substring("recipes/".length(), file.getPath().length() - ".json".length());
			if (h.getLevel().getRecipeManager().byKey(OBRegistry.id(name)).isEmpty()) broken.add(name);
		}
		T.check(broken.isEmpty(), "receitas que não carregaram: " + broken);
		final List<CraftingRecipe> all = h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
		for (CraftingRecipe r : all)
			if (r.getId().getNamespace().equals(OpenBlocks.MODID) && !r.isSpecial())
				T.check(!r.getResultItem(h.getLevel().registryAccess()).isEmpty(), "receita sem resultado: " + r.getId());
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void nomesEmTodasAsLinguas(GameTestHelper h) throws java.io.IOException {
		for (String lang : List.of("en_us", "pt_br")) {
			final var json = new com.google.gson.JsonObject();
			for (String ns : List.of("openblocks", "openblocks_curio"))
				try (var in = OpenBlocks.class.getResourceAsStream("/assets/" + ns + "/lang/" + lang + ".json")) {
					net.minecraft.util.GsonHelper.parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).entrySet().forEach(e -> json.add(e.getKey(), e.getValue()));
				}
			final Set<String> missing = new TreeSet<>();
			ForgeRegistries.ENTITY_TYPES.getEntries().forEach(e -> {
				if (e.getKey().location().getNamespace().equals(OpenBlocks.MODID) && !json.has(e.getValue().getDescriptionId())) missing.add(e.getValue().getDescriptionId());
			});
			ForgeRegistries.ENCHANTMENTS.getEntries().forEach(e -> {
				if (e.getKey().location().getNamespace().equals(OpenBlocks.MODID) && !json.has(e.getValue().getDescriptionId())) missing.add(e.getValue().getDescriptionId());
			});
			OBRegistry.fillTab((stack, v) -> {
				if (stack.getHoverName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().contains(OpenBlocks.MODID) && !json.has(t.getKey())) missing.add(t.getKey());
			});
			T.check(missing.isEmpty(), lang + " sem nome para " + missing);
		}
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void planadorAbreDepoisDeTeleporte(GameTestHelper h) {
		final var p = T.player(h, new net.minecraft.core.BlockPos(4, 6, 4));
		final var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
		p.setItemInHand(hand, new ItemStack(openblocks.utility.UtilityContent.HANG_GLIDER.get()));
		p.getMainHandItem().use(p.level(), p, hand);
		final var home = p.position();
		p.teleportTo(home.x, home.y + 60, home.z);
		p.getMainHandItem().use(p.level(), p, hand);
		final var near = p.level().getEntitiesOfClass(openblocks.utility.HangGliderEntity.class, p.getBoundingBox().inflate(4));
		final int count = near.size();
		p.getMainHandItem().use(p.level(), p, hand);
		final boolean closed = near.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved);
		T.leave(p);
		T.equal(1, count, "planadores abertos depois do teleporte");
		T.check(closed, "o clique seguinte fecha");
		h.succeed();
	}
}
