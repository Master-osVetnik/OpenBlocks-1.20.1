package openblocks.building.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.File;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;
import openblocks.OBRegistry;
import openblocks.OBSounds;
import openblocks.OpenBlocks;
import openblocks.building.BuildingContent;
import openblocks.client.gui.component.BaseComponent;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.client.gui.component.GuiComponentSprite;
import openblocks.client.gui.component.GuiComponentSpriteButton;
import openblocks.client.gui.component.Icon;
import org.lwjgl.glfw.GLFW;

/** O livro de informações: sumário, blocos e itens com receita, dicas e histórico de mudanças. */
public class InfoBookScreen extends Screen {
	/** Entrada documentada; "id" também é o nome nas chaves de tradução e no endereço do vídeo. */
	private record Entry(String id, String item, boolean video) {}

	private static Entry entry(String id) {
		return new Entry(id, id, false);
	}

	private static Entry video(String id) {
		return new Entry(id, id, true);
	}

	// quem não estiver registrado simplesmente não aparece
	private static final List<Entry> BLOCKS = List.of(
			entry("auto_enchantment_table"), entry("auto_anvil"), video("canvas"), entry("vacuum_hopper"), new Entry("elevator", "white_elevator", true), video("tank"),
			entry("path"), entry("item_dropper"), entry("fan"), video("drawing_table"), video("guide"), entry("beartrap"), entry("scaffolding"), video("paint_mixer"),
			entry("rope_ladder"), entry("big_button"), entry("sky"), entry("xp_bottler"), entry("block_breaker"), entry("sponge"), video("ladder"), entry("block_placer"),
			entry("xp_shower"), video("builder_guide"), entry("village_highlighter"), entry("xp_drain"), entry("sprinkler"));
	private static final List<Entry> ITEMS = List.of(
			entry("unprepared_stencil"), video("paintbrush"), entry("sonic_glasses"), video("luggage"), entry("slimalyzer"), entry("epic_eraser"), video("crane_backpack"),
			entry("dev_null"), entry("sponge_on_a_stick"), video("squeegee"), entry("sleeping_bag"), video("crane_control"), video("cursor"), video("hang_glider"), entry("wrench"));

	private static class ChangelogSection {
		String title;
		List<String> lines = List.of();
	}

	private static class ChangelogVersion {
		String version;
		List<ChangelogSection> sections = List.of();
	}

	private static final ResourceLocation CHANGELOG = OBRegistry.id("changelog.json");

	private Book book;
	private int left, top;

	public InfoBookScreen() {
		super(BuildingContent.INFO_BOOK.get().getDescription());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---- o livro

	private static class Book extends BaseComposite {
		private static final int PAGE_WIDTH = 211;
		private static final int PAGE_HEIGHT = 180;
		private final List<BookPage> pages = new ArrayList<>();
		private final GuiComponentSpriteButton previous = new GuiComponentSpriteButton(24, 158, sheet(57, 226, 18, 10), sheet(80, 226, 18, 10));
		private final GuiComponentSpriteButton next = new GuiComponentSpriteButton(380, 158, sheet(57, 213, 18, 10), sheet(80, 213, 18, 10));
		private final GuiComponentLabel numberLeft = new GuiComponentLabel(85, 163, 100, 10, Component.empty()).setScale(BookPage.SCALE_CONTENT);
		private final GuiComponentLabel numberRight = new GuiComponentLabel(295, 163, 100, 10, Component.empty()).setScale(BookPage.SCALE_CONTENT);
		private int index;

		Book() {
			super(0, 0);
			previous.onMouseDown((c, x, y, b) -> changePage(index - 2));
			next.onMouseDown((c, x, y, b) -> changePage(index + 2));
			addComponent(new GuiComponentSprite(0, 0, sheet(PAGE_WIDTH, 0, -PAGE_WIDTH, PAGE_HEIGHT)));
			addComponent(new GuiComponentSprite(PAGE_WIDTH, 0, sheet(0, 0, PAGE_WIDTH, PAGE_HEIGHT)));
			addComponent(previous).addComponent(next).addComponent(numberLeft).addComponent(numberRight);
		}

		private static Icon sheet(int u, int v, int w, int h) {
			return Icon.sheet(BookPage.TEXTURE, u, v, w, h);
		}

		@Override
		public int getWidth() {
			return PAGE_WIDTH * 2;
		}

		@Override
		public int getHeight() {
			return PAGE_HEIGHT;
		}

		int size() {
			return pages.size();
		}

		void add(BookPage page) {
			addComponent(page);
			page.setEnabled(false);
			pages.add(page);
		}

		/** Completa a folha: seções sempre começam à esquerda. */
		int alignToEven() {
			if ((size() & 1) == 1) add(new BookPage());
			return size();
		}

		void showPages() {
			for (int i = 0; i < pages.size(); i++) {
				pages.get(i).setEnabled(i == index || i == index + 1);
				pages.get(i).setX(i == index? 20 : 10 + PAGE_WIDTH);
			}
			final int total = pages.size() + (pages.size() & 1);
			next.setEnabled(index < pages.size() - 2);
			previous.setEnabled(index > 0);
			numberLeft.setText(Component.translatable("openblocks.lib.book.page", index + 1, total));
			numberRight.setText(Component.translatable("openblocks.lib.book.page", index + 2, total));
		}

		void changePage(int page) {
			page = Math.max(0, Math.min(pages.size() - 1, page)) & ~1;
			if (page == index) return;
			index = page;
			showPages();
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(OBSounds.PAGE_TURN.get(), 1));
		}

		BaseComponent.MouseListener bookmark(int page) {
			return (c, x, y, b) -> changePage(page);
		}
	}

	// ---- conteúdo

	private static Book createBook() {
		final Book book = new Book();
		book.add(new BookPage());
		book.add(BookPage.intro());
		book.add(BookPage.titled("openblocks.gui.credits.title", "openblocks.gui.credits.content"));
		final BookPage.Contents contents = new BookPage.Contents();
		book.add(contents);

		addSection(book, contents, "openblocks.gui.blocks");
		addEntries(book, "block", "tile", BLOCKS);
		addSection(book, contents, "openblocks.gui.items");
		addEntries(book, "item", "item", ITEMS);

		addSection(book, contents, "openblocks.gui.misc");
		book.add(BookPage.titled("openblocks.gui.config.title", "openblocks.gui.config.content"));
		book.add(BookPage.titled("openblocks.gui.restore_inv.title", "openblocks.gui.restore_inv.content").folderButton(10, 133, saveFolder(), "openblocks.gui.save_folder"));
		book.add(BookPage.titled("openblocks.gui.bkey.title", "openblocks.gui.bkey.content"));
		addEnchantment(book, "explosive", "unstable");
		addEnchantment(book, "last_stand", "laststand");
		addEnchantment(book, "flim_flam", "flimflam");

		addSection(book, contents, "openblocks.gui.changelogs");
		addChangelogs(book);
		book.showPages();
		return book;
	}

	private static void addSection(Book book, BookPage.Contents contents, String label) {
		final int start = book.alignToEven();
		book.add(new BookPage());
		book.add(BookPage.section(label));
		contents.add(label, start + 2, book.bookmark(start));
	}

	private static void addEnchantment(Book book, String id, String page) {
		if (ForgeRegistries.ENCHANTMENTS.containsKey(OBRegistry.id(id))) book.add(BookPage.titled("openblocks.gui." + page + ".title", "openblocks.gui." + page + ".content"));
	}

	private static void addEntries(Book book, String keyPrefix, String videoType, List<Entry> entries) {
		// ordem alfabética do nome traduzido
		final Map<String, Entry> sorted = new TreeMap<>();
		for (Entry e : entries)
			if (ForgeRegistries.ITEMS.containsKey(OBRegistry.id(e.item))) sorted.put(Component.translatable(key(keyPrefix, e)).getString() + ":" + e.id, e);
		final List<BookPage.Index> indexes = new ArrayList<>();
		for (int i = 0; i < sorted.size(); i += BookPage.Index.CAPACITY) {
			final BookPage.Index page = new BookPage.Index();
			indexes.add(page);
			book.add(page);
		}
		book.alignToEven();
		int count = 0;
		for (Entry e : sorted.values()) {
			final Item item = ForgeRegistries.ITEMS.getValue(OBRegistry.id(e.item));
			final ItemStack stack = new ItemStack(item);
			indexes.get(count++ / BookPage.Index.CAPACITY).add(stack, book.bookmark(book.size()));
			final String link = e.video? "https://videos.openmods.info/" + Minecraft.getInstance().getLanguageManager().getSelected() + "/tutorial." + OpenBlocks.MODID + "." + videoType + "." + e.id : null;
			book.add(BookPage.recipe(Component.translatable(key(keyPrefix, e)), Component.translatable(key(keyPrefix, e) + ".description"), link, stack));
		}
	}

	private static String key(String prefix, Entry e) {
		return prefix + "." + OpenBlocks.MODID + "." + e.id;
	}

	private static File saveFolder() {
		final Minecraft mc = Minecraft.getInstance();
		return mc.getSingleplayerServer() != null? mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve("data").normalize().toFile() : mc.gameDirectory;
	}

	private static List<ChangelogVersion> readChangelogs() {
		try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(CHANGELOG)) {
			final List<ChangelogVersion> result = new Gson().fromJson(reader, new TypeToken<List<ChangelogVersion>>() {}.getType());
			return result == null? List.of() : result;
		} catch (Exception e) {
			OpenBlocks.LOG.error("Não foi possível ler o histórico de mudanças", e);
			return List.of();
		}
	}

	private static void addChangelogs(Book book) {
		String previousVersion = null;
		int previousIndex = 0;
		final List<BookPage.Changelog> previousPages = new ArrayList<>();
		for (ChangelogVersion version : readChangelogs()) {
			final int start = book.size();
			for (BookPage.Changelog page : previousPages)
				page.setNext(version.version, book.bookmark(start));
			previousPages.clear();
			for (ChangelogSection section : version.sections) {
				final BookPage.Changelog page = new BookPage.Changelog(version.version, section.title, section.lines);
				if (previousVersion != null) page.setPrevious(previousVersion, book.bookmark(previousIndex));
				book.add(page);
				previousPages.add(page);
			}
			book.alignToEven();
			previousVersion = version.version;
			previousIndex = start;
		}
	}

	/** Abre em uma página específica. */
	public void showPage(int page) {
		book.changePage(page);
	}

	public int getPageCount() {
		return book.size();
	}

	// ---- tela

	@Override
	protected void init() {
		if (book == null) book = createBook();
		book.init();
		left = (width - book.getWidth()) / 2;
		top = (height - book.getHeight()) / 2;
	}

	@Override
	public void tick() {
		book.tick();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		renderBackground(g);
		book.update();
		book.render(g, left, top, mouseX - left, mouseY - top);
		g.pose().pushPose();
		g.pose().translate(0, 0, 300);
		book.renderOverlay(g, left, top, mouseX - left, mouseY - top);
		g.pose().popPose();
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		book.mouseDown((int)x - left, (int)y - top, button);
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		switch (key) {
			case GLFW.GLFW_KEY_PAGE_UP -> book.changePage(book.index - 2);
			case GLFW.GLFW_KEY_PAGE_DOWN -> book.changePage(book.index + 2);
			case GLFW.GLFW_KEY_HOME -> book.changePage(0);
			case GLFW.GLFW_KEY_END -> book.changePage(book.size() - 1);
			default -> {
				if (!minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(key, scan))) return super.keyPressed(key, scan, modifiers);
				onClose();
			}
		}
		return true;
	}
}
