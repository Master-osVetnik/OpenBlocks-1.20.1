package openblocks.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import openblocks.OBRegistry;
import openblocks.core.OBBlock;
import openblocks.machine.AutoEnchantmentTableBlockEntity;
import openblocks.machine.BearTrapBlockEntity;
import openblocks.machine.FanBlockEntity;
import openblocks.machine.SprinklerBlockEntity;

/** Partes móveis das máquinas. */
final class MachineRenderers {
	private MachineRenderers() {}

	static final ResourceLocation FAN_FRAME = OBRegistry.id("block/fan_frame");
	static final ResourceLocation FAN_BLADES = OBRegistry.id("block/fan_blades");
	static final ResourceLocation SPRAYER = OBRegistry.id("block/sprinkler_moving");
	static final ResourceLocation TRAP_MIDDLE = OBRegistry.id("block/beartrap_middle");
	static final ResourceLocation TRAP_LEFT = OBRegistry.id("block/beartrap_left_jaw");
	static final ResourceLocation TRAP_RIGHT = OBRegistry.id("block/beartrap_right_jaw");

	/** O mesmo giro que o blockstate dá aos blocos de duas direções. */
	private static void rotateToAxis(BlockState state, PoseStack pose) {
		if (state.getValue(OBBlock.Two.AXIS) == Direction.Axis.Z) ModelHelper.rotateCentered(pose, Axis.YP, 90);
	}

	static class Fan implements BlockEntityRenderer<FanBlockEntity> {
		Fan(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(FanBlockEntity fan, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
			pose.pushPose();
			ModelHelper.rotateCentered(pose, Axis.YP, -fan.getAngle());
			ModelHelper.render(FAN_FRAME, pose, buffers, light, overlay);
			pose.translate(0, 0.171875, 0);
			ModelHelper.rotateCentered(pose, Axis.ZP, fan.getBladeRotation(partial));
			ModelHelper.render(FAN_BLADES, pose, buffers, light, overlay);
			pose.popPose();
		}
	}

	static class Sprinkler implements BlockEntityRenderer<SprinklerBlockEntity> {
		Sprinkler(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(SprinklerBlockEntity sprinkler, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
			pose.pushPose();
			rotateToAxis(sprinkler.getBlockState(), pose);
			pose.translate(0, -0.3125, 0);
			ModelHelper.rotateCentered(pose, Axis.ZP, -25 * sprinkler.getSprayDirection(partial));
			ModelHelper.render(SPRAYER, pose, buffers, light, overlay);
			pose.popPose();
		}
	}

	static class BearTrap implements BlockEntityRenderer<BearTrapBlockEntity> {
		BearTrap(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(BearTrapBlockEntity trap, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
			final float angle = 75 * trap.getClosedAmount(partial);
			pose.pushPose();
			rotateToAxis(trap.getBlockState(), pose);
			pose.translate(0, -0.46875, 0);
			ModelHelper.render(TRAP_MIDDLE, pose, buffers, light, overlay);
			pose.pushPose();
			ModelHelper.rotateCentered(pose, Axis.ZN, angle);
			ModelHelper.render(TRAP_LEFT, pose, buffers, light, overlay);
			pose.popPose();
			ModelHelper.rotateCentered(pose, Axis.ZP, angle);
			ModelHelper.render(TRAP_RIGHT, pose, buffers, light, overlay);
			pose.popPose();
		}
	}

	static class EnchantmentTable implements BlockEntityRenderer<AutoEnchantmentTableBlockEntity> {
		private final BookModel model;

		EnchantmentTable(BlockEntityRendererProvider.Context ctx) {
			model = new BookModel(ctx.bakeLayer(ModelLayers.BOOK));
		}

		@Override
		public void render(AutoEnchantmentTableBlockEntity table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
			final AutoEnchantmentTableBlockEntity.BookState book = table.book;
			final float time = book.time + partial;
			pose.pushPose();
			pose.translate(0.5, 0.75 + 0.1 + Mth.sin(time * 0.1f) * 0.01, 0.5);
			pose.mulPose(Axis.YP.rotation(-(book.rotO + AutoEnchantmentTableBlockEntity.BookState.wrap(book.rot - book.rotO) * partial)));
			pose.mulPose(Axis.ZP.rotationDegrees(80));
			final float flip = Mth.lerp(partial, book.flipO, book.flip);
			model.setupAnim(time, Mth.clamp(Mth.frac(flip + 0.25f) * 1.6f - 0.3f, 0, 1), Mth.clamp(Mth.frac(flip + 0.75f) * 1.6f - 0.3f, 0, 1), Mth.lerp(partial, book.openO, book.open));
			model.render(pose, EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid), light, overlay, 1, 1, 1, 1);
			pose.popPose();
		}
	}
}
