package openblocks.machine;

import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.RegistryObject;
import openblocks.Config;
import openblocks.OBRegistry;

/** Líquido de experiência. Como no original, não tem bloco: só existe em tanques e baldes. */
public final class XpJuice {
	private XpJuice() {}

	private static final ResourceLocation STILL = OBRegistry.id("block/xp_juice_still");
	private static final ResourceLocation FLOWING = OBRegistry.id("block/xp_juice_flowing");

	public static final RegistryObject<FluidType> TYPE = OBRegistry.FLUID_TYPES.register("xp_juice", () -> new FluidType(FluidType.Properties.create()
			.descriptionId("fluid_type.openblocks.xp_juice")
			.lightLevel(10).density(800).viscosity(1500)
			.sound(SoundActions.BUCKET_FILL, SoundEvents.EXPERIENCE_ORB_PICKUP)
			.sound(SoundActions.BUCKET_EMPTY, SoundEvents.PLAYER_LEVELUP)) {
		@Override
		public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
			consumer.accept(new IClientFluidTypeExtensions() {
				@Override
				public ResourceLocation getStillTexture() {
					return STILL;
				}

				@Override
				public ResourceLocation getFlowingTexture() {
					return FLOWING;
				}
			});
		}
	});

	public static final RegistryObject<ForgeFlowingFluid> FLUID = OBRegistry.FLUIDS.register("xp_juice", () -> new ForgeFlowingFluid.Source(properties()) {
		@Override
		public Item getBucket() {
			return bucket();
		}
	});

	public static final RegistryObject<ForgeFlowingFluid> FLOWING_FLUID = OBRegistry.FLUIDS.register("flowing_xp_juice", () -> new ForgeFlowingFluid.Flowing(properties()) {
		@Override
		public Item getBucket() {
			return bucket();
		}
	});

	/** Com universalBucketSupport desligado, baldes comuns de outros mods não conseguem pegar o líquido. */
	private static Item bucket() {
		return Config.registerUniversalXpBucket? MachineContent.XP_BUCKET.get() : Items.AIR;
	}

	private static ForgeFlowingFluid.Properties properties() {
		return new ForgeFlowingFluid.Properties(TYPE, XpJuice.FLUID, XpJuice.FLOWING_FLUID);
	}

	static void init() {}
}
