package openblocks.curio.flimflam;

import java.util.Map;
import java.util.Random;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.text.WordUtils;

/** Gera nomes de heróis e histórias de itens; as listas de palavras são as do original. */
@SuppressWarnings("deprecation")
public final class LoreGenerator {
	private LoreGenerator() {}

	@FunctionalInterface
	private interface Gen {
		String generate(Random random, Map<String, String> params);
	}

	private static Gen[] convert(Object... args) {
		final Gen[] result = new Gen[args.length];
		for (int i = 0; i < args.length; i++) {
			final Object arg = args[i];
			result[i] = arg instanceof Gen gen? gen : (r, p) -> arg.toString();
		}
		return result;
	}

	private static Gen alt(Object... args) {
		final Gen[] parts = convert(args);
		return (r, p) -> parts[r.nextInt(parts.length)].generate(r, p);
	}

	/** Partes separadas por espaço, pulando as vazias. */
	private static Gen seq(Object... args) {
		return join(" ", convert(args));
	}

	private static Gen word(Object... args) {
		return join("", convert(args));
	}

	private static Gen join(String separator, Gen[] parts) {
		return (r, p) -> {
			final StringBuilder result = new StringBuilder();
			for (Gen part : parts) {
				final String text = part.generate(r, p);
				if (text.isEmpty()) continue;
				if (result.length() > 0) result.append(separator);
				result.append(text);
			}
			return result.toString();
		};
	}

	private static Gen capitalize(Gen gen) {
		return (r, p) -> WordUtils.capitalize(gen.generate(r, p));
	}

	private static Gen capitalizeFully(Gen gen) {
		return (r, p) -> WordUtils.capitalizeFully(gen.generate(r, p));
	}

	private static Gen opt(float probability, Gen gen) {
		return (r, p) -> r.nextFloat() < probability? gen.generate(r, p) : "";
	}

	private static Gen sub(String key, String defaultValue) {
		return (r, p) -> p.getOrDefault(key, defaultValue);
	}

	private static Gen range(int start, int end) {
		return (r, p) -> Integer.toString(start + r.nextInt(end - start));
	}

	private static final Random RANDOM = new Random();
	private static final Gen heroGenerator = createHeroGenerator();
	private static final Gen loreGenerator = createLoreGenerator();

	public static String generateLore(String playerName, String itemName) {
		return generate(loreGenerator, Map.of("player", playerName, "item", itemName));
	}

	public static String generateName() {
		return generate(heroGenerator, Map.of());
	}

	private static String generate(Gen generator, Map<String, String> params) {
		return StringUtils.capitalize(generator.generate(RANDOM, params)).replaceAll("\\s+", " ");
	}

	private static Gen createHeroGenerator() {
		Gen heroesPrefix = alt("Grunnar", "Hermann", "Sven", "Grarg", "Blarf", "Hans", "Nathan", "Oglaf", "Eric", "Bob", "Banan", "Alaric");
		Gen heroesPostfix = alt("ish", "ilde", "monkeybutt", "son", "shvili", "berg", "bert", "us");
		Gen heroName = word(heroesPrefix, opt(0.6f, heroesPostfix));
		Gen heroOptional = alt("slightly", "sometimes", "mistakenly", "somehow", "part-time");
		Gen heroAdj = alt("insane", "brave", "smelly", "philosophical", "jumping", "toothless", "burning", "heroic", "shy", "narcoleptic", "manly", "girly", "non-euclidian", "euphoric", "misanthropic", "ambivalent", "fictional", "fetishist");
		Gen heroClass = alt("babycrusher", "wrestler", "nitpicker", "barber", "anesthesiologist", "sharpshooter", "plumber", "insurance salesman", "clown", "empiricist", "defenestrator", "visigoth", "nipple twister");
		Gen classicHeroes = capitalizeFully(seq(heroName, "the", seq(opt(0.2f, heroOptional), heroAdj, heroClass, opt(0.2f, word("(lvl. ", range(1, 11), ")")))));

		Gen firstName = alt("Bill", "Juliet", "Nigel", "Steve", "Parsnip", "Cucumber", "Ludwig", "Markus", "Sven", "Clark", "Carl", "Throatwobbler", "Raymond", "Nancy", "Brian", "Brunhilda", "Richard", "Rupert");
		Gen lastNameComponent = alt("Smith", "Weston", "Banana", "Drum", "Forklift", "Ampersand", "Fruitbat", "Fhtagn", "Svenson", "Stein", "Gutenabend", "Mangrove", "Bigglesworth", "Larch", "Semicolon", "Wurst", "Nixon", "Baden", "Priapus");
		Gen lastName = alt(lastNameComponent, word(lastNameComponent, "-", lastNameComponent));
		Gen pseudonym = alt("Duckie", "Nosepicker", "Snort", "Bomber", "Ouch", "Anvil", "Halfslab", "Radiator", "Barbie", "Biggles", "Income Tax", "Not In Face", "Tea Time", "Twerk", "Mutalisk", "Bueno", "Sixpack", "Yellow Snow");
		Gen namePrefix = alt("Dr.", "Rev.", "Ms", "Mr", "Prof.", "Hon.", "Sgt.", "Cmdr.", "Sir", "Lady", "Comrade", "His Magnificence", "Her Holiness", "The Right Honourable");
		Gen middleName = alt("W.", "T.", "F.");
		Gen nameSuffix = alt("M.Sc", "Ph.D", "OBE", "Jr.", "Sr.", "III", "II", "Esq.");

		final Gen middleStuff = seq(opt(0.1f, middleName), opt(0.6f, word("\"", pseudonym, "\"")));
		Gen modernHeroes = seq(opt(0.4f, namePrefix),
				firstName,
				middleStuff,
				opt(0.3f, alt("von", "de", "van", "van de", "de la")),
				lastName,
				opt(0.2f, word(" ", nameSuffix)));

		return alt(classicHeroes, modernHeroes);
	}

	private static Gen createLoreGenerator() {
		Gen adj1 = alt("overpowered", "misspelled", "store-brand", "unsettling", "unremarkable", "sleazy", "boring", "golden", "junky", "ergonomic", "low voltage", "many-angled");
		Gen adj2 = alt("cursed", "legendary", "unique", "penultimate", "awesome", "suboptimal", "mighty", "ridiculously", "slightly");
		Gen adjs = seq(opt(0.7f, adj2), adj1);
		Gen parts = alt("codpiece", "loincloth", "tootbrush", "dental floss", "eggbeater", "rubber chicken with a pulley in the middle", "shovel", "hammoc", "panties", "spatula", "fedora");

		Gen placeAdj = alt("deadly", "dreadful", "boring", "cheap", "backwater", "tax-free", "gluten-free", "dark", "evil", "misunderstood");
		Gen kingdomAdjective = alt("loathing", "meat", "potatoes", "hydrocarbonates", "sweden", "slighlty unpleasant things", "herpaderp", "sobbing", "knitting");
		Gen kingdomish = seq(opt(0.4f, placeAdj), alt("kingdom", "cave", "gorge", "convention", "pit", "bazaar", "land"));
		Gen placeWithAdj = seq(kingdomish, "of", kingdomAdjective, opt(0.2f, seq("and", kingdomAdjective)));
		Gen mountainName = alt("lard", "butter", "rotten eggs", "brimstone", "newts", "doom", "croc", "flipflop");
		Gen mountain = seq(opt(0.6f, placeAdj), "Mt.", mountainName);
		final Gen hardcodedPlaces = alt("dalania", "prussia", "foobaria", "hot dog stand", "abyssinia", "zanzibar", "eastasia", "freedonia", "latveria", "woolloomooloo", "breslau", "uzbekistan", "north korea", "lower intestine", "hyperborea");
		Gen places = capitalizeFully(alt(placeWithAdj, mountain, hardcodedPlaces));

		Gen otherPeople = alt("youtube personalities", "dwarves", "villagers", "elves", "tax collectors", "quality testers", "boring people");
		Gen actor = seq(alt(heroGenerator, seq(otherPeople, "of", places)));

		Gen story = alt("that nobody cares about", seq("that previously belonged to", actor));
		Gen epicLoot = seq(opt(0.5f, adjs), parts, story);

		Gen created = seq(alt("repurposed from", "originally bundled with ", "forged from", "not to be mistaken with"), epicLoot);
		Gen loaned = seq("loaned to", actor);
		Gen forgotten = seq("forgotten in", alt("post office", "loo", "deep hole", "hurry"));
		Gen origin = alt(created, seq(alt("stolen", loaned, "imagined", forgotten, "found behind couch"), "by", heroGenerator));

		Gen itemModifier = alt("replica of");
		Gen itemAction = alt("beating", "bleeding", "winds", "things", word(sub("item", "thing"), "ing"), "cooking", "looting", "scrubing", "backpain", "hernia");
		Gen itemType = alt(sub("item", "gizmo"), alt("gizmo", "thingmajig", "doodad", "tat", "thingie"));
		Gen item = capitalize(seq(opt(0.9f, adjs), itemType, opt(0.9f, seq("of", itemAction))));
		Gen fullItem = seq(opt(0.1f, itemModifier), item, opt(0.05f, seq("(TM)")));

		Gen taunt = alt("wimp", "noob", "git", "fool", "that scoundrel", "scumbag");
		Gen playerGet = seq(alt("stolen from", "found in", "bought in", "dug out in", "smuggled from"), places);
		Gen ownerInfo = seq(playerGet, "by", opt(0.3f, seq(taunt, "named")), sub("player", "Frank"));

		Gen randomItems = alt("bananas", "grapes", "hairpins", "corks", "shuffling", "squash", "penguins");
		Gen organizationSpeciality = alt(randomItems, seq(randomItems, "and", randomItems));

		Gen university = capitalizeFully(seq("university of", alt(hardcodedPlaces, organizationSpeciality)));

		Gen institutish = alt("institute", "council", "committee");
		Gen institute = capitalizeFully(seq(institutish, "of", organizationSpeciality));

		Gen foundationFirst = alt("lick", "pick", "poke", "prod", "smell", "ring", "steal", "hug", "kick", "fwap");
		Gen foundationSecond = alt("fish", "sauce", "leopard", "pick", "smell", "mayonaise", "steal", "grave", "derp");
		Gen foundation = seq(word(capitalizeFully(foundationFirst), "-a-", capitalizeFully(foundationSecond)), "foundation");

		Gen organization = alt(university, foundation, institute);

		Gen restoredInfo = seq("restored by", organization);
		Gen recent = seq("Recently", alt(ownerInfo, restoredInfo));

		Gen extra = alt("$1.99 each", "5 quids in plain wrapper", "Accept no substitues", "Made in China", "Batteries not included", "Patent pending");
		return word(fullItem, opt(0.5f, seq(",", origin)), opt(0.5f, seq(".", recent)), opt(0.2f, seq(".", extra)));
	}
}
