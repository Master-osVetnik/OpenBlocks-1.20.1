package openblocks.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/** Anota os itens que aparecem num bloco durante uma ação. Eles entram no mundo normalmente, então nada se perde. */
final class DropCapture implements AutoCloseable {
	private static final List<DropCapture> ACTIVE = new ArrayList<>();

	private final Level level;
	private final AABB area;
	final List<ItemEntity> drops = new ArrayList<>();

	/** Só no servidor, dentro de um try-with-resources. */
	DropCapture(Level level, BlockPos pos) {
		this.level = level;
		this.area = new AABB(pos);
		ACTIVE.add(this);
	}

	@Override
	public void close() {
		ACTIVE.remove(this);
	}

	static void onEntityJoin(EntityJoinLevelEvent evt) {
		if (ACTIVE.isEmpty() || evt.getLevel().isClientSide || !(evt.getEntity() instanceof ItemEntity item) || item.getType() != EntityType.ITEM) return;
		for (DropCapture c : ACTIVE)
			if (c.level == evt.getLevel() && c.area.intersects(item.getBoundingBox())) {
				c.drops.add(item);
				return;
			}
	}
}
