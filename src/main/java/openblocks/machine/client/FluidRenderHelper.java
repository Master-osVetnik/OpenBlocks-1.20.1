package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/** Desenha faces com a textura parada e a cor de um líquido; u e v vão de 0 a 1. */
final class FluidRenderHelper {
	final TextureAtlasSprite sprite;
	final int color;
	private VertexConsumer buffer;
	private PoseStack.Pose pose;
	private int light;
	private int overlay;

	FluidRenderHelper(FluidStack fluid) {
		final IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
		sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
		color = ext.getTintColor(fluid);
	}

	FluidRenderHelper begin(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		this.buffer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
		this.pose = pose.last();
		this.light = light;
		this.overlay = overlay;
		return this;
	}

	void vertex(float x, float y, float z, float u, float v) {
		buffer.vertex(pose.pose(), x, y, z).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >> 24 & 0xFF)
				.uv(sprite.getU(u * 16), sprite.getV(v * 16)).overlayCoords(overlay).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
	}
}
