package openblocks.curio.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.OBRegistry;
import openblocks.curio.trophy.Trophy;
import openblocks.curio.trophy.TrophyBlockEntity;

/** O mob em miniatura sobre a base. */
public class TrophyRenderer implements BlockEntityRenderer<TrophyBlockEntity> {
	static final ResourceLocation BASE = OBRegistry.id("block/trophy_base");

	/** Uma entidade por tipo, refeitas ao trocar de mundo; null se não puder ser criada ou desenhada. */
	private static final Map<Trophy, Mob> ENTITIES = new HashMap<>();
	private static ClientLevel cachedLevel;

	public TrophyRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(TrophyBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		renderMob(be.getTrophy(), -be.getFront().toYRot(), pose, buffers, light);
	}

	private static Mob getEntity(Trophy trophy) {
		final ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return null;
		if (level != cachedLevel) {
			ENTITIES.clear();
			cachedLevel = level;
		}
		if (!ENTITIES.containsKey(trophy)) {
			final Mob mob = trophy.createEntity(level);
			if (mob instanceof Slime slime) slime.setSize(1, false);
			ENTITIES.put(trophy, mob);
		}
		return ENTITIES.get(trophy);
	}

	@SuppressWarnings("unchecked")
	private static void renderMob(Trophy trophy, float angle, PoseStack pose, MultiBufferSource buffers, int light) {
		final Mob mob = getEntity(trophy);
		if (mob == null) return;
		pose.pushPose();
		pose.translate(0.5, 0.2 + trophy.verticalOffset, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(angle));
		final float scale = (float)trophy.scale;
		pose.scale(scale, scale, scale);
		final EntityRenderer<Mob> renderer = (EntityRenderer<Mob>)Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob);
		renderer.render(mob, 0, 0, pose, buffers, light);
		pose.popPose();
	}

	public static final IClientItemExtensions ITEM = new IClientItemExtensions() {
		private ItemRenderer renderer;

		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			if (renderer == null) renderer = new ItemRenderer();
			return renderer;
		}
	};

	private static class ItemRenderer extends BlockEntityWithoutLevelRenderer {
		ItemRenderer() {
			super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
		}

		@Override
		public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
			final Minecraft mc = Minecraft.getInstance();
			final BakedModel base = mc.getModelManager().getModel(BASE);
			mc.getItemRenderer().renderModelLists(base, stack, light, overlay, pose, buffers.getBuffer(Sheets.cutoutBlockSheet()));
			final Trophy trophy = Trophy.fromStack(stack);
			if (trophy != null) renderMob(trophy, 0, pose, buffers, light);
		}
	}
}
