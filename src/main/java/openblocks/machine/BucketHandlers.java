package openblocks.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.Config;
import openblocks.OpenBlocks;

/** Encher baldes vazios clicando em blocos com líquido. */
final class BucketHandlers {
	private BucketHandlers() {}

	private record Bucket(FluidStack fluid, ItemStack filled) {}

	private static List<Bucket> customBuckets;

	static void reset() {
		customBuckets = null;
	}

	private static List<Bucket> customBuckets() {
		if (customBuckets == null) {
			final List<Bucket> result = new ArrayList<>();
			for (String name : Config.bucketItems) {
				final ResourceLocation id = ResourceLocation.tryParse(name);
				if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
					OpenBlocks.LOG.warn("Balde não encontrado: {}", name);
					continue;
				}
				final ItemStack filled = new ItemStack(BuiltInRegistries.ITEM.get(id));
				FluidUtil.getFluidContained(filled).ifPresentOrElse(f -> result.add(new Bucket(f, filled)), () -> OpenBlocks.LOG.warn("O item {} não é um balde cheio", name));
			}
			customBuckets = result;
		}
		return customBuckets;
	}

	private static BlockEntity target(FillBucketEvent evt) {
		if (evt.getResult() != Event.Result.DEFAULT || !evt.getEmptyBucket().is(Items.BUCKET)) return null;
		if (!(evt.getTarget() instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
		return evt.getLevel().getBlockEntity(hit.getBlockPos());
	}

	/** Balde de XP direto de qualquer bloco que forneça o líquido (xpBucket.directFill). */
	static void onXpBucketFill(FillBucketEvent evt) {
		if (!Config.xpBucketDirectFill) return;
		final BlockEntity be = target(evt);
		if (be == null) return;
		be.getCapability(ForgeCapabilities.FLUID_HANDLER, ((BlockHitResult)evt.getTarget()).getDirection())
				.ifPresent(source -> fill(evt, source, FluidXpUtils.xpStack(FluidType.BUCKET_VOLUME), new ItemStack(MachineContent.XP_BUCKET.get())));
	}

	/** Qualquer balde a partir dos tanques (tanks.allowBucketDrain). */
	static void onTankBucketFill(FillBucketEvent evt) {
		if (!Config.allowBucketDrain) return;
		if (!(target(evt) instanceof TankBlockEntity tank)) return;
		final IFluidHandler source = tank.getColumn();
		final FluidStack available = source.drain(FluidType.BUCKET_VOLUME, FluidAction.SIMULATE);
		if (available.isEmpty()) return;
		ItemStack filled = ItemStack.EMPTY;
		for (Bucket b : customBuckets())
			if (b.fluid.isFluidEqual(available)) {
				filled = b.filled;
				break;
			}
		if (filled.isEmpty()) filled = FluidUtil.getFilledBucket(available);
		if (filled.isEmpty()) return;
		final FluidStack contained = FluidUtil.getFluidContained(filled).orElse(FluidStack.EMPTY);
		if (!contained.isEmpty()) fill(evt, source, contained, filled);
	}

	private static void fill(FillBucketEvent evt, IFluidHandler source, FluidStack fluid, ItemStack filled) {
		if (!source.drain(fluid, FluidAction.SIMULATE).isFluidStackIdentical(fluid)) return;
		// no cliente só prevê o resultado; quem mexe no tanque é o servidor
		if (!evt.getLevel().isClientSide) source.drain(fluid, FluidAction.EXECUTE);
		evt.setFilledBucket(filled.copy());
		evt.setResult(Event.Result.ALLOW);
	}
}
