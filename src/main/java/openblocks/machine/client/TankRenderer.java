package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import openblocks.machine.TankBlockEntity;
import openblocks.machine.TankRenderData;

/** Líquido do tanque, com ondas na superfície. */
public class TankRenderer implements BlockEntityRenderer<TankBlockEntity> {
	/** Folga para as faces não brigarem com as dos blocos vizinhos. */
	private static final float I = 0.002f;
	private static final float O = 1 - I;

	public TankRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(TankBlockEntity tank, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		final TankRenderData data = tank.renderData;
		if (data.getFluid().isEmpty() || tank.getLevel() == null) return;
		final float time = tank.getLevel().getGameTime() % 1000000 + partial;
		final float se = data.getCorner(0, time);
		final float ne = data.getCorner(1, time);
		final float sw = data.getCorner(2, time);
		final float nw = data.getCorner(3, time);
		final float center = data.getCenter(time);
		final FluidRenderHelper r = new FluidRenderHelper(data.getFluid()).begin(pose, buffers, light, overlay);

		if (data.hasWall(Direction.NORTH) && (nw > 0 || ne > 0)) {
			r.vertex(1, 0, I, 1, 0);
			r.vertex(1, ne, I, 1, ne);
			r.vertex(0, nw, I, 0, nw);
			r.vertex(0, 0, I, 0, 0);
		}
		if (data.hasWall(Direction.SOUTH) && (se > 0 || sw > 0)) {
			r.vertex(1, 0, O, 0, 0);
			r.vertex(1, se, O, 0, se);
			r.vertex(0, sw, O, 1, sw);
			r.vertex(0, 0, O, 1, 0);
		}
		if (data.hasWall(Direction.EAST) && (ne > 0 || se > 0)) {
			r.vertex(O, 0, 0, 0, 0);
			r.vertex(O, ne, 0, 0, ne);
			r.vertex(O, se, 1, 1, se);
			r.vertex(O, 0, 1, 1, 0);
		}
		if (data.hasWall(Direction.WEST) && (sw > 0 || nw > 0)) {
			r.vertex(I, 0, 1, 0, 0);
			r.vertex(I, sw, 1, 0, sw);
			r.vertex(I, nw, 0, 1, nw);
			r.vertex(I, 0, 0, 1, 0);
		}
		if (data.hasWall(Direction.UP)) {
			r.vertex(0.5f, top(center), 0.5f, 0.5f, 0.5f);
			r.vertex(1, top(se), 1, 1, 0);
			r.vertex(1, top(ne), 0, 0, 0);
			r.vertex(0, top(nw), 0, 0, 1);

			r.vertex(0, top(sw), 1, 1, 1);
			r.vertex(1, top(se), 1, 1, 0);
			r.vertex(0.5f, top(center), 0.5f, 0.5f, 0.5f);
			r.vertex(0, top(nw), 0, 0, 1);
		}
		if (data.hasWall(Direction.DOWN)) {
			r.vertex(1, I, 0, 1, 0);
			r.vertex(1, I, 1, 0, 0);
			r.vertex(0, I, 1, 0, 1);
			r.vertex(0, I, 0, 1, 1);
		}
	}

	private static float top(float level) {
		return Math.min(level, O);
	}
}
