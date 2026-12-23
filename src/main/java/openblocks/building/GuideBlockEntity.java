package openblocks.building;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import openblocks.Config;
import openblocks.core.ColorMeta;
import openblocks.core.OBBlockEntity;

/** Guia de construção: forma, seis dimensões, cor e redstone. As coordenadas são relativas ao bloco. */
public class GuideBlockEntity extends OBBlockEntity {
	/** Mesma ordem usada nos nomes dos botões. */
	public enum HalfAxis {
		NEG_X("NegX"), NEG_Y("NegY"), NEG_Z("NegZ"), POS_X("PosX"), POS_Y("PosY"), POS_Z("PosZ");

		final String tag;

		HalfAxis(String tag) {
			this.tag = tag;
		}

		HalfAxis negate() {
			return values()[(ordinal() + 3) % 6];
		}
	}

	static final String TAG_COLOR = "Color";
	static final String TAG_SHAPE = "Mode";
	private static final int DEFAULT_SIZE = 8;

	/** Ordem de colocação do original: por X, depois ângulo, depois os mais distantes; Y desempata. */
	private static final Comparator<BlockPos> ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getX)
			.thenComparingDouble(p -> Math.atan2(p.getZ(), p.getX()))
			.thenComparingDouble(p -> -((double)p.getX() * p.getX() + (double)p.getZ() * p.getZ()))
			.thenComparingInt(BlockPos::getZ)
			.thenComparingInt(BlockPos::getY);

	private final int[] sizes = { DEFAULT_SIZE, DEFAULT_SIZE, DEFAULT_SIZE, DEFAULT_SIZE, DEFAULT_SIZE, DEFAULT_SIZE };
	private GuideShape mode = GuideShape.SPHERE;
	private int color = 0xFFFFFF;
	private boolean active;
	private boolean redstoneChecked;

	private List<BlockPos> shape;
	private GuideOrientation shapeOrientation;
	private List<BlockPos> previousShape;
	private float timeSinceChange;
	private AABB renderBox;

	public GuideBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public GuideBlockEntity(BlockPos pos, BlockState state) {
		this(BuildingContent.GUIDE_BE.get(), pos, state);
	}

	// ---- forma

	protected boolean canAddCoord(int x, int y, int z) {
		return x != 0 || y != 0 || z != 0;
	}

	private GuideOrientation orientation() {
		return getBlockState().getValue(GuideBlock.ORIENTATION);
	}

	private List<BlockPos> generateShape() {
		final Set<BlockPos> unique = new HashSet<>();
		mode.generator.generate(-size(HalfAxis.NEG_X), -size(HalfAxis.NEG_Y), -size(HalfAxis.NEG_Z), size(HalfAxis.POS_X), size(HalfAxis.POS_Y), size(HalfAxis.POS_Z), (x, y, z) -> {
			if (canAddCoord(x, y, z)) unique.add(new BlockPos(x, y, z));
		});
		final List<BlockPos> sorted = new ArrayList<>(unique);
		sorted.sort(ORDER);
		final GuideOrientation o = orientation();
		sorted.replaceAll(o::toWorld);
		return List.copyOf(sorted);
	}

	/** Coordenadas da forma já giradas, na ordem de colocação. */
	public List<BlockPos> getShape() {
		if (shape == null || shapeOrientation != orientation()) recreateShape();
		return shape;
	}

	private void recreateShape() {
		previousShape = shape;
		shape = generateShape();
		shapeOrientation = orientation();
		renderBox = null;
		timeSinceChange = 0;
	}

	public List<BlockPos> getPreviousShape() {
		return previousShape;
	}

	public float getTimeSinceChange(float partial) {
		return Math.min(1, timeSinceChange + 0.1F * partial);
	}

	public int size(HalfAxis axis) {
		return sizes[axis.ordinal()];
	}

	public GuideShape getMode() {
		return mode;
	}

	public int getColor() {
		return color;
	}

	public boolean isActive() {
		return active;
	}

	/** Os marcadores aparecem conforme a sensibilidade à redstone na configuração. */
	public boolean shouldRender() {
		return Config.guideRedstone == 0 || (Config.guideRedstone < 0) ^ active;
	}

	// ---- comandos

	public void setSize(HalfAxis axis, int value) {
		sizes[axis.ordinal()] = Math.max(0, value);
		changed();
	}

	public void setMode(GuideShape mode) {
		this.mode = mode;
		changed();
	}

	private void changed() {
		recreateShape();
		sync();
	}

	public void onCommand(ServerPlayer player, String command) {
		switch (command) {
			case "rotate_cw", "rotate_ccw" -> {
				level.setBlockAndUpdate(worldPosition, getBlockState().setValue(GuideBlock.ORIENTATION, orientation().rotateY(command.equals("rotate_cw"))));
				return;
			}
			case "inc_mode", "dec_mode" -> {
				setMode(mode.shift(command.equals("inc_mode")? 1 : -1));
				player.sendSystemMessage(Component.translatable("openblocks.misc.change_mode", mode.displayName()));
				displayBlockCount(player);
				return;
			}
		}
		for (HalfAxis axis : HalfAxis.values()) {
			final String name = axis.name().toLowerCase(Locale.ROOT);
			if (command.equals("inc_" + name)) setSize(axis, size(axis) + 1);
			else if (command.equals("dec_" + name)) {
				if (size(axis) <= 0) return;
				setSize(axis, size(axis) - 1);
			} else if (command.equals("copy_" + name)) setSize(axis.negate(), size(axis));
			else continue;
			player.sendSystemMessage(Component.translatable("openblocks.misc.change_box_size",
					-size(HalfAxis.NEG_X), -size(HalfAxis.NEG_Y), -size(HalfAxis.NEG_Z), size(HalfAxis.POS_X), size(HalfAxis.POS_Y), size(HalfAxis.POS_Z)));
			displayBlockCount(player);
			return;
		}
	}

	private void displayBlockCount(Player player) {
		player.sendSystemMessage(Component.translatable("openblocks.misc.total_blocks", getShape().size()));
	}

	/** Corante muda a cor dos marcadores (sem gastar o item, como no original). */
	public boolean onItemUse(ServerPlayer player, ItemStack held, BlockHitResult hit) {
		final List<ColorMeta> colors = List.copyOf(ColorMeta.fromStack(held));
		if (colors.isEmpty()) return false;
		color = colors.get(level.random.nextInt(colors.size())).rgb;
		sync();
		return true;
	}

	// ---- mundo

	@Override
	public void tick() {
		if (level.isClientSide) {
			if (timeSinceChange < 1) timeSinceChange = Math.min(1, timeSinceChange + 0.1F);
		} else if (!redstoneChecked) {
			redstoneChecked = true;
			updateRedstone();
		}
	}

	@Override
	public void onNeighbourChanged(BlockPos from) {
		if (!level.isClientSide) updateRedstone();
	}

	private void updateRedstone() {
		if (Config.guideRedstone == 0) return;
		final boolean powered = level.hasNeighborSignal(worldPosition);
		if (powered == active) return;
		active = powered;
		sync();
	}

	@Override
	public AABB getRenderBoundingBox() {
		final List<BlockPos> coords = getShape();
		if (renderBox == null) {
			int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
			for (BlockPos p : coords) {
				minX = Math.min(minX, p.getX());
				minY = Math.min(minY, p.getY());
				minZ = Math.min(minZ, p.getZ());
				maxX = Math.max(maxX, p.getX());
				maxY = Math.max(maxY, p.getY());
				maxZ = Math.max(maxZ, p.getZ());
			}
			renderBox = new AABB(worldPosition.offset(minX, minY, minZ), worldPosition.offset(maxX + 1, maxY + 1, maxZ + 1));
		}
		return renderBox;
	}

	// ---- dados

	private void writeSettings(CompoundTag tag) {
		for (HalfAxis axis : HalfAxis.values())
			tag.putInt(axis.tag, size(axis));
		tag.putInt(TAG_SHAPE, mode.ordinal());
		tag.putInt(TAG_COLOR, color);
	}

	private void readSettings(CompoundTag tag) {
		final int[] oldSizes = sizes.clone();
		final GuideShape oldMode = mode;
		for (HalfAxis axis : HalfAxis.values())
			if (tag.contains(axis.tag)) sizes[axis.ordinal()] = Math.max(0, tag.getInt(axis.tag));
		if (tag.contains(TAG_SHAPE)) {
			final GuideShape shape = GuideShape.byIndex(tag.getInt(TAG_SHAPE));
			if (shape != null) mode = shape;
		}
		if (tag.contains(TAG_COLOR)) color = tag.getInt(TAG_COLOR) & 0xFFFFFF;
		if (shape != null && (mode != oldMode || !java.util.Arrays.equals(oldSizes, sizes))) recreateShape();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		writeSettings(tag);
		tag.putBoolean("Active", active);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		readSettings(tag);
		active = tag.getBoolean("Active");
	}

	private ItemStack toStack(BlockState state) {
		final ItemStack stack = new ItemStack(state.getBlock());
		writeSettings(stack.getOrCreateTag());
		return stack;
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		if (stack.getTag() != null) readSettings(stack.getTag());
		if (!level.isClientSide) sync();
	}

	@Override
	public List<ItemStack> getHarvestDrops(BlockState state, List<ItemStack> drops) {
		// a tabela decide se algo cai; o item leva as medidas junto
		return drops.isEmpty()? drops : List.of(toStack(state));
	}

	@Override
	public ItemStack getPickItem(Player player) {
		return toStack(getBlockState());
	}
}
