package openblocks.curio.client;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import openblocks.OBRegistry;
import openblocks.curio.MiniMeEntity;

public class MiniMeRenderer extends HumanoidMobRenderer<MiniMeEntity, PlayerModel<MiniMeEntity>> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(OBRegistry.id("mini_me"), "main");

	/** Perfil lido do NBT sincronizado; o objeto da chave muda quando o dono muda. */
	private record Skin(CompoundTag source, GameProfile profile) {}

	private final Map<MiniMeEntity, Skin> skins = new WeakHashMap<>();

	public MiniMeRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new PlayerModel<>(ctx.bakeLayer(LAYER), false), 0.5F);
	}

	static LayerDefinition createLayer() {
		return LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.5F), false), 64, 64);
	}

	@Override
	public ResourceLocation getTextureLocation(MiniMeEntity entity) {
		Skin skin = skins.get(entity);
		if (skin == null || skin.source != entity.getOwnerTag()) {
			skin = new Skin(entity.getOwnerTag(), entity.getOwner());
			skins.put(entity, skin);
		}
		return skin.profile == null || skin.profile.getProperties().isEmpty()? DefaultPlayerSkin.getDefaultSkin()
				: Minecraft.getInstance().getSkinManager().getInsecureSkinLocation(skin.profile);
	}
}
