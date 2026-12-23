package openblocks.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.core.XpUtils;
import openblocks.utility.BigButtonBlock;
import openblocks.utility.BigButtonBlockEntity;
import openblocks.utility.ElevatorBlock;
import openblocks.utility.ElevatorHandler;
import openblocks.utility.FlagBlock;
import openblocks.utility.FlagBlockEntity;
import openblocks.utility.RopeLadderBlock;
import openblocks.utility.UtilityContent;

@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class UtilityTests {
	private static final BlockPos BASE = new BlockPos(4, 1, 4);

	private static void elevator(GameTestHelper h, BlockPos pos, DyeColor color) {
		h.setBlock(pos, UtilityContent.ELEVATORS.get(color).get());
	}

	private static void expectTeleport(GameTestHelper h, ServerPlayer player, Direction dir, boolean expected, int relY, String what) {
		final boolean moved = ElevatorHandler.onMovement(player, dir);
		T.equal(expected, moved, what);
		if (expected) T.equal(h.absolutePos(new BlockPos(0, relY, 0)).getY() + 1, player.getBlockY(), what + " (altura)");
	}

	@GameTest(template = T.EMPTY)
	public static void elevadorSobeEDesce(GameTestHelper h) {
		elevator(h, BASE, DyeColor.WHITE);
		elevator(h, BASE.above(5), DyeColor.WHITE);
		final ServerPlayer p = T.player(h, BASE.above());
		expectTeleport(h, p, Direction.UP, true, 6, "subir");
		p.setPos(p.getX(), h.absolutePos(BASE.above(6)).getY(), p.getZ());
		expectTeleport(h, p, Direction.UP, false, 0, "não há andar acima");
		expectTeleport(h, p, Direction.DOWN, true, 1, "descer");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void elevadorRegrasDeBloqueio(GameTestHelper h) {
		elevator(h, BASE, DyeColor.WHITE);
		elevator(h, BASE.above(8), DyeColor.RED);
		final ServerPlayer p = T.player(h, BASE.above());
		expectTeleport(h, p, Direction.UP, false, 0, "cor diferente");
		elevator(h, BASE.above(8), DyeColor.WHITE);
		h.setBlock(BASE.above(10), Blocks.STONE);
		expectTeleport(h, p, Direction.UP, false, 0, "sem espaço para a cabeça");
		h.setBlock(BASE.above(10), Blocks.TORCH);
		for (int i = 3; i < 7; i++)
			h.setBlock(BASE.above(i), Blocks.STONE);
		expectTeleport(h, p, Direction.UP, true, 9, "quatro blocos no caminho ainda passam");
		p.connection.teleport(p.getX(), h.absolutePos(BASE.above()).getY(), p.getZ(), 0, 0);
		h.setBlock(BASE.above(7), Blocks.STONE);
		expectTeleport(h, p, Direction.UP, false, 0, "cinco blocos no caminho bloqueiam");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void elevadorGiratorioViraJogador(GameTestHelper h) {
		final BlockState east = UtilityContent.ROTATING_ELEVATORS.get(DyeColor.WHITE).get().defaultBlockState().setValue(ElevatorBlock.Rotating.FACING, Direction.EAST);
		elevator(h, BASE, DyeColor.WHITE);
		h.setBlock(BASE.above(4), east);
		final ServerPlayer p = T.player(h, BASE.above());
		expectTeleport(h, p, Direction.UP, true, 5, "subir para o giratório");
		T.equal(90f, p.getYRot(), "direção do jogador");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, batch = "xpElevador")
	public static void elevadorCobraXp(GameTestHelper h) {
		elevator(h, BASE, DyeColor.WHITE);
		elevator(h, BASE.above(5), DyeColor.WHITE);
		final ServerPlayer p = T.player(h, BASE.above());
		Config.elevatorXpDrainRatio = 2;
		try {
			expectTeleport(h, p, Direction.UP, false, 0, "sem XP");
			XpUtils.addPlayerXP(p, 100);
			expectTeleport(h, p, Direction.UP, true, 6, "com XP");
			T.equal(92, XpUtils.getPlayerXP(p), "XP restante");
		} finally {
			Config.elevatorXpDrainRatio = 0;
		}
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void elevadorTingir(GameTestHelper h) {
		h.setBlock(BASE, UtilityContent.ROTATING_ELEVATORS.get(DyeColor.WHITE).get().defaultBlockState().setValue(ElevatorBlock.Rotating.FACING, Direction.WEST));
		final ServerPlayer p = T.player(h, BASE.above());
		T.useOn(h, p, new ItemStack(Items.RED_DYE), BASE, Direction.UP);
		final BlockState state = h.getBlockState(BASE);
		T.check(state.is(UtilityContent.ROTATING_ELEVATORS.get(DyeColor.RED).get()), "deveria ficar vermelho");
		T.equal(Direction.WEST, state.getValue(ElevatorBlock.Rotating.FACING), "direção preservada");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void contasDeXp(GameTestHelper h) {
		final ServerPlayer p = T.player(h, BASE);
		int accumulated = 0;
		for (int level = 0; level < 60; level++) {
			T.equal(accumulated, XpUtils.getExperienceForLevel(level), "XP do nível " + level);
			T.equal(level, XpUtils.getLevelForExperience(accumulated), "nível de " + accumulated);
			p.experienceLevel = level;
			T.equal(p.getXpNeededForNextLevel(), XpUtils.xpBarCap(level), "XP para subir do nível " + level);
			accumulated += XpUtils.xpBarCap(level);
		}
		p.experienceLevel = 0;
		p.experienceProgress = 0;
		for (int i = 0; i < 300; i++)
			XpUtils.addPlayerXP(p, 7);
		XpUtils.addPlayerXP(p, -500);
		T.check(Math.abs(XpUtils.getPlayerXP(p) - 1600) <= 1, "XP depois de somar e subtrair: " + XpUtils.getPlayerXP(p));
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, batch = "noite", timeoutTicks = 100)
	public static void sacoDeDormirNaoMudaRenascimento(GameTestHelper h) {
		final long time = h.getLevel().getDayTime();
		h.getLevel().setDayTime(18000);
		h.setBlock(BASE, Blocks.STONE);
		final ServerPlayer p = T.player(h, BASE.above());
		final BlockPos spawn = new BlockPos(1000, 70, 1000);
		p.setRespawnPosition(h.getLevel().dimension(), spawn, 0, true, false);
		p.getInventory().selected = 3;
		final ItemStack armor = new ItemStack(Items.DIAMOND_CHESTPLATE);
		armor.setHoverName(net.minecraft.network.chat.Component.literal("meu peitoral"));
		p.setItemSlot(EquipmentSlot.CHEST, armor);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(UtilityContent.SLEEPING_BAG.get()));
		h.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					// o nível só reconhece a noite depois de atualizar o brilho do céu
					h.getLevel().updateSkyBrightness();
					p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
					T.check(p.getItemBySlot(EquipmentSlot.CHEST).is(UtilityContent.SLEEPING_BAG.get()), "saco vestido");
					T.check(p.getMainHandItem().is(Items.DIAMOND_CHESTPLATE), "peitoral na mão");
					p.doTick();
					T.check(p.isSleeping(), "deveria estar dormindo");
					p.doTick();
					T.check(p.isSleeping(), "deveria continuar dormindo sem cama");
					T.equal(spawn, p.getRespawnPosition(), "renascimento durante o sono");
					p.stopSleepInBed(false, false);
					p.doTick();
					T.check(!p.isSleeping(), "acordou");
					T.equal(spawn, p.getRespawnPosition(), "renascimento depois do sono");
					T.check(p.getInventory().getItem(3).is(UtilityContent.SLEEPING_BAG.get()), "saco de volta ao slot 3");
					T.equal("meu peitoral", p.getItemBySlot(EquipmentSlot.CHEST).getHoverName().getString(), "peitoral devolvido");
					T.leave(p);
					h.getLevel().setDayTime(time);
				})
				.thenSucceed();
	}

	@GameTest(template = T.EMPTY, batch = "dia")
	public static void sacoDeDormirDeDia(GameTestHelper h) {
		h.getLevel().setDayTime(6000);
		h.getLevel().updateSkyBrightness();
		h.setBlock(BASE, Blocks.STONE);
		final ServerPlayer p = T.player(h, BASE.above());
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(UtilityContent.SLEEPING_BAG.get()));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		p.doTick();
		T.check(!p.isSleeping(), "não dorme de dia");
		T.equal(1, T.count(p, UtilityContent.SLEEPING_BAG.get()), "saco devolvido");
		T.check(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "peito vazio");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void escadaDeCordaDesenrola(GameTestHelper h) {
		final BlockPos wall = new BlockPos(4, 6, 2);
		h.setBlock(new BlockPos(4, 0, 3), Blocks.STONE);
		h.setBlock(wall, Blocks.STONE);
		final ServerPlayer p = T.player(h, new BlockPos(4, 6, 6));
		T.useOn(h, p, new ItemStack(UtilityContent.ROPE_LADDER.get(), 10), wall, Direction.SOUTH);
		for (int y = 1; y <= 6; y++) {
			h.assertBlockPresent(UtilityContent.ROPE_LADDER.get(), new BlockPos(4, y, 3));
			T.equal(Direction.SOUTH, h.getBlockState(new BlockPos(4, y, 3)).getValue(RopeLadderBlock.FACING), "frente da escada");
		}
		T.equal(4, p.getMainHandItem().getCount(), "itens restantes");
		h.setBlock(wall, Blocks.AIR);
		for (int y = 1; y <= 6; y++)
			h.assertBlockNotPresent(UtilityContent.ROPE_LADDER.get(), new BlockPos(4, y, 3));
		T.equal(6, T.dropped(h, UtilityContent.ROPE_LADDER.get().asItem()), "itens derrubados");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 60)
	public static void botaoGrandePulso(GameTestHelper h) {
		h.setBlock(BASE, Blocks.STONE);
		final ServerPlayer p = T.player(h, new BlockPos(4, 2, 7));
		T.useOn(h, p, new ItemStack(UtilityContent.BIG_BUTTON.get()), BASE, Direction.UP);
		final BlockPos pos = BASE.above();
		h.assertBlockPresent(UtilityContent.BIG_BUTTON.get(), pos);
		final BigButtonBlockEntity be = T.be(h, pos);
		be.inventory.setStackInSlot(0, new ItemStack(Items.STONE, 12));
		be.inventory.setStackInSlot(7, new ItemStack(Items.DIRT, 8));
		T.equal(20, T.reload(be).getTickTime(), "tempo salvo");
		T.useOn(h, p, ItemStack.EMPTY, pos, Direction.UP);
		h.assertBlockProperty(pos, BigButtonBlock.POWERED, true);
		h.startSequence()
				.thenExecuteAfter(18, () -> h.assertBlockProperty(pos, BigButtonBlock.POWERED, true))
				.thenExecuteAfter(4, () -> h.assertBlockProperty(pos, BigButtonBlock.POWERED, false))
				.thenExecute(() -> {
					h.setBlock(BASE, Blocks.AIR);
					h.assertBlockNotPresent(UtilityContent.BIG_BUTTON.get(), pos);
					T.equal(12, T.dropped(h, Items.STONE), "pedras devolvidas");
					T.equal(8, T.dropped(h, Items.DIRT), "terra devolvida");
					T.equal(1, T.dropped(h, UtilityContent.BIG_BUTTON.get().asItem()), "botão devolvido");
					T.leave(p);
				})
				.thenSucceed();
	}

	@GameTest(template = T.EMPTY)
	public static void esponjaSecaAgua(GameTestHelper h) {
		for (int x = 2; x <= 6; x++)
			h.setBlock(new BlockPos(x, 2, 4), Blocks.WATER);
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 1));
		h.setBlock(BASE.below(), Blocks.STONE);
		T.useOn(h, p, new ItemStack(UtilityContent.SPONGE.get()), BASE.below(), Direction.UP);
		for (int x = 2; x <= 6; x++)
			h.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 4));
		h.assertBlockPresent(UtilityContent.SPONGE.get(), BASE);
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 40)
	public static void esponjaQueimaComLava(GameTestHelper h) {
		h.setBlock(BASE.below(), Blocks.NETHERRACK);
		h.setBlock(BASE, UtilityContent.SPONGE.get());
		h.setBlock(BASE.north(), Blocks.LAVA);
		h.succeedWhen(() -> {
			h.assertBlockNotPresent(Blocks.LAVA, BASE.north());
			h.assertBlockPresent(Blocks.FIRE, BASE);
		});
	}

	@GameTest(template = T.EMPTY)
	public static void bandeira(GameTestHelper h) {
		h.setBlock(BASE, Blocks.OAK_FENCE);
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 7));
		T.useOn(h, p, new ItemStack(UtilityContent.FLAGS.get(DyeColor.LIME).get(), 5), BASE, Direction.UP);
		final BlockPos pos = BASE.above();
		h.assertBlockPresent(UtilityContent.FLAGS.get(DyeColor.LIME).get(), pos);
		T.useOn(h, p, ItemStack.EMPTY, pos, Direction.NORTH);
		T.equal(10f, T.<FlagBlockEntity>be(h, pos).getAngle(), "ângulo");
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(UtilityContent.FLAGS.get(DyeColor.LIME).get(), 5));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(p.getMainHandItem().is(UtilityContent.FLAGS.get(DyeColor.PINK).get().asItem()) && p.getMainHandItem().getCount() == 5, "troca de cor da pilha");
		h.setBlock(BASE, Blocks.AIR);
		T.check(!(h.getBlockState(pos).getBlock() instanceof FlagBlock), "bandeira cai sem apoio");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void chaveGiraBlocos(GameTestHelper h) {
		h.setBlock(BASE, UtilityContent.ROTATING_ELEVATORS.get(DyeColor.WHITE).get());
		final ServerPlayer p = T.player(h, new BlockPos(4, 1, 7));
		T.useOn(h, p, new ItemStack(UtilityContent.WRENCH.get()), BASE, Direction.EAST);
		h.assertBlockProperty(BASE, ElevatorBlock.Rotating.FACING, Direction.EAST);
		T.useOn(h, p, new ItemStack(UtilityContent.WRENCH.get()), BASE, Direction.EAST);
		h.assertBlockProperty(BASE, ElevatorBlock.Rotating.FACING, Direction.WEST);
		T.leave(p);
		h.succeed();
	}
}
