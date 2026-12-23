package openblocks.building;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.OpenBlocks;

/**
 * Identifica o mod de um item e o endereço de doação dele. Endereços vêm da tabela do original e de mensagens entre mods
 * ("donateUrl"); sem um deles, vale a página que o próprio mod declara. Nada é consultado na internet.
 */
public final class DonationUrls {
	private DonationUrls() {}

	private static final Map<String, String> URLS = new HashMap<>();

	private static void add(String url, String... mods) {
		for (String mod : mods)
			URLS.put(mod, url);
	}

	static {
		add("http://www.computercraft.info/donate/", "computercraft", "ccturtle", "billund");
		add("http://www.minecraftforum.net/topic/1659892-", "tconstruct");
		add("http://www.minecraftforum.net/topic/2028696-", "arsmagica2");
		add("http://ae-mod.info/", "appliedenergistics");
		add("http://www.bibliocraftmod.com/", "bibliocraft");
		add("http://www.minecraftforum.net/topic/1324321-", "extrabees", "extratrees");
		add("http://www.minecraftforge.net/forum/index.php/topic,13677.0.html", "biomesoplenty");
		add("http://minecraft.curseforge.com/mc-mods/buildcraft/", "buildcraftbuilders", "buildcraftcore", "buildcraftenergy", "buildcraftfactory", "buildcraftsilicon", "buildcrafttransport");
		add("http://www.minecraftforum.net/topic/909223-", "enderstorage", "chickenchunks", "translocator", "wrcbe");
		add("http://www.minecraftforum.net/topic/1776056-", "extrautilities");
		add("http://ichun.us/mods/", "gravigun", "hatstand", "portalgun");
		add("http://wiki.industrial-craft.net/index.php?title=Main_Page", "ic2");
		add("https://flattr.com/profile/MysteriousAges", "magicbees");
		add("http://machinemuse.net/", "powersuits");
		add("http://railcraft.wikispaces.com/", "railcraft");
		add("http://stevescarts2.wikispaces.com/", "stevescarts");
	}

	static void receiveMessages() {
		InterModComms.getMessages(OpenBlocks.MODID, "donateUrl"::equalsIgnoreCase).forEach(m -> {
			if (m.messageSupplier().get() instanceof String url) URLS.put(m.senderModId().toLowerCase(Locale.ROOT), url);
		});
	}

	/** Mod dono do item; null se for do próprio jogo ou desconhecido. */
	public static ModContainer findMod(ItemStack stack) {
		final String mod = stack.isEmpty()? null : ForgeRegistries.ITEMS.getKey(stack.getItem()).getNamespace();
		return mod == null || mod.equals("minecraft")? null : ModList.get().getModContainerById(mod).orElse(null);
	}

	/** Endereço http(s), ou null. */
	public static String getUrl(ModContainer mod) {
		if (mod == null) return null;
		final String known = URLS.get(mod.getModId());
		final String url = known != null? known : mod.getModInfo().getConfig().<Object>getConfigElement("displayURL").map(Object::toString).orElse("");
		return url.startsWith("http://") || url.startsWith("https://")? url : null;
	}

	/** Autores declarados pelo mod, separados por vírgula. */
	public static String getAuthors(ModContainer mod) {
		return mod == null? "" : mod.getModInfo().getConfig().<Object>getConfigElement("authors")
				.map(a -> a instanceof Iterable<?> list? join(list) : a.toString()).orElse("");
	}

	private static String join(Iterable<?> list) {
		final StringBuilder result = new StringBuilder();
		for (Object o : list)
			result.append(result.isEmpty()? "" : ", ").append(o);
		return result.toString();
	}
}
