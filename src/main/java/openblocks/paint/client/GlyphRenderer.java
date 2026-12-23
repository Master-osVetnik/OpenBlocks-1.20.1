package openblocks.paint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import openblocks.paint.GlyphEntity;

public class GlyphRenderer extends EntityRenderer<GlyphEntity> {
	private final ItemRenderer items;

	public GlyphRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		items = ctx.getItemRenderer();
	}

	@Override
	public ResourceLocation getTextureLocation(GlyphEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}

	@Override
	public void render(GlyphEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(180 - entity.getYRot()));
		pose.scale(0.5F, 0.5F, 0.5F);
		items.renderStatic(entity.getStack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
		pose.popPose();
		super.render(entity, yaw, partial, pose, buffers, light);
	}
}
