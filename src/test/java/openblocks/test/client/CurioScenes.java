package openblocks.test.client;

import static openblocks.test.client.SceneList.set;
import static openblocks.test.client.Scenes.later;
import static openblocks.test.client.Scenes.scene;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.Config;
import openblocks.OBSounds;
import openblocks.core.OBBlock;
import openblocks.curio.CurioContent;
import openblocks.curio.DevNullItem;
import openblocks.curio.FlyingBlockEntity;
import openblocks.curio.GoldenEggBlockEntity;
import openblocks.curio.GoldenEyeEntity;
import openblocks.curio.LuggageEntity;
import openblocks.curio.MiniMeEntity;
import openblocks.curio.flimflam.LoreFlimFlam;
import openblocks.curio.flimflam.LoreGenerator;
import openblocks.curio.grave.GraveBlock;
import openblocks.curio.grave.GraveBlockEntity;
import openblocks.curio.trophy.Trophy;

final class CurioScenes {
	private CurioScenes() {}

	private static ItemStack devNull(ItemStack contained, int depth) {
		ItemStack stack = contained;
		for (int i = 0; i < depth; i++) {
			final ItemStack outer = new ItemStack(CurioContent.DEV_NULL.get());
			DevNullItem.setContained(outer, stack);
			stack = outer;
		}
		return stack;
	}

	private static List<ItemStack> devNulls() {
		return List.of(devNull(ItemStack.EMPTY, 1), devNull(new ItemStack(Items.COBBLESTONE, 64), 1), devNull(new ItemStack(Items.DIAMOND, 7), 1), devNull(new ItemStack(Items.IRON_SWORD), 1),
				devNull(new ItemStack(Items.CHEST, 12), 1), devNull(new ItemStack(Items.GRASS_BLOCK, 33), 2), devNull(new ItemStack(Items.APPLE, 5), 4), devNull(ItemStack.EMPTY, 3), devNull(ItemStack.EMPTY, 5));
	}

	private static ItemStack luggageItem(boolean special) {
		final ItemStack stack = new ItemStack(CurioContent.LUGGAGE.get());
		if (special) stack.getOrCreateTag().putInt("Size", 54);
		return stack;
	}

	private static void add(ServerPlayer p, Entity e, double x, double y, double z, float yaw) {
		e.moveTo(x, y, z, yaw, 0);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
		p.level().addFreshEntity(e);
	}

	private static LuggageEntity luggage(ServerPlayer p, boolean special) {
		final LuggageEntity l = new LuggageEntity(CurioContent.LUGGAGE_ENTITY.get(), p.level());
		if (special) l.setSpecial();
		return l;
	}

	private static void frame(ServerPlayer p, BlockPos pos, ItemStack stack) {
		set(p, pos.north(), Blocks.STONE);
		final ItemFrame frame = new ItemFrame(p.level(), pos, Direction.SOUTH);
		frame.setItem(stack, false);
		p.level().addFreshEntity(frame);
	}

	private static void grave(ServerPlayer p, BlockPos pos, Direction dir, boolean base, String name) {
		set(p, pos, CurioContent.GRAVE.get().defaultBlockState().setValue(OBBlock.Four.FACING, dir).setValue(GraveBlock.BASE, base));
		((GraveBlockEntity)p.level().getBlockEntity(pos)).fill(name, null, List.of());
	}

	private static void open(ServerPlayer p, ItemStack stack) {
		later(() -> {
			p.setGameMode(GameType.SURVIVAL);
			p.setItemInHand(InteractionHand.MAIN_HAND, stack);
			p.setShiftKeyDown(true);
			p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
			p.setShiftKeyDown(false);
		});
	}

	/** Dicas de vários itens lado a lado. */
	private static final class TooltipScreen extends Screen {
		private final List<ItemStack> stacks;

		TooltipScreen(List<ItemStack> stacks) {
			super(Component.empty());
			this.stacks = stacks;
		}

		@Override
		public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
			renderBackground(g);
			for (int i = 0; i < stacks.size(); i++) {
				g.renderTooltip(font, stacks.get(i), i % 3 * 145 - 5, 20 + i / 3 * 80);
				g.flush();
			}
		}
	}

	private static void sound(ServerPlayer p, SoundEvent sound, double x, double y, double z) {
		p.level().playSound(null, x, y, z, sound, SoundSource.NEUTRAL, 1, 1);
	}

	static void register() {
		scene("lote3_tumulos", 2, 0.5, 3.5, 180, 15, (p, o) -> {
			for (int x = -1; x < 8; x++)
				set(p, o.offset(x, -1, 0), x < 3? Blocks.GRASS_BLOCK : Blocks.STONE);
			grave(p, o.offset(0, 0, 0), Direction.SOUTH, true, "Fulano");
			grave(p, o.offset(1, 0, 0), Direction.SOUTH, true, "NomeBemComprido16");
			grave(p, o.offset(3, 0, 0), Direction.SOUTH, false, "Pedra");
			grave(p, o.offset(4, 0, 0), Direction.EAST, false, "Leste");
			set(p, o.offset(-1, 0, 0), CurioContent.GOLDEN_EGG.get());
		});
		scene("lote3_trofeus", 5.5, 4, 5, 180, 35, (p, o) -> {
			int i = 0;
			for (Trophy t : Trophy.all()) {
				final BlockPos pos = o.offset(i % 11, i / 11, -(i / 11) * 2);
				set(p, pos.below(), Blocks.STONE);
				final BlockState state = CurioContent.TROPHY.get().defaultBlockState().setValue(OBBlock.Four.FACING, i % 11 == 10? Direction.EAST : Direction.SOUTH);
				set(p, pos, state);
				CurioContent.TROPHY.get().setPlacedBy(p.level(), pos, state, p, t.toStack());
				i++;
			}
		});
		scene("lote3_itens", 0, 0, 0, 180, 0, 20, (p, o) -> {
			int slot = 0;
			for (ItemStack s : devNulls())
				p.getInventory().setItem(slot++, s);
			for (Item item : List.of(CurioContent.GRAVE.get().asItem(), CurioContent.GOLDEN_EGG.get().asItem(), CurioContent.GOLDEN_EYE.get(), CurioContent.TASTY_CLAY.get(), CurioContent.CURSOR.get(), CurioContent.EPIC_ERASER.get(), CurioContent.SONIC_GLASSES.get()))
				p.getInventory().setItem(slot++, new ItemStack(item));
			p.getInventory().setItem(slot++, luggageItem(false));
			p.getInventory().setItem(slot++, luggageItem(true));
			for (Trophy t : Trophy.all())
				if (slot < 36) p.getInventory().setItem(slot++, t.toStack());
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CurioContent.SONIC_GLASSES.get()));
			p.setGameMode(GameType.SURVIVAL);
		}, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
		scene("lote3_dicas", 0, 0, 0, 180, 0, 20, (p, o) -> Config.loreDisplay = 2, () -> {
			final ItemStack lore = new ItemStack(Items.DIAMOND_AXE);
			LoreFlimFlam.addLore(lore, LoreGenerator.generateLore("Fulano", "axe"));
			final ItemStack eye = new ItemStack(CurioContent.GOLDEN_EYE.get());
			openblocks.curio.GoldenEyeItem.lock(eye, "Village", BlockPos.ZERO);
			final ItemStack ench = new ItemStack(Items.IRON_BOOTS);
			ench.enchant(CurioContent.EXPLOSIVE.get(), 3);
			ench.enchant(CurioContent.LAST_STAND.get(), 2);
			ench.enchant(CurioContent.FLIM_FLAM.get(), 4);
			final List<ItemStack> stacks = new ArrayList<>(List.of(devNull(new ItemStack(Items.COBBLESTONE, 64), 2), devNull(ItemStack.EMPTY, 5), lore, eye, ench, Trophy.all().iterator().next().toStack(), new ItemStack(CurioContent.SONIC_GLASSES.get()), luggageItem(true)));
			Minecraft.getInstance().setScreen(new TooltipScreen(stacks));
		});
		scene("lote3_devnull_tela", 0, 0, 0, 180, 0, 20, (p, o) -> {
			p.getInventory().setItem(3, new ItemStack(Items.APPLE, 4));
			p.getInventory().setItem(12, devNull(new ItemStack(Items.SAND, 4), 1));
			open(p, devNull(new ItemStack(Items.COBBLESTONE, 42), 1));
		}, () -> {});
		scene("lote3_devnull_mundo", 4.5, 0.5, 5, 180, 10, 40, (p, o) -> {
			int i = 0;
			for (ItemStack s : devNulls()) {
				frame(p, o.offset(i, 1, 0), s);
				final ItemEntity e = new ItemEntity(p.level(), o.getX() + i + 0.5, o.getY(), o.getZ() + 1.5, s, 0, 0, 0);
				e.setNeverPickUp();
				p.level().addFreshEntity(e);
				i++;
			}
			p.setItemInHand(InteractionHand.MAIN_HAND, devNull(new ItemStack(Items.COBBLESTONE, 64), 2));
			p.setItemInHand(InteractionHand.OFF_HAND, devNull(new ItemStack(Items.DIAMOND_SWORD), 1));
		}, () -> {});
		scene("lote3_na_mao", 0, 0, 0, 180, 10, 30, (p, o) -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, Trophy.all().stream().skip(3).findFirst().get().toStack());
			p.setItemInHand(InteractionHand.OFF_HAND, luggageItem(false));
		}, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		scene("lote3_bagagem", 2, 0.3, 3.5, 180, 15, 30, (p, o) -> later(() -> {
			for (int i = 0; i < 4; i++) {
				final LuggageEntity l = luggage(p, i % 2 == 1);
				if (i == 0) l.setCustomName(Component.literal("Mala"));
				l.setNoAi(true);
				add(p, l, o.getX() + i * 1.3, o.getY(), o.getZ() + 0.5, i < 2? 0 : 140);
			}
		}), () -> {});
		scene("lote3_bagagem_tela", 0, 0, 0, 180, 0, 20, (p, o) -> luggageScreen(p, o, false), () -> {});
		scene("lote3_bagagem_tela_especial", 0, 0, 0, 180, 0, 20, (p, o) -> luggageScreen(p, o, true), () -> {});
		scene("lote3_ovo_fase1", 0.5, 0.5, 4, 180, 10, 40, (p, o) -> egg(p, o, GoldenEggBlockEntity.State.ROTATING_FAST), () -> {});
		scene("lote3_ovo_fase2", 0.5, 2, 12, 180, 0, 200, (p, o) -> {
			for (int x = -6; x < 7; x++)
				for (int z = -6; z < 7; z++)
					if ((x + z) % 3 == 0) set(p, o.offset(x, 0, z), Blocks.BRICKS);
			egg(p, o, GoldenEggBlockEntity.State.FLOATING);
		}, () -> {});
		scene("lote3_minime", 1.5, 0.3, 3, 180, 10, 40, (p, o) -> later(() -> {
			for (int i = 0; i < 2; i++) {
				final MiniMeEntity mini = CurioContent.MINI_ME.get().create(p.level());
				mini.setOwner(p.getGameProfile(), false);
				mini.setNoAi(true);
				add(p, mini, o.getX() + 0.5 + i * 2, o.getY(), o.getZ() + 0.5, i * 60);
			}
			final var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.level());
			zombie.setNoAi(true);
			zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CurioContent.SONIC_GLASSES.get()));
			add(p, zombie, o.getX() + 1.5, o.getY(), o.getZ() - 0.5, 0);
		}), () -> {});
		scene("lote3_voando", 1.5, 0.5, 4, 180, 0, 15, (p, o) -> later(() -> {
			set(p, o, Blocks.CHEST);
			set(p, o.east(), Blocks.BRICKS);
			for (int i = 0; i < 2; i++) {
				final FlyingBlockEntity e = FlyingBlockEntity.pickUp(p.serverLevel(), o.east(i));
				e.setDeltaMovement(0, 0.05, 0);
				p.level().addFreshEntity(e);
			}
			final ItemStack eye = new ItemStack(CurioContent.GOLDEN_EYE.get());
			p.level().addFreshEntity(new GoldenEyeEntity(p.level(), eye, p, o.north(100)));
		}), () -> {});
		scene("lote3_oculos", 0, 0, 0, 180, 0, 30, (p, o) -> p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CurioContent.SONIC_GLASSES.get())), () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		scene("lote3_oculos_sons", 0, 1, 6, 180, 10, 10, (p, o) -> {
			set(p, o.north(3), Blocks.GLOWSTONE);
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CurioContent.SONIC_GLASSES.get()));
			soundScene = () -> manySounds(p, o);
		}, () -> Minecraft.getInstance().getSingleplayerServer().execute(soundScene));
	}

	/** Sem som na máquina de teste os ícones duram pouco, então toca logo antes da foto. */
	private static Runnable soundScene;

	private static void manySounds(ServerPlayer p, BlockPos o) {
		final SoundEvent[] sounds = { SoundEvents.CREEPER_HURT, SoundEvents.COW_AMBIENT, SoundEvents.ZOMBIE_DEATH, SoundEvents.STONE_BREAK, SoundEvents.GRASS_STEP, SoundEvents.CHEST_OPEN, SoundEvents.LEVER_CLICK,
				SoundEvents.NOTE_BLOCK_HARP.value(), SoundEvents.PLAYER_HURT, SoundEvents.PLAYER_LEVELUP, SoundEvents.ARROW_HIT, SoundEvents.CHERRY_WOOD_PLACE, SoundEvents.WARDEN_AMBIENT, SoundEvents.GENERIC_EXPLODE,
				SoundEvents.MUSIC_DISC_CAT, SoundEvents.WEATHER_RAIN, OBSounds.BLOCK_ELEVATOR_ACTIVATE.get(), OBSounds.ENTITY_LUGGAGE_EAT_FOOD.get() };
		for (int i = 0; i < sounds.length; i++)
			sound(p, sounds[i], o.getX() - 4 + i % 6 * 1.7, o.getY() + i / 6 * 1.7, o.getZ() - 1);
	}

	private static void egg(ServerPlayer p, BlockPos pos, GoldenEggBlockEntity.State state) {
		set(p, pos, CurioContent.GOLDEN_EGG.get());
		later(() -> ((GoldenEggBlockEntity)p.level().getBlockEntity(pos)).enter(state));
	}

	private static void luggageScreen(ServerPlayer p, BlockPos o, boolean special) {
		p.getInventory().setItem(9, new ItemStack(Items.BREAD, 3));
		later(() -> {
			final LuggageEntity l = luggage(p, special);
			l.getInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
			l.getInventory().setStackInSlot(l.getInventory().getSlots() - 1, new ItemStack(Items.GOLD_BLOCK, 64));
			if (special) l.setCustomName(Component.literal("Mala do Fulano"));
			l.setNoAi(true);
			add(p, l, o.getX() + 0.5, o.getY(), o.getZ() - 1.5, 0);
			p.interactOn(l, InteractionHand.MAIN_HAND);
		});
	}
}
