package openblocks.test.client;

import static openblocks.test.client.SceneList.set;
import static openblocks.test.client.Scenes.later;
import static openblocks.test.client.Scenes.scene;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import openblocks.core.ColorMeta;
import openblocks.core.OBBlock;
import openblocks.paint.CanvasBlock;
import openblocks.paint.CanvasBlockEntity;
import openblocks.paint.CrayonGlassesItem;
import openblocks.paint.DrawingTableBlockEntity;
import openblocks.paint.DrawingTableMenu;
import openblocks.paint.GlyphEntity;
import openblocks.paint.GlyphItem;
import openblocks.paint.ImaginaryItem;
import openblocks.paint.PaintBrushItem;
import openblocks.paint.PaintCanBlockEntity;
import openblocks.paint.PaintCanItem;
import openblocks.paint.PaintContent;
import openblocks.paint.PaintMixerBlockEntity;
import openblocks.paint.StencilItem;
import openblocks.paint.StencilPattern;

final class PaintScenes {
	private PaintScenes() {}

	private static void use(ServerPlayer p, ItemStack stack, BlockPos pos, Direction side) {
		final BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5)), side, pos, false);
		stack.useOn(new UseOnContext(p.level(), p, InteractionHand.MAIN_HAND, stack, hit));
	}

	private static ItemStack brush(int color) {
		final ItemStack stack = new ItemStack(PaintContent.PAINTBRUSH.get());
		PaintBrushItem.setColor(stack, color);
		return stack;
	}

	private static void paint(ServerPlayer p, BlockPos pos, int color, Direction... sides) {
		CanvasBlock.replace(p.level(), pos);
		for (Direction d : sides)
			((CanvasBlockEntity)p.level().getBlockEntity(pos)).applyPaint(color, d);
	}

	private static void stencil(ServerPlayer p, BlockPos pos, Direction side, StencilPattern pattern, int below, int above, boolean keep) {
		if (below >= 0) paint(p, pos, below, side);
		else CanvasBlock.replace(p.level(), pos);
		final CanvasBlockEntity be = (CanvasBlockEntity)p.level().getBlockEntity(pos);
		be.useStencil(side, pattern);
		if (above >= 0) be.applyPaint(above, side);
		if (!keep) {
			be.getSide(side).popStencil();
			be.sync();
		}
	}

	private static void draw(ServerPlayer p, BlockPos floor, Integer color, ImaginaryItem.Mode mode) {
		set(p, floor, Blocks.WHITE_CONCRETE);
		use(p, ImaginaryItem.create(color, mode), floor, Direction.UP);
	}

	private static void imaginary(ServerPlayer p, BlockPos o) {
		int x = 0;
		for (ImaginaryItem.Mode mode : ImaginaryItem.Mode.values()) {
			draw(p, o.offset(x, 0, 0), 0xD04020, mode);
			draw(p, o.offset(x, 0, 3), null, mode);
			x += 2;
		}
	}

	private static void inventory(ServerPlayer p, int slot, ItemStack stack) {
		p.getInventory().setItem(slot, stack);
	}

	private static final Runnable OPEN_INVENTORY = () -> {
		final Minecraft mc = Minecraft.getInstance();
		mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
	};

	static void register() {
		scene("lote4a_lona", 4, 2.6, 8, 180, 25, (p, o) -> {
			final Direction[] all = Direction.values();
			final BlockState[] states = { Blocks.STONE.defaultBlockState(), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST), Blocks.GLASS.defaultBlockState(), Blocks.OAK_FENCE.defaultBlockState(),
					Blocks.OAK_LEAVES.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.POPPY.defaultBlockState(), Blocks.ANVIL.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState() };
			for (int i = 0; i < states.length; i++) {
				set(p, o.offset(i, 0, 0), states[i]);
				set(p, o.offset(i, 0, 2), states[i]);
				set(p, o.offset(i, 0, 4), states[i]);
				paint(p, o.offset(i, 0, 2), 0x3070D0, Direction.SOUTH);
				paint(p, o.offset(i, 0, 4), 0xD04020, all);
			}
			set(p, o.offset(-1, 0, 4), PaintContent.CANVAS.get());
			set(p, o.offset(-1, 0, 2), PaintContent.CANVAS.get());
			paint(p, o.offset(-1, 0, 2), 0x40C040, Direction.SOUTH);
		});
		scene("lote4a_estenceis", 3.5, 2, 6, 180, 5, (p, o) -> {
			int i = 0;
			for (StencilPattern s : StencilPattern.values()) {
				for (int k = 0; k < 2; k++) {
					final BlockPos pos = o.offset(i % 8, i / 8 + k * 2, 0);
					set(p, pos, Blocks.WHITE_CONCRETE);
					stencil(p, pos, Direction.SOUTH, s, k == 0? 0xFFE040 : -1, k == 0? 0x202080 : -1, k == 1);
				}
				i++;
			}
		});
		scene("lote4a_estenceis_lados", 1.5, 1.2, 2.6, 180, 35, (p, o) -> {
			for (int x = 0; x < 4; x++) {
				final BlockPos pos = o.offset(x, 0, 0);
				set(p, pos, x == 3? Blocks.OAK_SLAB.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
				for (Direction d : Direction.values())
					stencil(p, pos, d, StencilPattern.CREEPER_FACE, 0xFFFFFF, 0x208020, x == 1);
				if (x == 2) {
					final CanvasBlockEntity be = (CanvasBlockEntity)p.level().getBlockEntity(pos);
					be.useStencil(Direction.UP, StencilPattern.MUSIC);
					be.getSide(Direction.UP).rotateCover();
					be.applyPaint(0xD02020, Direction.UP);
				}
			}
		});
		scene("lote4a_maquinas", 2, 0.6, 5, 180, 20, (p, o) -> {
			int i = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				set(p, o.offset(i, 0, 0), PaintContent.PAINT_MIXER.get().defaultBlockState().setValue(OBBlock.Four.FACING, d));
				if (i > 0) ((PaintMixerBlockEntity)p.level().getBlockEntity(o.offset(i, 0, 0))).inventory.setStackInSlot(0, i == 1? new ItemStack(Items.MILK_BUCKET) : PaintCanItem.create(0x30A0E0, 30));
				set(p, o.offset(i, 0, 2), PaintContent.PAINT_CAN.get().defaultBlockState().setValue(OBBlock.Four.FACING, d));
				((PaintCanBlockEntity)p.level().getBlockEntity(o.offset(i, 0, 2))).onPlacedBy(null, p, PaintCanItem.create(ColorMeta.values()[i * 3 + 1].rgb, 30));
				i++;
			}
			set(p, o.offset(5, 0, 0), PaintContent.DRAWING_TABLE.get().defaultBlockState().setValue(OBBlock.Four.FACING, Direction.SOUTH));
			set(p, o.offset(5, 0, 2), PaintContent.DRAWING_TABLE.get().defaultBlockState().setValue(OBBlock.Four.FACING, Direction.EAST));
		});
		scene("lote4a_gui_misturador", 0, 0, 3, 180, 0, 100, (p, o) -> {
			set(p, o, PaintContent.PAINT_MIXER.get());
			final PaintMixerBlockEntity be = (PaintMixerBlockEntity)p.level().getBlockEntity(o);
			be.inventory.setStackInSlot(0, new ItemStack(Items.MILK_BUCKET));
			be.inventory.setStackInSlot(2, new ItemStack(Items.CYAN_DYE, 5));
			be.inventory.setStackInSlot(3, new ItemStack(Items.MAGENTA_DYE, 5));
			be.inventory.setStackInSlot(4, new ItemStack(Items.YELLOW_DYE, 5));
			be.inventory.setStackInSlot(5, new ItemStack(Items.BLACK_DYE, 5));
			be.changeColor(0x30A0E0);
			later(() -> NetworkHooks.openScreen(p, be, o));
		}, () -> {});
		for (boolean glyphs : new boolean[] { false, true })
			scene(glyphs? "lote4a_gui_mesa_letras" : "lote4a_gui_mesa", 0, 0, 3, 180, 0, 60, (p, o) -> {
				set(p, o, PaintContent.DRAWING_TABLE.get());
				final DrawingTableBlockEntity be = (DrawingTableBlockEntity)p.level().getBlockEntity(o);
				be.input.setStackInSlot(0, new ItemStack(PaintContent.UNPREPARED_STENCIL.get(), 12));
				later(() -> {
					NetworkHooks.openScreen(p, be, o);
					if (glyphs && p.containerMenu instanceof DrawingTableMenu menu) menu.receiveAction(p, DrawingTableMenu.ACTION_MODE, new net.minecraft.nbt.CompoundTag());
				});
			}, () -> {});
		scene("lote4a_itens", 0, 0, 0, 180, 0, 20, (p, o) -> {
			int slot = 9;
			for (var item : java.util.List.of(PaintContent.CANVAS, PaintContent.CANVAS_GLASS, PaintContent.PAINT_MIXER, PaintContent.DRAWING_TABLE, PaintContent.SKY, PaintContent.SKY_INVERTED))
				inventory(p, slot++, new ItemStack(item.get()));
			for (var item : java.util.List.of(PaintContent.PAINTBRUSH, PaintContent.SQUEEGEE, PaintContent.UNPREPARED_STENCIL, PaintContent.SKETCHING_PENCIL, PaintContent.PENCIL_GLASSES, PaintContent.TECHNICOLOR_GLASSES, PaintContent.SERIOUS_GLASSES))
				inventory(p, slot++, new ItemStack(item.get()));
			inventory(p, slot++, brush(0xD04020));
			inventory(p, slot++, CrayonGlassesItem.create(0x40C040));
			inventory(p, slot++, PaintCanItem.create(0x3070D0, 30));
			inventory(p, slot++, PaintCanItem.create(0xD04020, 12));
			inventory(p, slot++, StencilItem.create(StencilPattern.CREEPER_FACE, 4));
			inventory(p, slot++, StencilItem.create(StencilPattern.MUSIC, 1));
			for (char c : "Ab?9".toCharArray())
				inventory(p, slot++, GlyphItem.create(GlyphItem.indexOf(c), 1));
			for (ImaginaryItem.Mode mode : ImaginaryItem.Mode.values()) {
				if (slot < 36) inventory(p, slot++, ImaginaryItem.create(0xD04020, mode));
				inventory(p, mode.ordinal(), ImaginaryItem.create(null, mode));
			}
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		}, OPEN_INVENTORY);
		scene("lote4a_letras", 1.6, 0.6, 4, 180, 0, (p, o) -> {
			for (int x = 0; x < 5; x++)
				for (int y = 0; y < 3; y++)
					set(p, o.offset(x, y, 0), Blocks.WHITE_CONCRETE);
			int i = 0;
			for (char c : "OpenBlocks".toCharArray()) {
				final GlyphEntity e = new GlyphEntity(p.level(), o.offset(i / 2, 1, 1), Direction.SOUTH, GlyphItem.indexOf(c), (byte)(i % 2 * 8 + 4), (byte)(4 + i));
				p.level().addFreshEntity(e);
				i++;
			}
			for (Direction d : new Direction[] { Direction.WEST, Direction.EAST, Direction.NORTH }) {
				set(p, o.offset(d.getStepX() * 3 + 2, 0, 1), Blocks.WHITE_CONCRETE);
				p.level().addFreshEntity(new GlyphEntity(p.level(), o.offset(d.getStepX() * 3 + 2, 0, 1).relative(d.getOpposite()), d.getOpposite(), GlyphItem.indexOf('F'), (byte)8, (byte)8));
			}
			p.setItemInHand(InteractionHand.MAIN_HAND, GlyphItem.create(GlyphItem.indexOf('Z'), 5));
		});
		scene("lote4a_imaginario_serio", 7, 4, 9, 180, 25, (p, o) -> {
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PaintContent.SERIOUS_GLASSES.get()));
			imaginary(p, o);
		});
		scene("lote4a_imaginario_sem", 7, 4, 9, 180, 25, PaintScenes::imaginary);
		scene("lote4a_imaginario_lapis", 7, 4, 9, 180, 25, (p, o) -> {
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PaintContent.PENCIL_GLASSES.get()));
			imaginary(p, o);
		});
		scene("lote4a_oculos", 1.5, 0.6, 2.6, 180, 0, (p, o) -> {
			final ItemStack[] helmets = { new ItemStack(PaintContent.PENCIL_GLASSES.get()), CrayonGlassesItem.create(0xD04020), new ItemStack(PaintContent.TECHNICOLOR_GLASSES.get()), new ItemStack(PaintContent.SERIOUS_GLASSES.get()) };
			for (int i = 0; i < helmets.length; i++) {
				final ArmorStand stand = EntityType.ARMOR_STAND.create(p.level());
				stand.moveTo(o.getX() + i, o.getY(), o.getZ(), 0, 0);
				stand.setItemSlot(EquipmentSlot.HEAD, helmets[i]);
				p.level().addFreshEntity(stand);
			}
		});
		scene("lote4a_oculos_jogador", 0, 0, 0, 180, 0, (p, o) -> {
			p.setItemSlot(EquipmentSlot.HEAD, CrayonGlassesItem.create(0x40C040));
			later(() -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT)));
		});
		scene("lote4a_misturando", 0, -0.4, 1.8, 180, 10, 90, (p, o) -> {
			for (int x = -1; x < 2; x++) {
				set(p, o.offset(x, 0, 0), PaintContent.PAINT_MIXER.get().defaultBlockState().setValue(OBBlock.Four.FACING, Direction.SOUTH));
				final PaintMixerBlockEntity be = (PaintMixerBlockEntity)p.level().getBlockEntity(o.offset(x, 0, 0));
				if (x == -1) continue;
				be.inventory.setStackInSlot(0, x == 0? new ItemStack(Items.MILK_BUCKET) : PaintCanItem.create(0x30A0E0, 30));
				if (x == 1) continue;
				be.inventory.setStackInSlot(3, new ItemStack(Items.MAGENTA_DYE, 5));
				be.inventory.setStackInSlot(4, new ItemStack(Items.YELLOW_DYE, 5));
				be.changeColor(0xFF0000);
			}
		}, () -> {});
		scene("lote4a_lata", 1, -0.6, 3, 180, 10, (p, o) -> {
			int i = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				set(p, o.offset(i, 0, 0), PaintContent.PAINT_CAN.get().defaultBlockState().setValue(OBBlock.Four.FACING, d));
				((PaintCanBlockEntity)p.level().getBlockEntity(o.offset(i, 0, 0))).onPlacedBy(null, p, PaintCanItem.create(ColorMeta.values()[i * 3 + 1].rgb, 30));
				i++;
			}
		});
		scene("lote4a_ceu", 2.5, 2, 7, 180, 5, (p, o) -> {
			for (int x = -4; x < 10; x++)
				for (int y = 0; y < 6; y++)
					set(p, o.offset(x, y, -3), Blocks.BRICKS);
			for (int x = 0; x < 3; x++)
				for (int y = 0; y < 4; y++)
					p.level().setBlock(o.offset(x, y, 0), PaintContent.SKY_INVERTED.get().defaultBlockState(), Block.UPDATE_ALL);
			set(p, o.offset(5, 0, 0), PaintContent.SKY.get());
			set(p, o.offset(5, 2, 0), PaintContent.SKY_INVERTED.get().defaultBlockState().setValue(openblocks.paint.SkyBlock.POWERED, true));
			set(p, o.offset(1, 0, 2), Blocks.POPPY);
		});
	}
}
