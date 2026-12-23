package openblocks.building;

import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import openblocks.Config;
import openblocks.OpenBlocks;

public class CraneBackpackItem extends ArmorItem {
	public static final String TEXTURE = OpenBlocks.MODID + ":textures/models/crane.png";

	public CraneBackpackItem() {
		super(ArmorMaterials.IRON, Type.CHESTPLATE, new Properties());
	}

	public static boolean isWearing(LivingEntity entity) {
		return entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CraneBackpackItem;
	}

	@Override
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
		return TEXTURE;
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(openblocks.building.client.CraneModel.EXTENSIONS);
	}

	private static boolean isPointInBlock(Level level, Player player, double radius) {
		final float angle = (player.getYRot() + 90) * Mth.DEG_TO_RAD;
		final Vec3 p = new Vec3(player.getX() + radius * Mth.cos(angle), player.getEyeY() + 0.2, player.getZ() + radius * Mth.sin(angle));
		return !level.noCollision(player, new AABB(p, p).inflate(0.1));
	}

	@Override
	public void onInventoryTick(ItemStack stack, Level level, Player player, int slot, int selected) {
		super.onInventoryTick(stack, level, player, slot, selected);
		if (player.getItemBySlot(EquipmentSlot.CHEST) != stack) return;
		final CraneRegistry.Data data = CraneRegistry.getData(player, true);
		if (!level.isClientSide && player.isAlive()) CraneRegistry.ensureMagnetExists(player);
		if (!Config.doCraneCollisionCheck) return;
		final double r = CraneRegistry.ARM_RADIUS;
		if (isPointInBlock(level, player, r) || isPointInBlock(level, player, 2 * r / 3) || isPointInBlock(level, player, r / 3)) {
			player.setYRot(data.prevYaw);
			player.setPos(data.prevPos);
			player.setDeltaMovement(Vec3.ZERO);
		} else data.remember(player);
	}
}
