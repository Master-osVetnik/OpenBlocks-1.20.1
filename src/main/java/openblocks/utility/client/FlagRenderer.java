package openblocks.utility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import openblocks.OBRegistry;
import openblocks.core.ColorMeta;
import openblocks.utility.FlagBlock;
import openblocks.utility.FlagBlockEntity;
import net.minecraft.resources.ResourceLocation;

/** Bandeira no chão, girada no ângulo escolhido (as de parede são modelo comum). */
public class FlagRenderer implements BlockEntityRenderer<FlagBlockEntity> {
	public static final ResourceLocation MODEL = OBRegistry.id("block/flag_ground");

	public FlagRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(FlagBlockEntity flag, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final BlockState state = flag.getBlockState();
		if (!(state.getBlock() instanceof FlagBlock block) || state.getValue(FlagBlock.FACING) != Direction.UP) return;
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - flag.getAngle()));
		pose.translate(-0.5, 0, -0.5);
		final int rgb = ColorMeta.of(block.color).rgb;
		final BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
		dispatcher.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), state,
				Minecraft.getInstance().getModelManager().getModel(MODEL),
				(rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, light, overlay, ModelData.EMPTY, RenderType.cutout());
		pose.popPose();
	}

	@Override
	public int getViewDistance() {
		return 256;
	}
}
