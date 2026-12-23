package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fluids.FluidStack;
import openblocks.OBRegistry;
import openblocks.machine.MachineContent;
import openblocks.machine.TankBlockEntity;
import openblocks.machine.TankBlockItem;

/** Itens do tanque (com o líquido dentro) e do canhão. */
public class MachineItemRenderer extends BlockEntityWithoutLevelRenderer {
	static final ResourceLocation TANK_FRAME = OBRegistry.id("block/tank_frame");
	private static MachineItemRenderer instance;

	private final CannonModel cannon;

	private MachineItemRenderer(Minecraft mc) {
		super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
		cannon = new CannonModel(mc.getEntityModels().bakeLayer(CannonModel.LAYER));
	}

	public static void register(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new IClientItemExtensions() {
			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer() {
				if (instance == null) instance = new MachineItemRenderer(Minecraft.getInstance());
				return instance;
			}
		});
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (stack.is(MachineContent.CANNON.get().asItem())) {
			cannon.render(pose, buffers, light, overlay, 45, 0, 100);
			return;
		}
		ModelHelper.render(TANK_FRAME, pose, buffers, light, overlay);
		final FluidStack fluid = TankBlockItem.readTank(stack);
		if (!fluid.isEmpty()) renderFluid(fluid, pose, buffers, light, overlay);
	}

	private static void renderFluid(FluidStack fluid, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final float h = Math.min(1, (float)Math.floor(16.0 * fluid.getAmount() / TankBlockEntity.getTankCapacity()) / 16);
		if (h <= 0) return;
		final FluidRenderHelper r = new FluidRenderHelper(fluid).begin(pose, buffers, light, overlay);
		final int[][] corners = { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 1, 0 } };
		for (int i = 0; i < 4; i++) {
			final int[] a = corners[i];
			final int[] b = corners[(i + 1) % 4];
			r.vertex(a[0], h, a[1], 0, 1 - h);
			r.vertex(a[0], 0, a[1], 0, 1);
			r.vertex(b[0], 0, b[1], 1, 1);
			r.vertex(b[0], h, b[1], 1, 1 - h);
		}
		for (int[] c : corners)
			r.vertex(c[0], h, c[1], c[0], c[1]);
		for (int i = 3; i >= 0; i--)
			r.vertex(corners[i][0], 0, corners[i][1], corners[i][0], corners[i][1]);
	}
}
