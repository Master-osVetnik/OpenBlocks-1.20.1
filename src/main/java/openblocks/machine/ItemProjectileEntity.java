package openblocks.machine;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Item disparado pelo canhão: voa sem atrito com o ar, seguindo a curva calculada na mira. */
public class ItemProjectileEntity extends ItemEntity {
	private static final float AIR_FRICTION = 0.98f;

	public ItemProjectileEntity(EntityType<? extends ItemProjectileEntity> type, Level level) {
		super(type, level);
	}

	public ItemProjectileEntity(Level level, double x, double y, double z, ItemStack stack) {
		this(MachineContent.ITEM_PROJECTILE.get(), level);
		setPos(x, y, z);
		setItem(stack);
		lifespan = stack.getEntityLifespan(level);
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved() || onGround() || isInWater() || isInLava()) return;
		final Vec3 v = getDeltaMovement();
		setDeltaMovement(v.x / AIR_FRICTION, v.y / 0.98, v.z / AIR_FRICTION);
	}
}
