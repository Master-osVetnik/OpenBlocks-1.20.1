package openblocks.curio.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import openblocks.curio.FlyingBlockEntity;

public class FlyingBlockRenderer extends EntityRenderer<FlyingBlockEntity> {
	private final BlockRenderDispatcher blocks;

	public FlyingBlockRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		blocks = ctx.getBlockRenderDispatcher();
		shadowRadius = 0.5F;
	}

	@Override
	public void render(FlyingBlockEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		pose.translate(-0.5, 0, -0.5);
		blocks.renderSingleBlock(entity.getBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY, net.minecraftforge.client.model.data.ModelData.EMPTY, null);
		pose.popPose();
		super.render(entity, yaw, partial, pose, buffers, light);
	}

	@Override
	@SuppressWarnings("deprecation")
	public ResourceLocation getTextureLocation(FlyingBlockEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}
}
