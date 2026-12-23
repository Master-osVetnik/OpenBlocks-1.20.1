package openblocks.test.client;

import static openblocks.test.client.SceneList.set;
import static openblocks.test.client.Scenes.later;
import static openblocks.test.client.Scenes.scene;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.network.NetworkHooks;
import openblocks.building.BuildingContent;
import openblocks.building.CartographerEntity;
import openblocks.building.CraneRegistry;
import openblocks.building.DonationStationBlockEntity;
import openblocks.building.EmptyMapItem;
import openblocks.building.GuideBlock;
import openblocks.building.GuideBlockEntity;
import openblocks.building.GuideBlockEntity.HalfAxis;
import openblocks.building.GuideOrientation;
import openblocks.building.GuideShape;
import openblocks.building.MapDataBuilder;
import openblocks.building.ProjectorBlockEntity;
import openblocks.building.VillageHighlighterBlock;
import openblocks.building.client.InfoBookScreen;

final class BuildingScenes {
	private BuildingScenes() {}

	private static final Runnable NOTHING = () -> {};
	private static final Runnable THIRD_PERSON = () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);

	private static GuideBlockEntity guide(ServerPlayer p, BlockPos pos, Block block, GuideShape shape, int size) {
		p.level().setBlockAndUpdate(pos, block.defaultBlockState());
		p.level().setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		final GuideBlockEntity be = (GuideBlockEntity)p.level().getBlockEntity(pos);
		for (HalfAxis axis : HalfAxis.values())
			be.setSize(axis, size);
		be.setMode(shape);
		return be;
	}

	static void register() {
		scene("lote4b_blocos", 4, 1.5, 7, 180, 20, (p, o) -> {
			int i = 0;
			for (Block b : List.of(BuildingContent.GUIDE.get(), BuildingContent.BUILDER_GUIDE.get(), BuildingContent.VILLAGE_HIGHLIGHTER.get(), BuildingContent.PROJECTOR.get(), BuildingContent.DONATION_STATION.get()))
				set(p, o.offset(i++ * 2, 0, 1), b);
			set(p, o.offset(4, 0, 3), BuildingContent.VILLAGE_HIGHLIGHTER.get().defaultBlockState().setValue(VillageHighlighterBlock.POWERED, true));
			i = 0;
			for (GuideOrientation g : GuideOrientation.values())
				set(p, o.offset(i % 6 * 2 - 1, 2 + i++ / 6 * 2, -3), BuildingContent.GUIDE.get().defaultBlockState().setValue(GuideBlock.ORIENTATION, g));
		});
		scene("lote4b_itens", 0, 0, 0, 180, 0, 20, (p, o) -> {
			int slot = 9;
			for (var item : List.of(BuildingContent.BEAM, BuildingContent.CRANE_ENGINE, BuildingContent.CRANE_MAGNET, BuildingContent.LINE, BuildingContent.MAP_CONTROLLER, BuildingContent.MAP_MEMORY, BuildingContent.ASSISTANT_BASE,
					BuildingContent.CRANE_BACKPACK, BuildingContent.CRANE_CONTROL, BuildingContent.CARTOGRAPHER, BuildingContent.EMPTY_MAP, BuildingContent.HEIGHT_MAP, BuildingContent.INFO_BOOK))
				p.getInventory().setItem(slot++, new ItemStack(item.get()));
			for (Block b : List.of(BuildingContent.GUIDE.get(), BuildingContent.BUILDER_GUIDE.get(), BuildingContent.VILLAGE_HIGHLIGHTER.get(), BuildingContent.PROJECTOR.get(), BuildingContent.DONATION_STATION.get()))
				p.getInventory().setItem(slot++, new ItemStack(b));
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BuildingContent.CRANE_BACKPACK.get()));
			p.setGameMode(GameType.SURVIVAL);
		}, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
		scene("lote4b_guia", 0, 5, 14, 180, 25, 60, (p, o) -> guide(p, o.above(), BuildingContent.GUIDE.get(), GuideShape.SPHERE, 5), NOTHING);
		scene("lote4b_guia_perto", 0.5, 0, 2.6, 185.4F, 26, 40, (p, o) -> set(p, o, BuildingContent.GUIDE.get()), NOTHING);
		scene("lote4b_guia_aprimorado", 0, 4, 11, 180, 25, 30, (p, o) -> {
			final GuideBlockEntity be = guide(p, o.offset(0, 2, 0), BuildingContent.BUILDER_GUIDE.get(), GuideShape.CUBOID, 4);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
			be.onItemUse(p, p.getMainHandItem(), null);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRICKS, 64));
			later(() -> {
				for (int i = 0; i < 12; i++)
					p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(o.offset(0, 2, 0).getCenter().add(0, 0.5, 0), Direction.UP, o.offset(0, 2, 0), false));
			});
		}, NOTHING);
		scene("lote4b_vila", 0, 18, 34, 180, 30, 60, (p, o) -> {
			p.level().setBlockAndUpdate(o, BuildingContent.VILLAGE_HIGHLIGHTER.get().defaultBlockState());
			p.level().setBlockAndUpdate(o.offset(5, 0, 0), Blocks.BELL.defaultBlockState());
			for (int i = 0; i < 4; i++) {
				p.level().setBlockAndUpdate(o.offset(8 + i * 2, 0, 3), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.NORTH));
				p.level().setBlockAndUpdate(o.offset(8 + i * 2, 0, 4), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH));
			}
			p.level().setBlockAndUpdate(o.offset(-1, 0, 0), Blocks.REDSTONE_BLOCK.defaultBlockState());
		}, NOTHING);
		scene("lote4b_guindaste", 0, 0, 0, 90, 10, 50, (p, o) -> crane(p, o, true), THIRD_PERSON);
		scene("lote4b_guindaste_fpp", 0, 0, 0, 180, 10, 50, (p, o) -> crane(p, o, true), NOTHING);
		scene("lote4b_guindaste_porco", 0, 0, 0, 200, 0, 50, (p, o) -> crane(p, o, false), () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		scene("lote4b_cartografo", 0, 0, 0, 180, 0, 40, (p, o) -> cartographer(p, o, false), NOTHING);
		scene("lote4b_cartografo_mapa", 0, 0, 0, 180, 0, 14, (p, o) -> cartographer(p, o, true), BuildingScenes::follow);
		scene("lote4b_projetor", 0.5, 1.5, 3.5, 180, 15, 110, (p, o) -> projector(p, o), NOTHING);
		scene("lote4b_projetor_tela", 0.5, 1, 3, 180, 25, 80, (p, o) -> {
			final ProjectorBlockEntity be = projector(p, o);
			later(() -> NetworkHooks.openScreen(p, be, be.getBlockPos()));
		}, NOTHING);
		scene("lote4b_doacoes", 0, 0, 3, 180, 25, 20, (p, o) -> {
			set(p, o, BuildingContent.DONATION_STATION.get());
			final DonationStationBlockEntity be = (DonationStationBlockEntity)p.level().getBlockEntity(o);
			be.inventory.setStackInSlot(0, new ItemStack(BuildingContent.CRANE_BACKPACK.get()));
			later(() -> NetworkHooks.openScreen(p, be, o));
		}, NOTHING);
		for (int page : new int[] { 0, 2, 4, 6, 8, 10, 14, -1 })
			scene("lote4b_livro_" + (page < 0? "fim" : page < 10? "0" + page : page), 0, 0, 0, 180, 0, 10, (p, o) -> {}, () -> {
				final InfoBookScreen book = new InfoBookScreen();
				Minecraft.getInstance().setScreen(book);
				book.showPage(page < 0? book.getPageCount() - 1 : page);
			});
	}

	private static void crane(ServerPlayer p, BlockPos o, boolean chest) {
		p.getAbilities().flying = false;
		p.onUpdateAbilities();
		p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BuildingContent.CRANE_BACKPACK.get()));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildingContent.CRANE_CONTROL.get()));
		later(() -> {
			final var magnet = CraneRegistry.getMagnet(p);
			final BlockPos under = magnet.blockPosition();
			if (chest) p.level().setBlockAndUpdate(under.atY(o.getY()), Blocks.CHEST.defaultBlockState());
			else {
				final Pig pig = EntityType.PIG.create(p.level());
				pig.setNoAi(true);
				pig.setPos(magnet.getX(), o.getY(), magnet.getZ());
				p.level().addFreshEntity(pig);
			}
			magnet.toggle();
		});
	}

	private static void cartographer(ServerPlayer p, BlockPos o, boolean map) {
		p.getAbilities().flying = false;
		p.onUpdateAbilities();
		final CartographerEntity e = new CartographerEntity(p, new ItemStack(BuildingContent.CARTOGRAPHER.get()));
		p.level().addFreshEntity(e);
		if (!map) return;
		p.setItemInHand(InteractionHand.MAIN_HAND, EmptyMapItem.create(1));
		p.setShiftKeyDown(true);
		e.interact(p, InteractionHand.MAIN_HAND);
	}

	/** Ele voa sozinho enquanto mapeia: mantém a câmera nele até a foto. */
	private static void follow() {
		final int[] left = { 20 };
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.RenderTickEvent evt) -> {
			final Minecraft mc = Minecraft.getInstance();
			if (left[0] <= 0 || evt.phase != net.minecraftforge.event.TickEvent.Phase.START || mc.level == null) return;
			mc.level.entitiesForRendering().forEach(e -> {
				if (!(e instanceof CartographerEntity) || e.distanceTo(mc.player) > 8) return;
				mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getPosition(evt.renderTickTime).add(0, 0.1, 0));
			});
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent evt) -> {
			if (evt.phase == net.minecraftforge.event.TickEvent.Phase.END) left[0]--;
		});
	}

	private static ProjectorBlockEntity projector(ServerPlayer p, BlockPos o) {
		for (int i = 0; i < 24; i++)
			for (int j = 0; j < 24; j++) {
				final int height = (int)(6 + 5 * Math.sin(i * 0.4) * Math.cos(j * 0.3));
				for (int y = 0; y < height; y++)
					set(p, o.offset(i - 12, 124 + y * 3, j - 40), y == height - 1? Blocks.GRASS_BLOCK : Blocks.STONE);
				if (height < 4) for (int y = height; y < 4; y++)
					set(p, o.offset(i - 12, 124 + y * 3, j - 40), Blocks.WATER);
			}
		final BlockPos pos = o;
		set(p, pos, BuildingContent.PROJECTOR.get());
		final ProjectorBlockEntity be = (ProjectorBlockEntity)p.level().getBlockEntity(pos);
		be.inventory.setStackInSlot(0, EmptyMapItem.create(0));
		final MapDataBuilder builder = MapDataBuilder.start(p.serverLevel(), be.getMapId(), o.getX(), o.getZ() - 24);
		final List<MapDataBuilder.ChunkJob> jobs = new java.util.ArrayList<>(builder.createJobs(new java.util.BitSet()));
		for (MapDataBuilder.ChunkJob job; (job = MapDataBuilder.doNextChunk(p.serverLevel(), o.getX(), o.getZ(), jobs)) != null;)
			jobs.remove(job);
		return be;
	}
}
