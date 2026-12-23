package openblocks.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import openblocks.core.OBBlockEntity;
import openblocks.core.OBTank;

/** Com sinal de redstone, puxa XP líquido do bloco de trás e solta em orbes. */
public class XpShowerBlockEntity extends OBBlockEntity {
	private static final int DRAIN_PER_CYCLE = 100;
	private static final int ORB_SPAWN_FREQUENCY = 3;

	private final OBTank buffer = new OBTank(FluidType.BUCKET_VOLUME, FluidXpUtils::isAccepted, this::setChanged);
	private boolean active;
	private int particleTimer;

	public XpShowerBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.XP_SHOWER_BE.get(), pos, state);
	}

	public OBTank getBuffer() {
		return buffer;
	}

	@Override
	public void tick() {
		if (level.isClientSide) spawnParticles();
		else if (level.getGameTime() % ORB_SPAWN_FREQUENCY == 0) {
			final boolean spawned = getBlockState().getValue(XpShowerBlock.POWERED) && spawnOrb();
			if (spawned != active) {
				active = spawned;
				sync();
			}
		}
	}

	private boolean spawnOrb() {
		final Direction back = getFront().getOpposite();
		buffer.fillFromSide(DRAIN_PER_CYCLE, level, worldPosition, back);
		final FluidStack contents = buffer.getFluid();
		final FluidXpUtils.Converter converter = FluidXpUtils.getConverter(contents).orElse(null);
		if (converter == null) return false;
		final int xp = converter.fluidToXp(contents.getAmount());
		if (xp <= 0) return false;
		final int value = ExperienceOrb.getExperienceValue(xp);
		final ExperienceOrb orb = new XpOrbNoFlyEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.1, worldPosition.getZ() + 0.5, value);
		if (!level.addFreshEntity(orb)) return false;
		buffer.drain(converter.xpToFluid(value), FluidAction.EXECUTE);
		return true;
	}

	private void spawnParticles() {
		final int setting = LiquidSpray.particleSetting.getAsInt();
		if (setting == 0 || setting == 1 && level.random.nextInt(3) == 0) {
			particleTimer = active? 10 : particleTimer - 1;
			if (particleTimer > 0) LiquidSpray.spawn(level, FluidXpUtils.xpStack(1), worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5, 0.4f, 0.7f,
					new Vec3((level.random.nextDouble() - 0.5) * 0.05, 0, (level.random.nextDouble() - 0.5) * 0.05));
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", buffer.writeToNBT(new CompoundTag()));
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		buffer.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompound("Tank")));
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putBoolean("Active", active);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		active = tag.getBoolean("Active");
	}
}
