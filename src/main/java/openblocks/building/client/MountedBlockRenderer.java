package openblocks.building.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.building.MountedBlockEntity;

public class MountedBlockRenderer extends EntityRenderer<MountedBlockEntity> {
	private final BlockRenderDispatcher blocks;

	public MountedBlockRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		shadowRadius = 0.5F;
		blocks = ctx.getBlockRenderDispatcher();
	}

	@Override
	public void render(MountedBlockEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		final BlockState state = entity.getBlockState();
		if (state.getRenderShape() == RenderShape.INVISIBLE) return;
		pose.pushPose();
		pose.translate(-0.5, 0, -0.5);
		blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
		pose.popPose();
		super.render(entity, yaw, partial, pose, buffers, light);
	}

	@Override
	public ResourceLocation getTextureLocation(MountedBlockEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
