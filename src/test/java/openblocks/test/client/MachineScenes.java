package openblocks.test.client;

import static openblocks.test.client.SceneList.set;
import static openblocks.test.client.Scenes.later;
import static openblocks.test.client.Scenes.scene;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.network.NetworkHooks;
import openblocks.core.OBBlock;
import openblocks.machine.*;

final class MachineScenes {
	private MachineScenes() {}

	private static final Runnable NONE = () -> {};

	@SuppressWarnings("unchecked")
	private static <T> T be(ServerPlayer p, BlockPos pos) {
		return (T)p.level().getBlockEntity(pos);
	}

	private static BlockState four(Block block, Direction dir) {
		return block.defaultBlockState().setValue(OBBlock.Four.FACING, dir);
	}

	private static BlockState six(Block block, Direction dir) {
		return block.defaultBlockState().setValue(OBBlock.Six.FACING, dir);
	}

	private static BlockState two(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(OBBlock.Two.AXIS, axis);
	}

	private static void tank(ServerPlayer p, BlockPos pos, Fluid fluid, int amount) {
		set(p, pos, MachineContent.TANK.get());
		if (amount > 0) MachineScenes.<TankBlockEntity>be(p, pos).getTank().setFluid(new FluidStack(fluid, amount));
	}

	private static ItemStack filled(Fluid fluid, int amount) {
		final ItemStack result = new ItemStack(MachineContent.TANK.get());
		TankBlockItem.saveTank(result, new FluidStack(fluid, amount));
		return result;
	}

	/** Abre a tela da máquina; a aba pedida é clicada pelo cliente. */
	private static void gui(String name, Block block, int tab, BiConsumer<ServerPlayer, BlockPos> setup) {
		scene("lote2_tela_" + name, 0, 0, 0, 180, 0, 30, (p, o) -> {
			final BlockPos pos = o.north(2);
			set(p, pos, block);
			setup.accept(p, pos);
			p.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 7));
			later(() -> NetworkHooks.openScreen(p, (MenuProvider)p.level().getBlockEntity(pos), pos));
		}, () -> {
			if (tab < 0) return;
			final Minecraft mc = Minecraft.getInstance();
			new Thread(() -> {
				try {
					Thread.sleep(700);
				} catch (InterruptedException e) {
					return;
				}
				mc.execute(() -> {
					if (!(mc.screen instanceof AbstractContainerScreen<?> s)) return;
					s.mouseClicked(s.getGuiLeft() + s.getXSize() + 8, s.getGuiTop() + 12 + tab * 25, 0);
				});
			}).start();
		});
	}

	static void register() {
		final Fluid xp = XpJuice.FLUID.get();

		scene("lote2_blocos", 4, 2.5, 6, 180, 25, 60, (p, o) -> {
			int x = 0;
			for (Block b : List.of(MachineContent.HEAL.get(), MachineContent.XP_BOTTLER.get(), MachineContent.AUTO_ANVIL.get(), MachineContent.AUTO_ENCHANTMENT_TABLE.get(), MachineContent.VACUUM_HOPPER.get())) {
				BlockState s = b.defaultBlockState();
				if (s.hasProperty(OBBlock.Four.FACING)) s = four(b, Direction.SOUTH);
				set(p, o.offset(x, 0, 0), s);
				x += 2;
			}
			x = 0;
			for (Block b : List.of(MachineContent.BLOCK_BREAKER.get(), MachineContent.BLOCK_PLACER.get(), MachineContent.ITEM_DROPPER.get()))
				for (Direction d : new Direction[] { Direction.UP, Direction.SOUTH, Direction.EAST })
					set(p, o.offset(x++, 0, 3), six(b, d));
			set(p, o.offset(-1, 0, 3), four(MachineContent.XP_DRAIN.get(), Direction.SOUTH));
		}, NONE);

		scene("lote2_moveis", 3, 2.5, 5, 180, 30, 60, (p, o) -> {
			set(p, o.offset(0, 0, 0), MachineContent.FAN.get());
			set(p, o.offset(0, 0, -1), Blocks.REDSTONE_BLOCK);
			MachineScenes.<FanBlockEntity>be(p, o).onNeighbourChanged(o);
			set(p, o.offset(2, 0, 0), two(MachineContent.SPRINKLER.get(), Direction.Axis.X));
			set(p, o.offset(2, 0, 2), two(MachineContent.SPRINKLER.get(), Direction.Axis.Z));
			set(p, o.offset(4, 0, 0), two(MachineContent.BEAR_TRAP.get(), Direction.Axis.X));
			set(p, o.offset(4, 0, 2), two(MachineContent.BEAR_TRAP.get(), Direction.Axis.Z));
			set(p, o.offset(6, 0, 0), MachineContent.CANNON.get());
			set(p, o.offset(6, 0, 2), MachineContent.CANNON.get());
			MachineScenes.<CannonBlockEntity>be(p, o.offset(6, 0, 2)).setTarget(o.offset(14, 0, 2));
			set(p, o.offset(0, 0, 2), MachineContent.FAN.get());
		}, NONE);

		scene("lote2_armadilha_presa", 0, 0.2, 2.5, 180, 25, 60, (p, o) -> {
			set(p, o, MachineContent.BEAR_TRAP.get());
			later(() -> new Thread(() -> {
				try {
					Thread.sleep(1200);
				} catch (InterruptedException e) {
					return;
				}
				p.server.execute(() -> {
					final net.minecraft.world.entity.animal.Chicken pig = EntityType.CHICKEN.create(p.level());
					pig.moveTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
					p.level().addFreshEntity(pig);
				});
			}).start());
		}, NONE);

		scene("lote2_alvo_chuveiro", 2, 1.5, 5, 180, 15, 60, (p, o) -> {
			set(p, o, four(MachineContent.TARGET.get(), Direction.SOUTH));
			set(p, o.offset(2, 0, 0), four(MachineContent.TARGET.get(), Direction.NORTH));
			later(() -> p.level().setBlockAndUpdate(o.offset(2, 0, -1), Blocks.REDSTONE_BLOCK.defaultBlockState()));
			tank(p, o.offset(4, 2, 0), xp, 16000);
			set(p, o.offset(4, 2, 1), four(MachineContent.XP_SHOWER.get(), Direction.SOUTH));
			p.level().setBlockAndUpdate(o.offset(4, 3, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
		}, NONE);

		scene("lote2_tanques", 4, 3, 9, 180, 15, 60, (p, o) -> {
			for (int x = 0; x < 3; x++)
				for (int z = 0; z < 2; z++)
					for (int y = 0; y < 2; y++)
						tank(p, o.offset(x, y, z), Fluids.WATER, y == 0? 16000 : 6000);
			tank(p, o.offset(4, 0, 0), Fluids.LAVA, 16000);
			tank(p, o.offset(4, 1, 0), Fluids.LAVA, 9000);
			tank(p, o.offset(6, 0, 0), xp, 8000);
			tank(p, o.offset(8, 0, 0), Fluids.WATER, 0);
			tank(p, o.offset(8, 1, 0), Fluids.WATER, 0);
			tank(p, o.offset(9, 0, 0), Fluids.WATER, 0);
			tank(p, o.offset(6, 0, 3), Fluids.WATER, 16000);
			tank(p, o.offset(7, 0, 3), Fluids.LAVA, 5000);
		}, NONE);

		scene("lote2_funil_lados", 1, 1.5, 3, 180, 20, 60, (p, o) -> {
			for (int i = 0; i < 3; i++) {
				final BlockPos pos = o.offset(i * 2 - 1, 0, 0);
				set(p, pos, MachineContent.VACUUM_HOPPER.get());
				final VacuumHopperBlockEntity be = be(p, pos);
				for (Direction d : Direction.values()) {
					if (i != 1) be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_ITEMS, d, true);
					if (i != 0) be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_XP, d, true);
				}
				be.onSideConfigChanged();
			}
		}, NONE);

		scene("lote2_irrigador", 1, 1.6, 4, 180, 20, 100, (p, o) -> {
			tank(p, o.offset(1, -1, 0), Fluids.WATER, 16000);
			set(p, o.offset(1, 0, 0), MachineContent.SPRINKLER.get());
		}, NONE);

		scene("lote2_canhao_mira", 0, 1.5, 4, 210, 5, 60, (p, o) -> {
			set(p, o, MachineContent.CANNON.get());
			set(p, o.west(), Blocks.CHEST);
			((net.minecraft.world.level.block.entity.ChestBlockEntity)p.level().getBlockEntity(o.west())).setItem(0, new ItemStack(Items.DIAMOND, 64));
			MachineScenes.<CannonBlockEntity>be(p, o).setTarget(o.offset(8, -1, -3));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachineContent.POINTER.get()));
			later(() -> p.level().setBlockAndUpdate(o.north(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
		}, NONE);

		scene("lote2_mesa_aberta", 0, 0.6, 2, 180, 25, 80, (p, o) -> {
			set(p, o, MachineContent.AUTO_ENCHANTMENT_TABLE.get());
			for (BlockPos shelf : EnchantmentTableBlock.BOOKSHELF_OFFSETS)
				if (shelf.getZ() < 2) set(p, o.offset(shelf), Blocks.BOOKSHELF);
		}, NONE);

		scene("lote2_itens", 0, 0, 0, 180, 0, 20, (p, o) -> {
			int slot = 9;
			for (Block b : List.of(MachineContent.HEAL.get(), MachineContent.TARGET.get(), MachineContent.FAN.get(), MachineContent.XP_DRAIN.get(), MachineContent.XP_SHOWER.get(), MachineContent.XP_BOTTLER.get(), MachineContent.VACUUM_HOPPER.get(),
					MachineContent.SPRINKLER.get(), MachineContent.AUTO_ANVIL.get(), MachineContent.AUTO_ENCHANTMENT_TABLE.get(), MachineContent.BLOCK_BREAKER.get(), MachineContent.BLOCK_PLACER.get(), MachineContent.ITEM_DROPPER.get(),
					MachineContent.CANNON.get(), MachineContent.BEAR_TRAP.get(), MachineContent.TANK.get()))
				p.getInventory().setItem(slot++, new ItemStack(b));
			for (ItemStack s : List.of(filled(Fluids.WATER, 16000), filled(Fluids.LAVA, 8000), filled(xp, 4000), new ItemStack(MachineContent.POINTER.get()), new ItemStack(MachineContent.XP_BUCKET.get())))
				p.getInventory().setItem(slot++, s);
			p.setGameMode(GameType.SURVIVAL);
		}, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));

		scene("lote2_mao", 0, 0, 0, 180, 0, 30, (p, o) -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, filled(Fluids.WATER, 12000));
			p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(MachineContent.CANNON.get()));
		}, NONE);

		for (int tab = -1; tab < 3; tab += 3)
			gui("engarrafador" + (tab + 1), MachineContent.XP_BOTTLER.get(), tab, (p, pos) -> {
				final XpBottlerBlockEntity be = be(p, pos);
				be.inventory.setStackInSlot(0, new ItemStack(Items.GLASS_BOTTLE, 30));
				be.getTank().setFluid(FluidXpUtils.xpStack(100000));
				be.getSideConfig().set(XpBottlerBlockEntity.CHANNEL_INPUT, Direction.UP, true);
			});
		gui("bigorna", MachineContent.AUTO_ANVIL.get(), 1, (p, pos) -> {
			final AutoAnvilBlockEntity be = be(p, pos);
			be.getTank().setFluid(FluidXpUtils.xpStack(be.getTank().getCapacity() / 3));
			be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND_SWORD));
			be.getSideConfig().set(AutoAnvilBlockEntity.CHANNEL_MODIFIER, Direction.SOUTH, true);
			be.getSideConfig().setAuto(AutoAnvilBlockEntity.CHANNEL_MODIFIER, true);
		});
		gui("mesa", MachineContent.AUTO_ENCHANTMENT_TABLE.get(), -1, (p, pos) -> {
			final AutoEnchantmentTableBlockEntity be = be(p, pos);
			be.getTank().setFluid(FluidXpUtils.xpStack(be.getTank().getCapacity() / 2));
			be.setPowerLimit(12);
			be.setSelectedLevel(2);
			set(p, pos.offset(2, 0, 0), Blocks.BOOKSHELF);
			set(p, pos.offset(-2, 0, 0), Blocks.BOOKSHELF);
		});
		gui("funil", MachineContent.VACUUM_HOPPER.get(), 0, (p, pos) -> {
			final VacuumHopperBlockEntity be = be(p, pos);
			be.inventory.setStackInSlot(4, new ItemStack(Items.APPLE, 3));
			be.getTank().setFluid(FluidXpUtils.xpStack(500));
			be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_ITEMS, Direction.UP, true);
			be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_ITEMS, Direction.SOUTH, true);
		});
		gui("irrigador", MachineContent.SPRINKLER.get(), -1, (p, pos) -> MachineScenes.<SprinklerBlockEntity>be(p, pos).inventory.setStackInSlot(0, new ItemStack(Items.BONE_MEAL, 5)));
		gui("colocador", MachineContent.BLOCK_PLACER.get(), -1, (p, pos) -> MachineScenes.<BlockPlacerBlockEntity>be(p, pos).inventory.setStackInSlot(4, new ItemStack(Items.STONE, 5)));
		gui("soltador", MachineContent.ITEM_DROPPER.get(), -1, (p, pos) -> {
			final ItemDropperBlockEntity be = be(p, pos);
			be.setItemSpeed(1.5);
			be.setUseRedstoneStrength(true);
		});
	}

}
