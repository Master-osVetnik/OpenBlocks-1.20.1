package openblocks.machine;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Balde de experiência: só guarda o líquido, não pode ser despejado no mundo. */
public class XpBucketItem extends Item {
	public XpBucketItem() {
		super(new Properties().stacksTo(1).craftRemainder(Items.BUCKET));
	}

	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
		return new Handler(stack);
	}

	private static class Handler implements IFluidHandlerItem, ICapabilityProvider {
		private static final int VOLUME = FluidType.BUCKET_VOLUME;

		private final ItemStack filled;
		private boolean isFilled = true;
		private final LazyOptional<IFluidHandlerItem> cap = LazyOptional.of(() -> this);

		Handler(ItemStack filled) {
			this.filled = filled;
		}

		private static FluidStack contents() {
			return FluidXpUtils.xpStack(VOLUME);
		}

		private boolean isSingle() {
			return !isFilled || filled.getCount() == 1;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
			return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(capability, cap);
		}

		@Override
		public ItemStack getContainer() {
			return isFilled? filled : new ItemStack(Items.BUCKET);
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return isFilled? contents() : FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int tank) {
			return VOLUME;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return stack.isFluidEqual(contents());
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (isFilled || !isFluidValid(0, resource) || resource.getAmount() < VOLUME) return 0;
			if (action.execute()) isFilled = true;
			return VOLUME;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return isFluidValid(0, resource)? drain(resource.getAmount(), action) : FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			if (!isFilled || maxDrain < VOLUME || !isSingle()) return FluidStack.EMPTY;
			if (action.execute()) isFilled = false;
			return contents();
		}
	}
}
