package openblocks.paint;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import openblocks.OpenBlocks;

public class ImaginationGlassesItem extends ArmorItem {
	public enum Kind {
		PENCIL("pencil") {
			@Override
			boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be) {
				return be.isPencil() ^ be.isInverted();
			}
		},
		CRAYON("crayon_worn") {
			@Override
			boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be) {
				return (!be.isPencil() && CrayonGlassesItem.getGlassesColor(stack) == be.getColor()) ^ be.isInverted();
			}
		},
		TECHNICOLOR("technicolor") {
			@Override
			boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be) {
				return property == ImaginaryBlockEntity.Property.VISIBLE || be.isInverted();
			}
		},
		ADMIN("admin") {
			@Override
			boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be) {
				return true;
			}
		};

		private final String texture;

		Kind(String name) {
			texture = OpenBlocks.MODID + ":textures/models/glasses_" + name + ".png";
		}

		abstract boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be);
	}

	private final Kind kind;

	public ImaginationGlassesItem(Kind kind) {
		super(ArmorMaterials.GOLD, ArmorItem.Type.HELMET, new Item.Properties());
		this.kind = kind;
	}

	public boolean checkBlock(ImaginaryBlockEntity.Property property, ItemStack stack, ImaginaryBlockEntity be) {
		return kind.checkBlock(property, stack, be);
	}

	@Override
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String layer) {
		return kind.texture;
	}
}
