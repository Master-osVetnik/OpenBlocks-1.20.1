package openblocks.curio;

import java.util.function.Consumer;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.OpenBlocks;

/** Mostra os sons ao redor como ícones, mesmo através das paredes. */
public class SonicGlassesItem extends ArmorItem {
	public SonicGlassesItem() {
		super(ArmorMaterials.IRON, Type.HELMET, new Properties());
	}

	public static boolean isWearing(Entity entity) {
		return entity instanceof Player player && player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SonicGlassesItem;
	}

	@Override
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
		return OpenBlocks.MODID + ":textures/models/glasses.png";
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(openblocks.curio.client.SonicGlassesModel.EXTENSIONS);
	}
}
