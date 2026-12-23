package openblocks.machine;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.ItemHandlerHelper;
import openblocks.core.ItemMover;
import openblocks.core.XpUtils;

/** Atrai e guarda itens e experiência em volta. */
public class VacuumHopperBlockEntity extends SidedMachineBlockEntity {
	public static final int CHANNEL_ITEMS = 0;
	public static final int CHANNEL_XP = 1;

	private boolean vacuumDisabled;

	public VacuumHopperBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.VACUUM_HOPPER_BE.get(), pos, state, "openblocks.gui.vacuumhopper", 10, FluidXpUtils.xpJuice().xpToFluid(XpUtils.getExperienceForLevel(5)), f -> f.isFluidEqual(FluidXpUtils.xpStack(1)), 2, CHANNEL_XP, true);
		for (int i = 0; i < inventory.getSlots(); i++)
			sidedItems.slot(i, CHANNEL_ITEMS, false, true);
	}

	public boolean isVacuumDisabled() {
		return vacuumDisabled;
	}

	private boolean isInteresting(Entity entity) {
		if (entity.isRemoved()) return false;
		if (entity instanceof ItemProjectileEntity) return entity.getDeltaMovement().y < 0.01;
		if (entity instanceof ItemEntity item) {
			final ItemStack stack = item.getItem();
			return !stack.isEmpty() && ItemHandlerHelper.insertItem(inventory, stack, true).getCount() < stack.getCount();
		}
		return entity instanceof ExperienceOrb && FluidXpUtils.xpJuice().fluidToXp(tank.getSpace()) > 0;
	}

	@Override
	public void tick() {
		if (!vacuumDisabled) {
			if (level.isClientSide) level.addParticle(ParticleTypes.PORTAL, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
					level.random.nextDouble() - 0.5, level.random.nextDouble() - 1, level.random.nextDouble() - 0.5);
			for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(worldPosition).inflate(3), this::isInteresting))
				attract(entity);
			if (!level.isClientSide && level.getGameTime() % 10 == 0) {
				final Set<Direction> xpSides = sides.sides(CHANNEL_XP);
				if (!xpSides.isEmpty()) tank.distributeToSides(50, level, worldPosition, xpSides);
				outputItems();
			}
		}
		if (!level.isClientSide) syncIfDirty();
	}

	private void attract(Entity entity) {
		final double dx = worldPosition.getX() + 0.5 - entity.getX();
		final double dy = worldPosition.getY() + 0.5 - entity.getY();
		final double dz = worldPosition.getZ() + 0.5 - entity.getZ();
		final double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (distance < 1.1) {
			collect(entity);
			return;
		}
		double force = 1 - distance / 15;
		if (force <= 0) return;
		force *= force;
		entity.setDeltaMovement(entity.getDeltaMovement().add(dx / distance * force * 0.05, dy / distance * force * 0.2, dz / distance * force * 0.05));
	}

	private void outputItems() {
		final Set<Direction> itemSides = sides.sides(CHANNEL_ITEMS);
		if (itemSides.isEmpty()) return;
		final ItemMover mover = new ItemMover(level, worldPosition).breakAfterFirstTry().randomizeSides().setSides(itemSides);
		for (int i = 0; i < inventory.getSlots(); i++)
			if (!inventory.getStackInSlot(i).isEmpty() && mover.pushFromSlot(inventory, i) > 0) return;
	}

	/** Recolhe o item ou orbe encostado no funil; o que não couber continua no mundo. */
	void collect(Entity entity) {
		if (level.isClientSide || entity.isRemoved()) return;
		if (entity instanceof ItemEntity item) {
			final ItemStack stack = item.getItem();
			final ItemStack leftover = ItemHandlerHelper.insertItem(inventory, stack.copy(), false);
			if (leftover.isEmpty()) item.discard();
			else if (leftover.getCount() != stack.getCount()) item.setItem(leftover);
		} else if (entity instanceof ExperienceOrb orb) {
			final FluidXpUtils.Converter converter = FluidXpUtils.xpJuice();
			final int taken = XpOrbs.take(orb, converter.fluidToXp(tank.getSpace()));
			if (taken > 0) tank.fill(FluidXpUtils.xpStack(converter.xpToFluid(taken)), FluidAction.EXECUTE);
		}
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
		if (!level.isClientSide) {
			vacuumDisabled = !vacuumDisabled;
			sync();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void saveState(CompoundTag tag) {
		super.saveState(tag);
		tag.putBoolean("Disabled", vacuumDisabled);
	}

	@Override
	protected void loadState(CompoundTag tag) {
		super.loadState(tag);
		vacuumDisabled = tag.getBoolean("Disabled");
	}

	@Override
	protected void readSync(CompoundTag tag) {
		final CompoundTag before = sides.save();
		super.readSync(tag);
		if (!before.equals(sides.save())) refreshModel();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new MachineMenus.VacuumHopper(id, inv, this);
	}
}
