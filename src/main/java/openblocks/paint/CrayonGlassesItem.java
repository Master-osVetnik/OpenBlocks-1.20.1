package openblocks.paint;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.core.ColorMeta;
import openblocks.paint.client.CrayonGlassesModel;

public class CrayonGlassesItem extends ImaginationGlassesItem {
	private static final String TAG_COLOR = "Color";

	public CrayonGlassesItem() {
		super(Kind.CRAYON);
	}

	public static int getGlassesColor(ItemStack stack) {
		return stack.hasTag()? stack.getTag().getInt(TAG_COLOR) : 0;
	}

	public static ItemStack create(int color) {
		final ItemStack stack = new ItemStack(PaintContent.CRAYON_GLASSES.get());
		stack.getOrCreateTag().putInt(TAG_COLOR, color);
		return stack;
	}

	static void addToTab(CreativeModeTab.Output out) {
		for (ColorMeta c : ColorMeta.values())
			out.accept(create(c.rgb));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("openblocks.misc.color", String.format("%06X", getGlassesColor(stack))));
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new IClientItemExtensions() {
			@Override
			public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
				return CrayonGlassesModel.get(getGlassesColor(stack));
			}
		});
	}
}
