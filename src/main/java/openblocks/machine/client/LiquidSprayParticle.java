package openblocks.machine.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

public class LiquidSprayParticle extends TextureSheetParticle {
	public LiquidSprayParticle(ClientLevel level, FluidStack fluid, double x, double y, double z, float scale, float gravity, Vec3 velocity) {
		super(level, x, y, z);
		final FluidRenderHelper texture = new FluidRenderHelper(fluid);
		setSprite(texture.sprite);
		// a água de 1.12 já vinha azul na textura; agora a cor vem do tipo do líquido
		setColor((texture.color >> 16 & 0xFF) / 255f, (texture.color >> 8 & 0xFF) / 255f, (texture.color & 0xFF) / 255f);
		this.gravity = gravity;
		lifetime = 50;
		quadSize = 0.1f * scale;
		setSize(0.2f, 0.2f);
		setParticleSpeed(velocity.x, velocity.y, velocity.z);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.TERRAIN_SHEET;
	}
}
