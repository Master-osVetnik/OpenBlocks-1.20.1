package openblocks.building;

import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Áreas clicáveis dos guias (hitboxes/guide_buttons.json do original), no espaço local do bloco. */
public final class GuideButtons {
	private GuideButtons() {}

	public record Button(String name, AABB box) {}

	private static Button box(String name, double x1, double y1, double z1, double x2, double y2, double z2) {
		return new Button(name, new AABB(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16));
	}

	public static final List<Button> ALL = List.of(
			box("rotate_ccw", 1, 15.9, 3, 5, 16.1, 14),
			box("rotate_cw", 11, 15.9, 3, 15, 16.1, 14),
			box("rotate_ccw", 11, -0.1, 2, 15, 0.1, 13),
			box("rotate_cw", 1, -0.1, 2, 5, 0.1, 13),
			box("inc_mode", 5, -0.1, 11, 11, 0.1, 14),
			box("dec_mode", 5, -0.1, 5, 11, 0.1, 8),
			box("inc_mode", 5, 15.9, 2, 11, 16.1, 5),
			box("dec_mode", 5, 15.9, 8, 11, 16.1, 11),
			box("inc_pos_y", -0.1, 12, 9, 0.1, 15, 12),
			box("dec_pos_y", -0.1, 12, 4, 0.1, 15, 7),
			box("dec_neg_y", -0.1, 1, 9, 0.1, 4, 12),
			box("inc_neg_y", -0.1, 1, 4, 0.1, 4, 7),
			box("inc_pos_y", 15.9, 12, 4, 16.1, 15, 7),
			box("dec_pos_y", 15.9, 12, 9, 16.1, 15, 12),
			box("inc_neg_y", 15.9, 1, 9, 16.1, 4, 12),
			box("dec_neg_y", 15.9, 1, 4, 16.1, 4, 7),
			box("inc_pos_y", 4, 12, -0.1, 7, 15, 0.1),
			box("dec_pos_y", 9, 12, -0.1, 12, 15, 0.1),
			box("inc_neg_y", 9, 1, -0.1, 12, 4, 0.1),
			box("dec_neg_y", 4, 1, -0.1, 7, 4, 0.1),
			box("inc_neg_y", 4, 1, 15.9, 7, 4, 16.1),
			box("dec_neg_y", 9, 1, 15.9, 12, 4, 16.1),
			box("inc_pos_y", 9, 12, 15.9, 12, 15, 16.1),
			box("dec_pos_y", 4, 12, 15.9, 7, 15, 16.1),
			box("copy_pos_y", -0.1, 10, 6, 0.1, 12, 10),
			box("copy_neg_y", -0.1, 4, 6, 0.1, 6, 10),
			box("copy_pos_y", 15.9, 10, 6, 16.1, 12, 10),
			box("copy_neg_y", 15.9, 4, 6, 16.1, 6, 10),
			box("copy_pos_y", 6, 10, -0.1, 10, 12, 0.1),
			box("copy_neg_y", 6, 4, -0.1, 10, 6, 0.1),
			box("copy_pos_y", 6, 10, 15.9, 10, 12, 16.1),
			box("copy_neg_y", 6, 4, 15.9, 10, 6, 16.1),
			box("dec_pos_z", -0.1, 9, 12, 0.1, 12, 15),
			box("inc_pos_z", -0.1, 4, 12, 0.1, 7, 15),
			box("copy_pos_z", -0.1, 6, 10, 0.1, 10, 12),
			box("inc_neg_z", -0.1, 9, 1, 0.1, 12, 4),
			box("dec_neg_z", -0.1, 4, 1, 0.1, 7, 4),
			box("copy_neg_z", -0.1, 6, 4, 0.1, 10, 6),
			box("dec_neg_z", 15.9, 9, 1, 16.1, 12, 4),
			box("inc_neg_z", 15.9, 4, 1, 16.1, 7, 4),
			box("copy_neg_z", 15.9, 6, 4, 16.1, 10, 6),
			box("inc_pos_z", 15.9, 9, 12, 16.1, 12, 15),
			box("dec_pos_z", 15.9, 4, 12, 16.1, 7, 15),
			box("copy_pos_z", 15.9, 6, 10, 16.1, 10, 12),
			box("dec_neg_x", 1, 9, -0.1, 4, 12, 0.1),
			box("inc_neg_x", 1, 4, -0.1, 4, 7, 0.1),
			box("copy_neg_x", 4, 6, -0.1, 6, 10, 0.1),
			box("inc_pos_x", 12, 9, -0.1, 15, 12, 0.1),
			box("dec_pos_x", 12, 4, -0.1, 15, 7, 0.1),
			box("copy_pos_x", 10, 6, -0.1, 12, 10, 0.1),
			box("dec_pos_x", 12, 9, 15.9, 15, 12, 16.1),
			box("inc_pos_x", 12, 4, 15.9, 15, 7, 16.1),
			box("copy_pos_x", 10, 6, 15.9, 12, 10, 16.1),
			box("inc_neg_x", 1, 9, 15.9, 4, 12, 16.1),
			box("dec_neg_x", 1, 4, 15.9, 4, 7, 16.1),
			box("copy_neg_x", 4, 6, 15.9, 6, 10, 16.1));

	public static Button find(Vec3 local) {
		for (Button b : ALL)
			if (b.box.contains(local)) return b;
		return null;
	}
}
