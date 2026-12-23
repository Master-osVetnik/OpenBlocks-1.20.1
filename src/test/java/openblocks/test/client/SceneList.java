package openblocks.test.client;

import static openblocks.test.client.Scenes.later;
import static openblocks.test.client.Scenes.scene;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import openblocks.utility.BigButtonBlock;
import openblocks.utility.BigButtonBlockEntity;
import openblocks.utility.ElevatorBlock;
import openblocks.utility.FlagBlock;
import openblocks.utility.FlagBlockEntity;
import openblocks.utility.RopeLadderBlock;
import openblocks.utility.UtilityContent;

final class SceneList {
	private SceneList() {}

	static void set(ServerPlayer p, BlockPos pos, BlockState state) {
		p.serverLevel().setBlock(pos, state, Block.UPDATE_CLIENTS);
	}

	static void set(ServerPlayer p, BlockPos pos, Block block) {
		set(p, pos, block.defaultBlockState());
	}

	static void register() {
		scene("lote1_blocos", 1, 3, 12, 180, 15, (p, o) -> {
			int i = 0;
			for (DyeColor c : DyeColor.values()) {
				set(p, o.offset(i % 8 * 1, i / 8, 0), UtilityContent.ELEVATORS.get(c).get());
				set(p, o.offset(8 + i % 4, i / 4 % 4, 0), UtilityContent.ROTATING_ELEVATORS.get(c).get().defaultBlockState().setValue(ElevatorBlock.Rotating.FACING, Direction.from2DDataValue(i % 4)));
				final BlockPos f = o.offset(i % 8 * 2, 0, 5 - i / 8 * 2);
				set(p, f, UtilityContent.FLAGS.get(c).get().defaultBlockState().setValue(FlagBlock.FACING, Direction.UP));
				((FlagBlockEntity)p.level().getBlockEntity(f)).setAngle(i * 20);
				i++;
			}
			final Level l = p.level();
			for (int x = -4; x < 0; x++)
				for (int y = 0; y < 4; y++)
					set(p, o.offset(x, y, 0), Blocks.STONE);
			set(p, o.offset(-4, 1, 1), UtilityContent.BIG_BUTTON.get().defaultBlockState().setValue(BigButtonBlock.FACING, Direction.SOUTH));
			set(p, o.offset(-3, 1, 1), UtilityContent.BIG_BUTTON_WOOD.get().defaultBlockState().setValue(BigButtonBlock.FACING, Direction.SOUTH).setValue(BigButtonBlock.POWERED, true));
			set(p, o.offset(-2, 1, 1), UtilityContent.FLAGS.get(DyeColor.RED).get().defaultBlockState().setValue(FlagBlock.FACING, Direction.SOUTH));
			for (int y = 0; y < 4; y++)
				set(p, o.offset(-1, y, 1), UtilityContent.ROPE_LADDER.get().defaultBlockState().setValue(RopeLadderBlock.FACING, Direction.SOUTH));
			set(p, o.offset(-6, 0, 1), UtilityContent.SPONGE.get());
			set(p, o.offset(-6, 1, 1), UtilityContent.SCAFFOLDING.get());
			set(p, o.offset(-6, 2, 1), UtilityContent.SCAFFOLDING.get());
			set(p, o.offset(-7, 1, 1), UtilityContent.LADDER.get().defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Direction.SOUTH));
			set(p, o.offset(-7, 0, 3), UtilityContent.LADDER.get());
			for (int x = -5; x < 0; x++)
				for (int z = 3; z < 6; z++)
					set(p, o.offset(x, 0, z), UtilityContent.PATH.get());
		});
		scene("lote1_itens", 0, 0, 0, 180, 0, 20, (p, o) -> {
			int slot = 0;
			for (var item : java.util.List.of(UtilityContent.HANG_GLIDER, UtilityContent.SLEEPING_BAG, UtilityContent.SPONGE_ON_A_STICK, UtilityContent.SLIMALYZER, UtilityContent.PEDOMETER, UtilityContent.WRENCH))
				p.getInventory().setItem(9 + slot++, new ItemStack(item.get()));
			for (Block b : java.util.List.of(UtilityContent.LADDER.get(), UtilityContent.ROPE_LADDER.get(), UtilityContent.SCAFFOLDING.get(), UtilityContent.SPONGE.get(), UtilityContent.BIG_BUTTON.get(), UtilityContent.BIG_BUTTON_WOOD.get(), UtilityContent.PATH.get(), UtilityContent.FLAGS.get(DyeColor.LIME).get(), UtilityContent.ELEVATORS.get(DyeColor.CYAN).get(), UtilityContent.ROTATING_ELEVATORS.get(DyeColor.ORANGE).get()))
				p.getInventory().setItem(9 + slot++, new ItemStack(b));
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		}, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
		scene("lote1_botao_tela", 0, 0, 0, 180, 0, 20, (p, o) -> {
			set(p, o.north(2), UtilityContent.BIG_BUTTON.get());
			final BigButtonBlockEntity be = (BigButtonBlockEntity)p.level().getBlockEntity(o.north(2));
			be.inventory.setStackInSlot(2, new ItemStack(Items.STONE, 33));
			later(() -> NetworkHooks.openScreen(p, be, o.north(2)));
		}, () -> {});
		scene("lote1_asa_delta", 0, 30, 0, 180, 10, 15, SceneList::glide, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
		scene("lote1_asa_delta_fpp", 0, 30, 0, 180, 10, 15, SceneList::glide, () -> {});
		scene("lote1_saco", 0, 0, 0, 0, 20, 20, (p, o) -> {
			p.serverLevel().setDayTime(18000);
			p.serverLevel().updateSkyBrightness();
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			set(p, o.offset(0, 0, 3), Blocks.GLOWSTONE);
			set(p, o.offset(2, 0, 0), Blocks.GLOWSTONE);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(UtilityContent.SLEEPING_BAG.get()));
			p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		}, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
	}

	private static void glide(ServerPlayer p, BlockPos o) {
		p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(UtilityContent.HANG_GLIDER.get()));
		later(() -> p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND));
	}
}
