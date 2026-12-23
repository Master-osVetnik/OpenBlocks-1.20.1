package openblocks.machine;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.registries.ForgeRegistries;

public class TankBlockItem extends BlockItem {
	public static final String TANK_TAG = "tank";

	public TankBlockItem(Block block) {
		super(block, new Properties());
	}

	public static FluidStack readTank(ItemStack stack) {
		final CompoundTag tag = stack.getTagElement(TANK_TAG);
		return tag == null? FluidStack.EMPTY : FluidStack.loadFluidStackFromNBT(tag);
	}

	/** Conteúdo de um item da pilha. */
	public static void saveTank(ItemStack stack, FluidStack fluid) {
		if (fluid.isEmpty()) stack.removeTagKey(TANK_TAG);
		else stack.addTagElement(TANK_TAG, fluid.writeToNBT(new CompoundTag()));
	}

	@Override
	public Component getName(ItemStack stack) {
		final FluidStack fluid = readTank(stack);
		return fluid.isEmpty()? super.getName(stack) : Component.translatable("block.openblocks.tank.filled", fluid.getDisplayName());
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		final FluidStack fluid = readTank(stack);
		if (!fluid.isEmpty()) {
			final float percent = Math.max(100f * fluid.getAmount() / TankBlockEntity.getTankCapacity(), 1);
			tooltip.add(Component.literal(fluid.getAmount() + " mB (" + Math.round(percent) + "%)"));
			if (flag.isAdvanced()) tooltip.add(Component.literal(String.valueOf(ForgeRegistries.FLUIDS.getKey(fluid.getFluid()))).withStyle(ChatFormatting.DARK_GRAY));
		}
		super.appendHoverText(stack, level, tooltip, flag);
	}

	/** Tanque cheio do líquido, ou EMPTY se não for um líquido de tanque. */
	public static ItemStack filled(Fluid fluid) {
		if (!fluid.isSource(fluid.defaultFluidState())) return ItemStack.EMPTY;
		final ItemStack result = new ItemStack(MachineContent.TANK.get());
		saveTank(result, new FluidStack(fluid, TankBlockEntity.getTankCapacity()));
		return result;
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		openblocks.machine.client.MachineItemRenderer.register(consumer);
	}

	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
		return new Handler(stack);
	}

	/** A pilha inteira se comporta como um tanque só, dividido por igual entre os itens. */
	private static class Handler implements IFluidHandlerItem, ICapabilityProvider {
		private final ItemStack container;
		private final LazyOptional<IFluidHandlerItem> cap = LazyOptional.of(() -> this);

		Handler(ItemStack container) {
			this.container = container;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
			return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(capability, cap);
		}

		private FluidTank tank() {
			final FluidTank tank = new FluidTank(TankBlockEntity.getTankCapacity());
			tank.setFluid(readTank(container));
			return tank;
		}

		@Override
		public ItemStack getContainer() {
			return container;
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int i) {
			final FluidStack fluid = readTank(container);
			return fluid.isEmpty()? FluidStack.EMPTY : new FluidStack(fluid, fluid.getAmount() * container.getCount());
		}

		@Override
		public int getTankCapacity(int i) {
			return TankBlockEntity.getTankCapacity() * container.getCount();
		}

		@Override
		public boolean isFluidValid(int i, FluidStack stack) {
			return true;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			final int count = container.getCount();
			if (resource.isEmpty() || count == 0) return 0;
			final int perTank = resource.getAmount() / count;
			if (perTank == 0) return 0;
			final FluidTank tank = tank();
			if (tank.getSpace() <= 0) return 0;
			final int filled = tank.fill(new FluidStack(resource, perTank), action);
			if (action.execute()) saveTank(container, tank.getFluid());
			return filled * count;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty() || !resource.isFluidEqual(readTank(container))) return FluidStack.EMPTY;
			return drain(resource.getAmount(), action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			final int count = container.getCount();
			if (maxDrain <= 0 || count == 0) return FluidStack.EMPTY;
			final int perTank = maxDrain / count;
			if (perTank == 0) return FluidStack.EMPTY;
			final FluidTank tank = tank();
			final FluidStack drained = tank.drain(perTank, action);
			if (drained.isEmpty()) return FluidStack.EMPTY;
			if (action.execute()) saveTank(container, tank.getFluid());
			return new FluidStack(drained, drained.getAmount() * count);
		}
	}
}
