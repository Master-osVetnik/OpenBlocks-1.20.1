package openblocks.utility;

import com.google.common.collect.ImmutableSet;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.eventbus.api.IEventBus;
import openblocks.Config;
import openblocks.OpenBlocks;

/**
 * Aldeão "audiófilo". Na 1.12 a profissão era sorteada no nascimento, sem bloco de trabalho; aqui é igual, porque
 * reivindicar um bloco (a jukebox, por exemplo) impediria o jogo de abrir se outro mod reivindicasse o mesmo.
 */
public final class RadioVillager {
	private RadioVillager() {}

	private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, OpenBlocks.MODID);
	public static final RegistryObject<VillagerProfession> AUDIOPHILE = PROFESSIONS.register("audiophile", () -> new VillagerProfession("openblocks:audiophile", PoiType.NONE, PoiType.NONE, ImmutableSet.of(), ImmutableSet.of(), null));

	public static void init(IEventBus bus) {
		PROFESSIONS.register(bus);
		MinecraftForge.EVENT_BUS.addListener(RadioVillager::trades);
		MinecraftForge.EVENT_BUS.addListener(RadioVillager::onSpawn);
	}

	private static VillagerTrades.ItemListing buys(Item item, int min, int max) {
		return (entity, random) -> new MerchantOffer(new ItemStack(item, Mth.nextInt(random, min, max)), new ItemStack(Items.EMERALD), 16, 2, 0.05F);
	}

	private static VillagerTrades.ItemListing sells(Item item, int min, int max) {
		return (entity, random) -> new MerchantOffer(new ItemStack(Items.EMERALD, Mth.nextInt(random, min, max)), new ItemStack(item), 12, 10, 0.05F);
	}

	private static void trades(VillagerTradesEvent evt) {
		if (evt.getType() != AUDIOPHILE.get()) return;
		evt.getTrades().get(1).add(buys(Items.NOTE_BLOCK, 5, 7));
		evt.getTrades().get(2).add(sells(Items.JUKEBOX, 10, 15));
		final List<VillagerTrades.ItemListing> records = evt.getTrades().get(3);
		for (Holder<Item> disc : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.MUSIC_DISCS))
			records.add(sells(disc.value(), 3, 6));
	}

	private static void onSpawn(MobSpawnEvent.FinalizeSpawn evt) {
		if (!Config.radioVillagerEnabled || !(evt.getEntity() instanceof Villager villager) || villager.getVillagerData().getProfession() != VillagerProfession.NONE) return;
		if (evt.getLevel().getRandom().nextInt(BuiltInRegistries.VILLAGER_PROFESSION.size()) != 0) return;
		villager.setVillagerData(villager.getVillagerData().setProfession(AUDIOPHILE.get()));
		// aldeão sem bloco de trabalho e sem experiência perde a profissão
		villager.setVillagerXp(1);
	}
}
