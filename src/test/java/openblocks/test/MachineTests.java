package openblocks.test;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import openblocks.Config;
import openblocks.OpenBlocks;
import openblocks.core.OBBlock;
import openblocks.core.OBInventory;
import openblocks.core.OBTank;
import openblocks.core.XpUtils;
import openblocks.machine.*;

@GameTestHolder(OpenBlocks.MODID)
@PrefixGameTestTemplate(false)
public class MachineTests {
	private static final BlockPos BASE = new BlockPos(4, 2, 4);

	// ---- apoio

	private static int cap() {
		return TankBlockEntity.getTankCapacity();
	}

	private static OBTank tank(GameTestHelper h, BlockPos pos) {
		return T.<TankBlockEntity>be(h, pos).getTank();
	}

	private static OBTank placeTank(GameTestHelper h, BlockPos pos, FluidStack fluid) {
		h.setBlock(pos, MachineContent.TANK.get());
		if (!fluid.isEmpty()) tank(h, pos).setFluid(fluid);
		return tank(h, pos);
	}

	private static FluidStack water(int amount) {
		return new FluidStack(Fluids.WATER, amount);
	}

	private static int xpToFluid(int xp) {
		return FluidXpUtils.xpJuice().xpToFluid(xp);
	}

	private static FluidStack xp(int points) {
		return FluidXpUtils.xpStack(xpToFluid(points));
	}

	private static int xpIn(OBTank tank) {
		return FluidXpUtils.xpJuice().fluidToXp(tank.getFluidAmount());
	}

	private static IItemHandler items(GameTestHelper h, BlockPos pos) {
		return T.be(h, pos).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(() -> new IllegalStateException("sem inventário"));
	}

	private static int count(IItemHandler inv, Item item) {
		int result = 0;
		for (int i = 0; i < inv.getSlots(); i++)
			if (inv.getStackInSlot(i).is(item)) result += inv.getStackInSlot(i).getCount();
		return result;
	}

	private static void fillChest(GameTestHelper h, BlockPos pos, Item item) {
		h.setBlock(pos, Blocks.CHEST);
		final IItemHandler inv = items(h, pos);
		for (int i = 0; i < inv.getSlots(); i++)
			inv.insertItem(i, new ItemStack(item, 64), false);
	}

	private static ItemEntity drop(GameTestHelper h, Vec3 relative, ItemStack stack) {
		final Vec3 pos = h.absoluteVec(relative);
		final ItemEntity item = new ItemEntity(h.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
		h.getLevel().addFreshEntity(item);
		return item;
	}

	private static ExperienceOrb orb(GameTestHelper h, Vec3 relative, int value) {
		final Vec3 pos = h.absoluteVec(relative);
		final ExperienceOrb orb = new ExperienceOrb(h.getLevel(), pos.x, pos.y, pos.z, value);
		orb.setDeltaMovement(Vec3.ZERO);
		h.getLevel().addFreshEntity(orb);
		return orb;
	}

	private static int orbXp(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(ExperienceOrb.class, T.area(h)).stream().mapToInt(o -> {
			final var tag = new net.minecraft.nbt.CompoundTag();
			o.addAdditionalSaveData(tag);
			return tag.getInt("Count") * o.getValue();
		}).sum();
	}

	private static void floor(GameTestHelper h) {
		for (int x = 0; x < 9; x++)
			for (int z = 0; z < 9; z++)
				h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
	}

	private static void pulse(GameTestHelper h, BlockPos pos) {
		h.setBlock(pos, Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(4, () -> h.setBlock(pos, Blocks.AIR));
	}

	private static BlockState facing(Block block, Direction dir) {
		return block.defaultBlockState().setValue(OBBlock.Six.FACING, dir);
	}

	// ---- tanque

	@GameTest(template = T.EMPTY)
	public static void tanqueBaldes(GameTestHelper h) {
		final OBTank tank = placeTank(h, BASE, FluidStack.EMPTY);
		final ServerPlayer p = T.player(h, BASE.north(2));
		T.useOn(h, p, new ItemStack(Items.WATER_BUCKET), BASE, Direction.NORTH);
		T.equal(1000, tank.getFluidAmount(), "balde cheio esvazia no tanque");
		T.check(p.getMainHandItem().is(Items.BUCKET), "devolve o balde vazio, veio " + p.getMainHandItem());
		T.useOn(h, p, new ItemStack(Items.LAVA_BUCKET), BASE, Direction.NORTH);
		T.equal(1000, tank.getFluidAmount(), "outro líquido não mistura");
		T.check(h.getBlockState(BASE).is(MachineContent.TANK.get()), "tanque continua lá");
		p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 0);
		p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(h.absolutePos(BASE)));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 3));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.equal(0, tank.getFluidAmount(), "balde vazio enche no tanque");
		T.equal(1, T.count(p, Items.WATER_BUCKET), "um balde de água");
		T.equal(2, T.count(p, Items.BUCKET), "sobram dois vazios");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueQuebradoGuardaLiquido(GameTestHelper h) {
		placeTank(h, BASE, water(5432));
		final ServerPlayer p = T.player(h, BASE.north(2));
		// como no original, blocos de "rocha" só caem com picareta
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
		p.gameMode.destroyBlock(h.absolutePos(BASE));
		h.assertBlockPresent(Blocks.AIR, BASE);
		final var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h));
		T.equal(1, drops.size(), "um item");
		final ItemStack stack = drops.get(0).getItem().copy();
		drops.get(0).discard();
		T.equal(5432, TankBlockItem.readTank(stack).getAmount(), "líquido no item");
		floor(h);
		T.useOn(h, p, stack, BASE.below(), Direction.UP);
		T.equal(5432, tank(h, BASE).getFluidAmount(), "líquido de volta no bloco");
		T.check(p.getMainHandItem().isEmpty(), "item gasto");
		final TankBlockEntity reloaded = T.reload(T.<TankBlockEntity>be(h, BASE));
		T.check(reloaded.getTank().getFluid().isFluidStackIdentical(water(5432)), "recarregado: " + reloaded.getTank().getFluidAmount());
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueExplodidoGuardaLiquido(GameTestHelper h) {
		placeTank(h, BASE, water(3000));
		final Vec3 c = Vec3.atCenterOf(h.absolutePos(BASE.above()));
		h.getLevel().explode(null, c.x, c.y, c.z, 3, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
		h.assertBlockPresent(Blocks.AIR, BASE);
		final int total = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h).inflate(4)).stream().mapToInt(e -> TankBlockItem.readTank(e.getItem()).getAmount()).sum();
		T.equal(3000, total, "líquido no item da explosão");
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueColuna(GameTestHelper h) {
		for (int i = 0; i < 3; i++)
			placeTank(h, BASE.above(i), FluidStack.EMPTY);
		final var column = T.<TankBlockEntity>be(h, BASE).getColumn();
		final int amount = cap() * 2 + cap() / 2;
		T.equal(amount, column.fill(water(amount), FluidAction.SIMULATE), "simulação");
		T.equal(0, tank(h, BASE).getFluidAmount(), "simulação não enche");
		T.equal(amount, column.fill(water(amount), FluidAction.EXECUTE), "enche a coluna");
		T.equal(cap() / 2, column.fill(water(cap()), FluidAction.EXECUTE), "só o que cabe");
		int total = 0;
		for (int i = 0; i < 3; i++)
			total += tank(h, BASE.above(i)).getFluidAmount();
		T.equal(cap() * 3, total, "total");
		final int drained = T.<TankBlockEntity>be(h, BASE.above(2)).getColumn().drain(cap() * 2, FluidAction.EXECUTE).getAmount();
		int left = 0;
		for (int i = 0; i < 3; i++)
			left += tank(h, BASE.above(i)).getFluidAmount();
		T.equal(cap() * 3, left + drained, "nada se perde ao esvaziar");
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 300)
	public static void tanqueEscorreEEquilibra(GameTestHelper h) {
		final BlockPos[] all = { BASE, BASE.east(), BASE.north(), BASE.above() };
		placeTank(h, BASE, FluidStack.EMPTY);
		placeTank(h, BASE.east(), water(777));
		placeTank(h, BASE.north(), FluidStack.EMPTY);
		placeTank(h, BASE.above(), water(9001));
		placeTank(h, BASE.west(), new FluidStack(Fluids.LAVA, 1234));
		h.onEachTick(() -> {
			int total = 0;
			for (BlockPos pos : all)
				total += tank(h, pos).getFluidAmount();
			T.equal(9778, total, "total de água");
			T.equal(1234, tank(h, BASE.west()).getFluidAmount(), "lava");
		});
		h.runAfterDelay(250, () -> {
			T.equal(0, tank(h, BASE.above()).getFluidAmount(), "o de cima escorreu");
			for (BlockPos pos : new BlockPos[] { BASE, BASE.east(), BASE.north() })
				T.check(Math.abs(tank(h, pos).getFluidAmount() - 9778 / 3) < 50, "nível em " + pos + ": " + tank(h, pos).getFluidAmount());
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueAcimaDaCapacidade(GameTestHelper h) {
		// acontece quando a capacidade é reduzida na configuração
		final OBTank tank = placeTank(h, BASE, water(cap() + 3000));
		T.equal(0, tank.fill(water(500), FluidAction.EXECUTE), "não aceita mais");
		T.equal(cap() + 3000, tank.getFluidAmount(), "nem perde o excesso");
		T.equal(cap() + 3000, T.<TankBlockEntity>reload(T.<TankBlockEntity>be(h, BASE)).getTank().getFluidAmount(), "recarregado");
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueEmPilhaDeItens(GameTestHelper h) {
		final ItemStack stack = new ItemStack(MachineContent.TANK.get(), 3);
		final var handler = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(IllegalStateException::new);
		T.equal(999, handler.fill(water(1000), FluidAction.EXECUTE), "divide por igual");
		T.equal(333, TankBlockItem.readTank(stack).getAmount(), "por item");
		T.equal(999, handler.drain(2000, FluidAction.EXECUTE).getAmount(), "tira tudo");
		T.check(!stack.hasTag(), "vazio empilha com novo: " + stack.getTag());
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void tanqueDeXpEncheJogador(GameTestHelper h) {
		final OBTank tank = placeTank(h, BASE, xp(100));
		final ServerPlayer p = T.player(h, BASE.north(2));
		for (int i = 0; i < 40; i++) {
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			T.useOn(h, p, ItemStack.EMPTY, BASE, Direction.NORTH);
			T.equal(100, XpUtils.getPlayerXP(p) + xpIn(tank), "XP total");
		}
		T.equal(100, XpUtils.getPlayerXP(p), "XP no jogador");
		T.equal(0, tank.getFluidAmount(), "tanque vazio");
		T.leave(p);
		h.succeed();
	}

	@GameTest(template = T.EMPTY)
	public static void baldeDeXp(GameTestHelper h) {
		final OBTank tank = placeTank(h, BASE, FluidXpUtils.xpStack(2500));
		final ServerPlayer p = T.player(h, BASE.north(2));
		p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(h.absolutePos(BASE)));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
		p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		T.check(p.getMainHandItem().is(MachineContent.XP_BUCKET.get()), "balde de XP, veio " + p.getMainHandItem());
		T.equal(1500, tank.getFluidAmount(), "tirou um balde");
		T.useOn(h, p, p.getMainHandItem(), BASE, Direction.NORTH);
		T.check(p.getMainHandItem().is(Items.BUCKET), "balde vazio, veio " + p.getMainHandItem());
		T.equal(2500, tank.getFluidAmount(), "devolveu");
		T.leave(p);
		h.succeed();
	}

	// ---- experiência

	@GameTest(template = T.EMPTY)
	public static void conversoesDeXp(GameTestHelper h) {
		final FluidXpUtils.Converter c = FluidXpUtils.xpJuice();
		for (int xp = 0; xp < 3000; xp += 7)
			T.equal(xp, c.fluidToXp(c.xpToFluid(xp)), "ida e volta");
		for (int level = 0; level < 60; level++)
			T.equal(level, XpUtils.getLevelForExperience(XpUtils.getExperienceForLevel(level)), "nível");
		T.check(FluidXpUtils.isAccepted(FluidXpUtils.xpStack(1)), "xp é aceito");
		T.check(!FluidXpUtils.isAccepted(water(1)), "água não é");
		T.equal(30, FluidXpUtils.fluidToLevels(xp(XpUtils.getExperienceForLevel(30))).getAmount(), "níveis no medidor");
		h.succeed();
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void raloDeXp(GameTestHelper h) {
		final OBTank tank = placeTank(h, BASE, FluidStack.EMPTY);
		h.setBlock(BASE.above(), MachineContent.XP_DRAIN.get());
		final ServerPlayer p = T.player(h, BASE.above());
		XpUtils.addPlayerXP(p, 150);
		h.succeedWhen(() -> {
			T.equal(150, XpUtils.getPlayerXP(p) + xpIn(tank), "XP total");
			T.equal(0, XpUtils.getPlayerXP(p), "jogador esvaziado");
			T.leave(p);
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 100)
	public static void raloDeXpOrbesFundidos(GameTestHelper h) {
		final OBTank tank = placeTank(h, BASE, FluidStack.EMPTY);
		// cabe um orbe de 7 e nada mais
		tank.setFluid(FluidXpUtils.xpStack(cap() - xpToFluid(8)));
		h.setBlock(BASE.above(), MachineContent.XP_DRAIN.get());
		final ExperienceOrb orb = orb(h, new Vec3(4.5, 3.1, 4.5), 7);
		final var tag = new net.minecraft.nbt.CompoundTag();
		orb.addAdditionalSaveData(tag);
		tag.putInt("Count", 3);
		orb.readAdditionalSaveData(tag);
		h.runAfterDelay(20, () -> {
			T.equal(14, orbXp(h), "dois orbes esperam");
			T.equal(cap() - xpToFluid(1), tank.getFluidAmount(), "um entrou");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void chuveiroDeXp(GameTestHelper h) {
		floor(h);
		final OBTank tank = placeTank(h, BASE.above(2), xp(60));
		h.setBlock(BASE.above(2).south(), MachineContent.XP_SHOWER.get().defaultBlockState().setValue(OBBlock.Four.FACING, Direction.SOUTH));
		final XpShowerBlockEntity shower = T.be(h, BASE.above(2).south());
		h.runAfterDelay(20, () -> {
			T.equal(0, orbXp(h), "sem sinal não solta");
			h.setBlock(BASE.above(3).south(), Blocks.REDSTONE_BLOCK);
		});
		h.runAfterDelay(140, () -> {
			T.equal(60, orbXp(h) + xpIn(shower.getBuffer()) + xpIn(tank), "XP total");
			T.equal(60, orbXp(h), "tudo em orbes");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void engarrafadorDeXp(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.XP_BOTTLER.get());
		final XpBottlerBlockEntity be = T.be(h, BASE);
		be.inventory.setStackInSlot(XpBottlerBlockEntity.SLOT_INPUT, new ItemStack(Items.GLASS_BOTTLE, 2));
		T.equal(xpToFluid(8), be.getTank().fill(FluidXpUtils.xpStack(10000), FluidAction.EXECUTE), "cabe uma garrafa");
		h.runAfterDelay(100, () -> {
			T.equal(1, be.inventory.getStackInSlot(0).getCount(), "sobra uma garrafa de vidro");
			T.check(be.inventory.getStackInSlot(1).is(Items.EXPERIENCE_BOTTLE), "garrafa de XP");
			T.equal(1, be.inventory.getStackInSlot(1).getCount(), "só uma");
			T.equal(0, be.getTank().getFluidAmount(), "líquido gasto");
			be.inventory.setStackInSlot(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));
			be.getTank().setFluid(xp(8));
		});
		h.runAfterDelay(180, () -> {
			T.equal(1, be.inventory.getStackInSlot(0).getCount(), "saída cheia não gasta vidro");
			T.equal(8, xpIn(be.getTank()), "nem líquido");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 300)
	public static void engarrafadorAutomatico(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.XP_BOTTLER.get());
		final XpBottlerBlockEntity be = T.be(h, BASE);
		h.setBlock(BASE.west(), Blocks.CHEST);
		h.setBlock(BASE.east(), Blocks.CHEST);
		items(h, BASE.west()).insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 3), false);
		final OBTank source = placeTank(h, BASE.above(), xp(24));
		be.getSideConfig().set(XpBottlerBlockEntity.CHANNEL_INPUT, Direction.WEST, true);
		be.getSideConfig().set(XpBottlerBlockEntity.CHANNEL_OUTPUT, Direction.EAST, true);
		be.getSideConfig().set(XpBottlerBlockEntity.CHANNEL_XP, Direction.UP, true);
		for (int i = 0; i < 3; i++)
			be.getSideConfig().setAuto(i, true);
		h.succeedWhen(() -> {
			T.equal(3, count(items(h, BASE.east()), Items.EXPERIENCE_BOTTLE), "garrafas no baú");
			T.equal(0, count(items(h, BASE.west()), Items.GLASS_BOTTLE), "vidro gasto");
			T.equal(0, source.getFluidAmount() + be.getTank().getFluidAmount(), "XP gasto");
		});
	}

	// ---- funil a vácuo

	@GameTest(template = T.EMPTY, timeoutTicks = 300)
	public static void funilRecolheItensEXp(GameTestHelper h) {
		floor(h);
		h.setBlock(BASE, MachineContent.VACUUM_HOPPER.get());
		final VacuumHopperBlockEntity be = T.be(h, BASE);
		drop(h, new Vec3(2.5, 2.2, 4.5), new ItemStack(Items.DIAMOND, 40));
		drop(h, new Vec3(6.5, 2.2, 5.5), new ItemStack(Items.STICK, 13));
		orb(h, new Vec3(4.5, 2.2, 6.5), 17);
		h.succeedWhen(() -> {
			T.equal(40, count(be.inventory, Items.DIAMOND), "diamantes");
			T.equal(13, count(be.inventory, Items.STICK), "gravetos");
			T.equal(17, xpIn(be.getTank()), "XP");
			T.equal(0, T.dropped(h, Items.DIAMOND) + T.dropped(h, Items.STICK) + orbXp(h), "nada no chão");
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void funilCheioNaoPerdeNada(GameTestHelper h) {
		floor(h);
		h.setBlock(BASE, MachineContent.VACUUM_HOPPER.get());
		final VacuumHopperBlockEntity be = T.be(h, BASE);
		for (int i = 0; i < 9; i++)
			be.inventory.setStackInSlot(i, new ItemStack(Items.DIRT, 64));
		be.inventory.setStackInSlot(9, new ItemStack(Items.DIAMOND, 60));
		be.getTank().setFluid(FluidXpUtils.xpStack(be.getTank().getCapacity() - xpToFluid(10)));
		final int before = xpIn(be.getTank());
		drop(h, new Vec3(3.5, 2.2, 4.5), new ItemStack(Items.DIAMOND, 40));
		orb(h, new Vec3(5.6, 2.2, 4.5), 17);
		h.runAfterDelay(120, () -> {
			T.equal(64, count(be.inventory, Items.DIAMOND), "completou a pilha");
			T.equal(36, T.dropped(h, Items.DIAMOND), "o resto ficou no chão");
			T.equal(17, xpIn(be.getTank()) - before + orbXp(h), "XP conservado");
			T.equal(10, xpIn(be.getTank()) - before, "encheu até o limite");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void funilEntregaNosLados(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.VACUUM_HOPPER.get());
		final VacuumHopperBlockEntity be = T.be(h, BASE);
		h.setBlock(BASE.east(), Blocks.CHEST);
		final OBTank out = placeTank(h, BASE.below(), FluidStack.EMPTY);
		be.inventory.setStackInSlot(3, new ItemStack(Items.DIAMOND, 40));
		be.getTank().setFluid(xp(20));
		T.check(!be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.EAST).filter(i -> !i.extractItem(3, 1, true).isEmpty()).isPresent(), "lado fechado não deixa tirar");
		be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_ITEMS, Direction.EAST, true);
		be.getSideConfig().set(VacuumHopperBlockEntity.CHANNEL_XP, Direction.DOWN, true);
		h.succeedWhen(() -> {
			T.equal(40, count(items(h, BASE.east()), Items.DIAMOND), "itens no baú");
			T.equal(20, xpIn(out), "XP no tanque");
			T.equal(0, be.getTank().getFluidAmount(), "funil vazio");
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 100)
	public static void funilDesligado(GameTestHelper h) {
		floor(h);
		h.setBlock(BASE, MachineContent.VACUUM_HOPPER.get());
		final VacuumHopperBlockEntity be = T.be(h, BASE);
		final ServerPlayer p = T.player(h, new BlockPos(0, 2, 0));
		p.setShiftKeyDown(true);
		T.useOn(h, p, ItemStack.EMPTY, BASE, Direction.NORTH);
		T.check(be.isVacuumDisabled(), "desligou");
		T.check(T.<VacuumHopperBlockEntity>reload(be).isVacuumDisabled(), "continua desligado ao recarregar");
		T.leave(p);
		drop(h, new Vec3(3, 2.2, 6), new ItemStack(Items.DIAMOND, 5));
		h.runAfterDelay(60, () -> {
			T.equal(5, T.dropped(h, Items.DIAMOND), "não puxou");
			h.succeed();
		});
	}

	// ---- quebrador, colocador e soltador

	private static void breaker(GameTestHelper h, Direction dir) {
		h.setBlock(BASE, facing(MachineContent.BLOCK_BREAKER.get(), dir));
	}

	@GameTest(template = T.EMPTY)
	public static void quebradorGuardaAtras(GameTestHelper h) {
		breaker(h, Direction.NORTH);
		h.setBlock(BASE.north(), Blocks.STONE);
		h.setBlock(BASE.south(), Blocks.CHEST);
		pulse(h, BASE.above());
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.AIR, BASE.north());
			T.equal(1, count(items(h, BASE.south()), Items.COBBLESTONE), "pedregulho no baú");
			T.equal(0, T.dropped(h, Items.COBBLESTONE), "nada no chão");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void quebradorComBauCheio(GameTestHelper h) {
		breaker(h, Direction.UP);
		h.setBlock(BASE.above(), Blocks.CHEST);
		items(h, BASE.above()).insertItem(0, new ItemStack(Items.DIAMOND, 50), false);
		items(h, BASE.above()).insertItem(5, new ItemStack(Items.STICK, 7), false);
		fillChest(h, BASE.below(), Items.DIRT);
		items(h, BASE.below()).extractItem(0, 64, false);
		items(h, BASE.below()).insertItem(0, new ItemStack(Items.DIAMOND, 30), false);
		pulse(h, BASE.east());
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.AIR, BASE.above());
			final IItemHandler below = items(h, BASE.below());
			T.equal(80, count(below, Items.DIAMOND) + T.dropped(h, Items.DIAMOND), "diamantes");
			T.equal(7, count(below, Items.STICK) + T.dropped(h, Items.STICK), "gravetos");
			T.equal(1, count(below, Items.CHEST) + T.dropped(h, Items.CHEST), "o baú");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void quebradorRespeitaIndestrutiveis(GameTestHelper h) {
		breaker(h, Direction.UP);
		h.setBlock(BASE.above(), Blocks.BEDROCK);
		h.setBlock(BASE.east(), Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(6, () -> {
			h.assertBlockPresent(Blocks.BEDROCK, BASE.above());
			h.setBlock(BASE.above(), Blocks.AIR);
			placeTank(h, BASE.above(), water(4321));
		});
		h.runAfterDelay(12, () -> {
			h.assertBlockPresent(Blocks.AIR, BASE.above());
			final int total = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h)).stream().mapToInt(e -> TankBlockItem.readTank(e.getItem()).getAmount()).sum();
			T.equal(4321, total, "tanque quebrado guarda o líquido");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void colocadorColocaUm(GameTestHelper h) {
		h.setBlock(BASE, facing(MachineContent.BLOCK_PLACER.get(), Direction.EAST));
		final BlockPlacerBlockEntity be = T.be(h, BASE);
		be.inventory.setStackInSlot(4, new ItemStack(Items.COBBLESTONE, 10));
		pulse(h, BASE.above());
		h.runAfterDelay(8, () -> {
			h.assertBlockPresent(Blocks.COBBLESTONE, BASE.east());
			T.equal(9, count(be.inventory, Items.COBBLESTONE), "gastou um");
			pulse(h, BASE.above());
		});
		h.runAfterDelay(16, () -> {
			T.equal(9, count(be.inventory, Items.COBBLESTONE), "ocupado não gasta");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void colocadorDevolveRecipiente(GameTestHelper h) {
		h.setBlock(BASE, facing(MachineContent.BLOCK_PLACER.get(), Direction.EAST));
		final BlockPlacerBlockEntity be = T.be(h, BASE);
		for (int i = 1; i < 9; i++)
			be.inventory.setStackInSlot(i, new ItemStack(Items.DIRT, 64));
		final ItemStack tank = new ItemStack(MachineContent.TANK.get(), 2);
		TankBlockItem.saveTank(tank, water(2000));
		be.inventory.setStackInSlot(0, tank);
		pulse(h, BASE.above());
		h.runAfterDelay(8, () -> {
			T.equal(2000, tank(h, BASE.east()).getFluidAmount(), "tanque colocado com líquido");
			T.equal(2000, TankBlockItem.readTank(be.inventory.getStackInSlot(0)).getAmount(), "o que sobrou também");
			T.equal(1, be.inventory.getStackInSlot(0).getCount(), "um gasto");
			T.equal(8 * 64, count(be.inventory, Items.DIRT) + T.dropped(h, Items.DIRT), "terra intacta");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY)
	public static void soltadorPorPulso(GameTestHelper h) {
		// a saída é o lado oposto ao estado
		h.setBlock(BASE, facing(MachineContent.ITEM_DROPPER.get(), Direction.WEST));
		final ItemDropperBlockEntity be = T.be(h, BASE);
		be.inventory.setStackInSlot(2, new ItemStack(Items.DIAMOND, 5));
		be.setItemSpeed(1);
		h.setBlock(BASE.above(), Blocks.REDSTONE_BLOCK);
		h.runAfterDelay(1, () -> {
			final var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h).inflate(4));
			T.equal(1, drops.size(), "um item");
			T.check(drops.get(0).getDeltaMovement().x > 0.8, "vai para leste: " + drops.get(0).getDeltaMovement());
			drops.get(0).setDeltaMovement(Vec3.ZERO);
		});
		h.runAfterDelay(10, () -> {
			T.equal(4, count(be.inventory, Items.DIAMOND), "um por pulso");
			h.setBlock(BASE.above(), Blocks.AIR);
			h.setBlock(BASE.above(), Blocks.REDSTONE_BLOCK);
			T.equal(3, count(be.inventory, Items.DIAMOND), "segundo pulso");
			final ItemDropperBlockEntity again = T.reload(be);
			T.equal(1.0, again.getItemSpeed(), "velocidade salva");
			T.equal(3, count(again.inventory, Items.DIAMOND), "itens salvos");
			h.succeed();
		});
	}

	// ---- bigorna e mesa automáticas

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void bigornaConserta(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.AUTO_ANVIL.get());
		final AutoAnvilBlockEntity be = T.be(h, BASE);
		final ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		pick.setDamageValue(100);
		be.inventory.setStackInSlot(AutoAnvilBlockEntity.SLOT_TOOL, pick);
		be.inventory.setStackInSlot(AutoAnvilBlockEntity.SLOT_MODIFIER, new ItemStack(Items.IRON_INGOT, 10));
		h.runAfterDelay(60, () -> {
			T.equal(100, be.inventory.getStackInSlot(0).getDamageValue(), "sem XP não mexe");
			T.equal(10, be.inventory.getStackInSlot(1).getCount(), "nem gasta");
			be.getTank().setFluid(xp(100));
		});
		h.runAfterDelay(120, () -> {
			final ItemStack out = be.inventory.getStackInSlot(AutoAnvilBlockEntity.SLOT_OUTPUT);
			// 250 de durabilidade: 62 por lingote, dois lingotes para 100
			T.check(out.is(Items.IRON_PICKAXE), "saída: " + out);
			T.equal(0, out.getDamageValue(), "consertada");
			T.equal(8, be.inventory.getStackInSlot(1).getCount(), "dois lingotes");
			T.check(be.inventory.getStackInSlot(0).isEmpty(), "entrada vazia");
			T.equal(100 - XpUtils.getExperienceForLevel(2), xpIn(be.getTank()), "custo de dois níveis");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void bigornaAplicaLivro(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.AUTO_ANVIL.get());
		final AutoAnvilBlockEntity be = T.be(h, BASE);
		be.getTank().setFluid(xp(500));
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND_PICKAXE));
		be.inventory.setStackInSlot(1, EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.BLOCK_EFFICIENCY, 4)));
		be.inventory.setStackInSlot(2, new ItemStack(Items.DIRT));
		h.runAfterDelay(60, () -> {
			T.check(be.inventory.getStackInSlot(0).is(Items.DIAMOND_PICKAXE), "saída ocupada espera");
			T.equal(500, xpIn(be.getTank()), "sem gastar XP");
			be.inventory.setStackInSlot(2, ItemStack.EMPTY);
		});
		h.runAfterDelay(120, () -> {
			T.equal(4, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY, be.inventory.getStackInSlot(2)), "eficiência");
			T.check(be.inventory.getStackInSlot(0).isEmpty() && be.inventory.getStackInSlot(1).isEmpty(), "entradas gastas");
			T.equal(500 - XpUtils.getExperienceForLevel(4), xpIn(be.getTank()), "custo de quatro níveis");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void mesaEncanta(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.AUTO_ENCHANTMENT_TABLE.get());
		for (BlockPos shelf : EnchantmentTableBlock.BOOKSHELF_OFFSETS)
			h.setBlock(BASE.offset(shelf), Blocks.BOOKSHELF);
		final AutoEnchantmentTableBlockEntity be = T.be(h, BASE);
		be.setPowerLimit(30);
		be.setSelectedLevel(2);
		final int start = XpUtils.getExperienceForLevel(30);
		be.inventory.insertItem(0, new ItemStack(Items.DIAMOND_SWORD), false);
		be.inventory.setStackInSlot(2, new ItemStack(Items.LAPIS_LAZULI, 2));
		be.getTank().setFluid(xp(start));
		h.runAfterDelay(30, () -> {
			T.check(be.getAvailablePower() >= 15, "força das estantes: " + be.getAvailablePower());
			T.check(!be.inventory.getStackInSlot(0).isEnchanted() && be.inventory.getStackInSlot(1).isEmpty(), "dois lápis não bastam");
			T.equal(start, xpIn(be.getTank()), "XP intacto");
			be.inventory.setStackInSlot(2, new ItemStack(Items.LAPIS_LAZULI, 5));
		});
		h.runAfterDelay(100, () -> {
			final ItemStack out = be.inventory.getStackInSlot(1);
			T.check(out.is(Items.DIAMOND_SWORD) && out.isEnchanted(), "saída: " + out + " " + out.getTag());
			T.check(be.inventory.getStackInSlot(0).isEmpty(), "entrada gasta");
			T.equal(2, be.inventory.getStackInSlot(2).getCount(), "três lápis");
			final int spent = start - xpIn(be.getTank());
			T.check(spent > 0 && spent <= start - XpUtils.getExperienceForLevel(27), "custo de três níveis: " + spent);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void mesaEncantaLivro(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.AUTO_ENCHANTMENT_TABLE.get());
		for (BlockPos shelf : EnchantmentTableBlock.BOOKSHELF_OFFSETS)
			h.setBlock(BASE.offset(shelf), Blocks.BOOKSHELF);
		final AutoEnchantmentTableBlockEntity be = T.be(h, BASE);
		be.setPowerLimit(30);
		be.setSelectedLevel(1);
		be.inventory.setStackInSlot(2, new ItemStack(Items.LAPIS_LAZULI, 5));
		be.getTank().setFluid(FluidXpUtils.xpStack(be.getTank().getCapacity()));
		final ItemStack rest = be.inventory.insertItem(0, new ItemStack(Items.BOOK, 5), false);
		T.equal(4, rest.getCount(), "um livro por vez");
		h.runAfterDelay(100, () -> {
			T.check(be.inventory.getStackInSlot(1).is(Items.ENCHANTED_BOOK), "saída: " + be.inventory.getStackInSlot(1));
			T.check(!EnchantedBookItem.getEnchantments(be.inventory.getStackInSlot(1)).isEmpty(), "com encantamento");
			T.equal(3, be.inventory.getStackInSlot(2).getCount(), "dois lápis");
			h.succeed();
		});
	}

	// ---- quebrar a máquina devolve o conteúdo

	@GameTest(template = T.EMPTY)
	public static void maquinasQuebradasSoltamInventario(GameTestHelper h) {
		final Block[] blocks = { MachineContent.XP_BOTTLER.get(), MachineContent.VACUUM_HOPPER.get(), MachineContent.AUTO_ANVIL.get(), MachineContent.AUTO_ENCHANTMENT_TABLE.get(),
				MachineContent.BLOCK_PLACER.get(), MachineContent.ITEM_DROPPER.get(), MachineContent.SPRINKLER.get() };
		floor(h);
		final ServerPlayer p = T.player(h, new BlockPos(0, 2, 0));
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		int expected = 0;
		for (Block block : blocks) {
			h.setBlock(BASE, block);
			final var be = T.be(h, BASE);
			final OBInventory inv = be instanceof SidedMachineBlockEntity m? m.inventory : ((InventoryBlockEntity)be).inventory;
			for (int i = 0; i < inv.getSlots(); i++)
				inv.setStackInSlot(i, new ItemStack(Items.EMERALD, 11));
			expected += 11 * inv.getSlots();
			p.gameMode.destroyBlock(h.absolutePos(BASE));
			T.equal(expected, T.dropped(h, Items.EMERALD), "esmeraldas depois de " + block);
			T.equal(1, T.dropped(h, block.asItem()), "o próprio bloco " + block);
		}
		T.leave(p);
		h.succeed();
	}

	// ---- armadilha, alvo, irrigador, ventilador, canhão e cura

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void armadilhaPrende(GameTestHelper h) {
		floor(h);
		h.setBlock(BASE, MachineContent.BEAR_TRAP.get());
		final BearTrapBlockEntity be = T.be(h, BASE);
		final Pig[] pig = new Pig[1];
		h.runAfterDelay(30, () -> {
			T.check(!be.isShut(), "abre sozinha sem presa");
			pig[0] = h.spawn(EntityType.PIG, new Vec3(4.7, 2, 4.6));
		});
		h.runAfterDelay(80, () -> {
			T.check(be.isShut(), "fechou");
			T.check(pig[0].position().distanceTo(Vec3.atBottomCenterOf(h.absolutePos(BASE))) < 0.3, "presa no centro: " + h.relativePos(pig[0].blockPosition()));
			T.check(be.getComparatorLevel() > 0, "comparador");
			T.check(T.<BearTrapBlockEntity>reload(be).isShut(), "salva fechada");
			h.setBlock(BASE.east(), Blocks.REDSTONE_BLOCK);
			T.check(!be.isShut(), "redstone abre");
		});
		h.runAfterDelay(120, () -> {
			T.check(!be.isShut(), "travada aberta enquanto houver sinal");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 200)
	public static void alvoEmiteSinal(GameTestHelper h) {
		floor(h);
		final BlockPos lamp = BASE.east();
		h.setBlock(BASE, MachineContent.TARGET.get().defaultBlockState().setValue(OBBlock.Four.FACING, Direction.NORTH));
		h.setBlock(BASE.west(), Blocks.REDSTONE_BLOCK);
		h.setBlock(lamp, Blocks.REDSTONE_LAMP);
		final TargetBlockEntity be = T.be(h, BASE);
		final Arrow[] arrow = new Arrow[1];
		h.runAfterDelay(5, () -> {
			T.check(h.getBlockState(BASE).getValue(TargetBlock.POWERED), "levantou");
			final Vec3 from = h.absoluteVec(new Vec3(4.5, 2.6, 1.5));
			arrow[0] = new Arrow(h.getLevel(), from.x, from.y, from.z);
			arrow[0].pickup = AbstractArrow.Pickup.ALLOWED;
			arrow[0].shoot(0, 0, 1, 2, 0);
			h.getLevel().addFreshEntity(arrow[0]);
		});
		final int[] best = { 0 };
		h.onEachTick(() -> best[0] = Math.max(best[0], be.getRedstoneStrength()));
		h.runAfterDelay(40, () -> {
			T.check(best[0] >= 10, "sinal perto do centro: " + best[0]);
			T.equal(0, be.getRedstoneStrength(), "o sinal passa");
			h.setBlock(BASE.west(), Blocks.AIR);
			T.check(!h.getBlockState(BASE).getValue(TargetBlock.POWERED), "baixou");
			T.check(arrow[0].isRemoved(), "flecha solta");
			T.equal(1, T.dropped(h, Items.ARROW), "flecha virou item");
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 400, batch = "irrigador")
	public static void irrigadorAdubaERega(GameTestHelper h) {
		floor(h);
		for (int x = 0; x < 9; x++)
			for (int z = 0; z < 9; z++) {
				if (x == 4 && z == 4) continue;
				h.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND);
			}
		// a luz do céu fica incompleta no mundo de testes, e trigo no escuro cai
		for (int x = 1; x < 9; x += 3)
			for (int z = 1; z < 9; z += 3)
				h.setBlock(new BlockPos(x, 5, z), Blocks.GLOWSTONE);
		h.runAfterDelay(40, () -> {
			for (int x = 0; x < 9; x++)
				for (int z = 0; z < 9; z++)
					if (x != 4 || z != 4) h.setBlock(new BlockPos(x, 2, z), Blocks.WHEAT);
		});
		final int chance = Config.sprinklerBonemealFertizizeChance;
		Config.sprinklerBonemealFertizizeChance = 4;
		final OBTank source = placeTank(h, BASE.below(), water(1000));
		h.setBlock(BASE, MachineContent.SPRINKLER.get());
		final SprinklerBlockEntity be = T.be(h, BASE);
		be.inventory.setStackInSlot(0, new ItemStack(Items.BONE_MEAL, 64));
		h.runAfterDelay(20, () -> T.check(be.isEnabled(), "ligado com água"));
		h.succeedWhen(() -> {
			T.check(source.getFluidAmount() < 1000, "gasta água");
			T.check(be.inventory.getStackInSlot(0).getCount() < 64, "gasta farinha");
			int grown = 0;
			for (int x = 0; x < 9; x++)
				for (int z = 0; z < 9; z++) {
					final BlockState s = h.getBlockState(new BlockPos(x, 2, z));
					if (s.is(Blocks.WHEAT) && s.getValue(CropBlock.AGE) > 1) grown++;
				}
			T.check(grown > 15, "plantas crescendo: " + grown);
			T.check(net.minecraftforge.common.FarmlandWaterManager.hasBlockWaterTicket(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))), "terra regada");
			Config.sprinklerBonemealFertizizeChance = chance;
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 100, batch = "ventilador")
	public static void ventiladorEmpurra(GameTestHelper h) {
		floor(h);
		h.setBlock(BASE, MachineContent.FAN.get());
		final FanBlockEntity be = T.be(h, BASE);
		// ângulo 0: sopra para o norte, de frente para quem o colocou olhando para o sul
		final ItemEntity ahead = drop(h, new Vec3(4.5, 2.3, 2.5), new ItemStack(Items.FEATHER));
		final ItemEntity behind = drop(h, new Vec3(4.5, 2.3, 7.5), new ItemStack(Items.FEATHER));
		h.runAfterDelay(10, () -> {
			T.equal(0.0, Math.floor(ahead.getDeltaMovement().horizontalDistance() * 1000), "parado sem sinal");
			h.setBlock(BASE.east(), Blocks.REDSTONE_BLOCK);
			T.equal(15, be.getPower(), "sinal");
		});
		h.runAfterDelay(40, () -> {
			T.check(ahead.getZ() < h.absoluteVec(new Vec3(0, 0, 2)).z, "empurrou para o norte: " + ahead.position());
			T.check(Math.abs(behind.getZ() - h.absoluteVec(new Vec3(0, 0, 7.5)).z) < 0.2, "atrás não: " + behind.position());
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 400)
	public static void canhaoAcertaOAlvo(GameTestHelper h) {
		floor(h);
		final BlockPos from = new BlockPos(1, 2, 1);
		final BlockPos target = new BlockPos(7, 1, 6);
		h.setBlock(from, MachineContent.CANNON.get());
		h.setBlock(from.west(), Blocks.CHEST);
		items(h, from.west()).insertItem(3, new ItemStack(Items.DIAMOND, 23), false);
		final ServerPlayer p = T.player(h, new BlockPos(3, 2, 3));
		p.setShiftKeyDown(true);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachineContent.POINTER.get()));
		final Consumer<Vec3> pointAt = v -> {
			final Vec3 dir = h.absoluteVec(v).subtract(p.position().add(0, 1.62, 0));
			p.setYRot((float)Math.toDegrees(Math.atan2(-dir.x, dir.z)));
			p.setYHeadRot(p.getYRot());
			p.setXRot((float)-Math.toDegrees(Math.atan2(dir.y, dir.horizontalDistance())));
			p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		};
		pointAt.accept(new Vec3(1.45, 2.4, 1.5));
		T.check(p.getMainHandItem().hasTag(), "canhão escolhido");
		pointAt.accept(new Vec3(7.5, 2, 6.5));
		T.leave(p);
		// a força vai se ajustando aos poucos, como no original
		h.runAfterDelay(200, () -> h.setBlock(from.north(), Blocks.REDSTONE_BLOCK));
		final double[] closest = { 99 };
		final Vec3 goal = Vec3.atBottomCenterOf(h.absolutePos(target)).add(0, 1, 0);
		h.onEachTick(() -> {
			for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h).inflate(4, 20, 4)))
				if (e instanceof ItemProjectileEntity) closest[0] = Math.min(closest[0], e.position().distanceTo(goal));
		});
		h.runAfterDelay(300, () -> {
			T.equal(0, count(items(h, from.west()), Items.DIAMOND), "tirou do baú");
			final int total = h.getLevel().getEntitiesOfClass(ItemEntity.class, T.area(h).inflate(8, 20, 8), e -> e.getItem().is(Items.DIAMOND)).stream().mapToInt(e -> e.getItem().getCount()).sum();
			T.equal(23, total, "todos os diamantes no mundo");
			T.check(closest[0] < 0.8, "distância do alvo: " + closest[0]);
			h.succeed();
		});
	}

	@GameTest(template = T.EMPTY, timeoutTicks = 100)
	public static void curaJogador(GameTestHelper h) {
		h.setBlock(BASE, MachineContent.HEAL.get());
		final ServerPlayer p = T.player(h, BASE.above());
		p.setHealth(4);
		p.getFoodData().setFoodLevel(5);
		h.onEachTick(p::doTick);
		h.succeedWhen(() -> {
			T.check(p.getHealth() > 4, "vida: " + p.getHealth());
			T.check(p.getFoodData().getFoodLevel() > 5, "comida: " + p.getFoodData().getFoodLevel());
			T.leave(p);
		});
	}

	@GameTest(template = T.EMPTY)
	public static void blocosDeChaoCaemSemApoio(GameTestHelper h) {
		floor(h);
		final Block[] blocks = { MachineContent.CANNON.get(), MachineContent.TARGET.get(), MachineContent.BEAR_TRAP.get(), MachineContent.SPRINKLER.get() };
		for (Block block : blocks) {
			h.setBlock(BASE.below(), Blocks.STONE);
			h.setBlock(BASE, block);
			h.setBlock(BASE.below(), Blocks.AIR);
			h.assertBlockPresent(Blocks.AIR, BASE);
			T.equal(1, T.dropped(h, block.asItem()), "caiu " + block);
		}
		h.succeed();
	}
}
