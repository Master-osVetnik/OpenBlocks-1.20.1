package openblocks.building.client;

import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.IShapedRecipe;
import openblocks.OBRegistry;
import openblocks.client.gui.component.BaseComponent;
import openblocks.client.gui.component.BaseComposite;
import openblocks.client.gui.component.GuiComponentHCenter;
import openblocks.client.gui.component.GuiComponentItemStack;
import openblocks.client.gui.component.GuiComponentLabel;
import openblocks.client.gui.component.GuiComponentSprite;
import openblocks.client.gui.component.Icon;

/** Página do livro (PageBase e derivadas do OpenModsLib). A coluna é escolhida ao virar a página. */
class BookPage extends BaseComposite {
	static final ResourceLocation TEXTURE = OBRegistry.id("textures/gui/book.png");
	private static final Icon YOUTUBE = Icon.sheet(TEXTURE, 0, 236, 12, 8);
	private static final Icon FOLDER = Icon.sheet(TEXTURE, 12, 236, 12, 8);
	static final int WIDTH = 180;
	static final int HEIGHT = 140;

	static final float SCALE_CONTENT = 0.5F;
	private static final float SCALE_TITLE = 1;
	private static final float SCALE_SECTION = 2;
	private static final int TITLE_PAGE_SEPARATOR = 2;
	private static final int RECIPE_PAGE_SEPARATOR = 4;

	BookPage() {
		super(0, 15);
	}

	@Override
	public int getWidth() {
		return WIDTH;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	// ---- montagem

	/** Área invisível de tamanho fixo. */
	private static class Box extends BaseComposite {
		private final int width, height;

		Box(int x, int y, int width, int height) {
			super(x, y);
			this.width = width;
			this.height = height;
		}

		@Override
		public int getWidth() {
			return width;
		}

		@Override
		public int getHeight() {
			return height;
		}
	}

	/** Um único componente no meio da página. */
	private static class Centered extends Box {
		Centered(BaseComponent component) {
			super(0, 0, WIDTH, HEIGHT);
			addComponent(component);
		}

		@Override
		public void init() {
			super.init();
			for (BaseComponent c : components) {
				c.setX((WIDTH - c.getWidth()) / 2);
				c.setY((HEIGHT - c.getHeight()) / 2);
			}
		}
	}

	/** Filhos lado a lado. */
	private static class Row extends BaseComposite {
		Row() {
			super(0, 0);
		}

		@Override
		public void init() {
			super.init();
			int x = 0;
			for (BaseComponent c : components) {
				c.setX(x);
				x += c.getWidth();
			}
		}

		@Override
		public int getWidth() {
			return components.stream().mapToInt(BaseComponent::getWidth).sum();
		}

		@Override
		public int getHeight() {
			return components.stream().mapToInt(c -> c.getY() + c.getHeight()).max().orElse(0);
		}
	}

	private void title(int y, Component text) {
		addComponent(GuiComponentHCenter.wrap(0, y, WIDTH, new GuiComponentLabel(0, 0, text).setScale(SCALE_TITLE)));
	}

	private void actionButton(int x, int y, String link, Icon icon, String text, Runnable action) {
		final Box button = new Box(x, y, 50, 8);
		button.addComponent(new GuiComponentLabel(15, 2, Component.translatable(text)).setScale(SCALE_CONTENT));
		button.addComponent(new GuiComponentSprite(0, 0, icon));
		button.onMouseDown((c, mx, my, b) -> {
			final Minecraft mc = Minecraft.getInstance();
			if (!mc.options.chatLinksPrompt().get()) {
				action.run();
				return;
			}
			final Screen previous = mc.screen;
			mc.setScreen(new ConfirmLinkScreen(yes -> {
				if (yes) action.run();
				mc.setScreen(previous);
			}, link, false));
		});
		addComponent(button);
	}

	BookPage folderButton(int x, int y, java.io.File folder, String text) {
		actionButton(x, y, folder.getAbsolutePath(), FOLDER, text, () -> net.minecraft.Util.getPlatform().openFile(folder));
		return this;
	}

	// ---- tipos de página

	static BookPage titled(String title, String content) {
		final BookPage page = new BookPage();
		page.title(12, Component.translatable(title));
		page.addComponent(GuiComponentHCenter.wrap(0, 35, WIDTH, new GuiComponentLabel(0, 0, WIDTH - 20, 300, Component.translatable(content)).setScale(SCALE_CONTENT).setAdditionalLineHeight(TITLE_PAGE_SEPARATOR)));
		return page;
	}

	static BookPage section(String name) {
		final BookPage page = new BookPage();
		page.addComponent(new Centered(new GuiComponentLabel(0, 0, WIDTH, 40, Component.translatable(name)).setScale(SCALE_SECTION)));
		return page;
	}

	static BookPage intro() {
		final BookPage page = new BookPage();
		final ResourceLocation image = OBRegistry.id("textures/gui/bookimage.png");
		page.addComponent(new Centered(new BaseComponent(0, 0) {
			@Override
			public int getWidth() {
				return 95;
			}

			@Override
			public int getHeight() {
				return 70;
			}

			@Override
			public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
				g.blit(image, offsetX + x, offsetY + y, 0, 0, 95, 70, 128, 128);
			}
		}));
		return page;
	}

	static BookPage recipe(Component name, Component description, String videoLink, ItemStack stack) {
		final BookPage page = new BookPage();
		page.addComponent(new GuiComponentSprite(75, 40, Icon.sheet(TEXTURE, 60, 198, 48, 15)));
		page.addComponent(new Spinner(140, 30, stack));
		final CraftingRecipe recipe = findRecipe(stack);
		if (recipe != null) page.addComponent(new Grid(10, 20, recipe.getIngredients(), recipe instanceof IShapedRecipe<?> shaped? shaped.getRecipeWidth() : 3));
		page.title(2, name);
		page.addComponent(new GuiComponentLabel(10, 80, WIDTH - 5, 200, description).setScale(SCALE_CONTENT).setAdditionalLineHeight(RECIPE_PAGE_SEPARATOR));
		if (videoLink != null) page.actionButton(10, 133, videoLink, YOUTUBE, "openblocks.lib.gui.watch_video", () -> net.minecraft.Util.getPlatform().openUri(videoLink));
		return page;
	}

	private static CraftingRecipe findRecipe(ItemStack stack) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		for (CraftingRecipe recipe : mc.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING))
			if (!recipe.isSpecial() && recipe.getResultItem(mc.level.registryAccess()).is(stack.getItem())) return recipe;
		return null;
	}

	/** Índice de ícones: 4 linhas de 4, com 24 pixels cada. */
	static class Index extends BookPage {
		private static final int SIDE = 4;
		static final int CAPACITY = SIDE * SIDE;
		private static final float SCALE = 1.5F;
		private static final int ICON = 24;
		private int count;

		void add(ItemStack stack, MouseListener listener) {
			final int column = count % SIDE;
			final int row = count / SIDE;
			count++;
			final GuiComponentItemStack icon = new GuiComponentItemStack(column * (ICON + (WIDTH - ICON * SIDE) / (SIDE - 1)), row * (ICON + (HEIGHT - ICON * SIDE) / (SIDE - 1)), stack, true, SCALE);
			icon.onMouseDown(listener);
			addComponent(icon);
		}
	}

	/** Boas-vindas e o sumário das seções. */
	static class Contents extends BookPage {
		private static final int LEFT = 20;
		private static final int LINE_WIDTH = 140;
		private int entries;

		Contents() {
			super.title(12, Component.translatable("openblocks.gui.welcome.title"));
			addComponent(GuiComponentHCenter.wrap(0, 35, WIDTH, new GuiComponentLabel(0, 0, WIDTH - 20, 300, Component.translatable("openblocks.gui.welcome.content")).setScale(SCALE_CONTENT).setAdditionalLineHeight(TITLE_PAGE_SEPARATOR)));
		}

		void add(String label, int displayedPage, MouseListener listener) {
			final Component text = Component.translatable(label);
			final int width = font().width(text);
			int budget = LINE_WIDTH - width - font().width(Integer.toString(displayedPage)) - 2 * font().width(" ");
			final int dot = font().width(".");
			final StringBuilder dots = new StringBuilder();
			while (budget - dot > 0) {
				dots.append('.');
				budget -= dot;
			}
			final int y = 70 + 15 * entries++;
			for (GuiComponentLabel part : List.of(new GuiComponentLabel(LEFT, y, text), new GuiComponentLabel(LEFT + width + budget, y, Component.literal(dots + " " + displayedPage)))) {
				part.onMouseDown(listener);
				addComponent(part);
			}
		}
	}

	/** Uma seção das mudanças de uma versão, com atalhos para as versões vizinhas. */
	static class Changelog extends BookPage {
		private final GuiComponentLabel previous = new GuiComponentLabel(0, 2, Component.empty()).setScale(SCALE_CONTENT);
		private final GuiComponentLabel next = new GuiComponentLabel(0, 2, Component.empty()).setScale(SCALE_CONTENT);

		Changelog(String version, String section, List<String> lines) {
			super.title(24, Component.translatable(section));
			final Row row = new Row();
			row.addComponent(previous).addComponent(new Box(0, 0, 7, 0));
			row.addComponent(new GuiComponentLabel(0, 0, Component.literal(version)).setScale(SCALE_TITLE));
			row.addComponent(new Box(0, 0, 7, 0)).addComponent(next);
			addComponent(GuiComponentHCenter.wrap(0, 12, WIDTH, row));
			final Component text = Component.literal("\u00B7" + String.join("\n\u00B7", lines));
			addComponent(new GuiComponentLabel(15, 40, WIDTH - 10, HEIGHT, text).setScale(SCALE_CONTENT).setAdditionalLineHeight(TITLE_PAGE_SEPARATOR));
		}

		private static void bookmark(GuiComponentLabel label, String version, MouseListener listener) {
			label.setText(Component.literal("\u00A77" + version));
			label.onMouseDown(listener);
		}

		void setPrevious(String version, MouseListener listener) {
			bookmark(previous, version, listener);
		}

		void setNext(String version, MouseListener listener) {
			bookmark(next, version, listener);
		}
	}

	// ---- receita

	/** Grade de fabricação; ingredientes com várias opções vão se alternando. */
	private static class Grid extends GuiComponentSprite {
		private static final int UPDATE_DELAY = 20;
		private static final int CELL = 19;
		private static final Random RANDOM = new Random();
		private final NonNullList<Ingredient> items;
		private final ItemStack[] selected;
		private final int columns;
		private int countdown = UPDATE_DELAY;

		Grid(int x, int y, NonNullList<Ingredient> items, int columns) {
			super(x, y, Icon.sheet(TEXTURE, 0, 180, 56, 56));
			this.items = items;
			this.columns = columns;
			selected = new ItemStack[items.size()];
			select();
		}

		private void select() {
			for (int i = 0; i < selected.length; i++) {
				final ItemStack[] options = items.get(i).getItems();
				selected[i] = options.length == 0? ItemStack.EMPTY : options[RANDOM.nextInt(options.length)];
			}
		}

		@Override
		public void tick() {
			if (countdown-- > 0) return;
			select();
			countdown = UPDATE_DELAY;
		}

		@Override
		public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
			super.render(g, offsetX, offsetY, mouseX, mouseY);
			for (int i = 0; i < selected.length; i++)
				drawItem(g, selected[i], offsetX + x + 1 + i % columns * CELL, offsetY + y + 1 + i / columns * CELL);
		}

		@Override
		public void renderOverlay(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
			if (!isMouseOver(mouseX, mouseY)) return;
			final int column = (mouseX - x) / CELL;
			final int index = column + (mouseY - y) / CELL * columns;
			if (column < columns && index < selected.length && !selected[index].isEmpty()) g.renderTooltip(font(), selected[index], offsetX + mouseX, offsetY + mouseY);
		}
	}

	/** O item girando ao lado da receita. */
	private static class Spinner extends BaseComponent {
		private static final float SCALE = 30;
		private final ItemStack stack;
		private float rotation;

		Spinner(int x, int y, ItemStack stack) {
			super(x, y);
			this.stack = stack;
		}

		@Override
		public int getWidth() {
			return 64;
		}

		@Override
		public int getHeight() {
			return 64;
		}

		@Override
		public void render(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
			rotation += 0.6F;
			g.pose().pushPose();
			g.pose().translate(offsetX + x + SCALE / 2, offsetY + y + SCALE / 2, 100);
			g.pose().mulPoseMatrix(new org.joml.Matrix4f().scaling(SCALE, -SCALE, SCALE));
			g.pose().mulPose(Axis.XP.rotationDegrees(20));
			g.pose().mulPose(Axis.YP.rotationDegrees(rotation));
			final Minecraft mc = Minecraft.getInstance();
			mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource(), mc.level, 0);
			g.flush();
			g.pose().popPose();
		}
	}
}
