package openblocks.machine.client;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.QuadTransformers;
import openblocks.OBRegistry;
import openblocks.core.SideConfig;
import openblocks.machine.MachineContent;
import openblocks.machine.TankBlockEntity;
import openblocks.machine.VacuumHopperBlockEntity;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Vector3f;

/** Armação do tanque e saídas do funil a vácuo. */
final class PartsModels {
	private PartsModels() {}

	private static final ResourceLocation FRAME_X = OBRegistry.id("block/tank_frame_x");
	private static final ResourceLocation FRAME_Y = OBRegistry.id("block/tank_frame_y");
	private static final ResourceLocation FRAME_Z = OBRegistry.id("block/tank_frame_z");
	private static final String[] OUTPUTS = { "items", "fluids", "both" };

	private static ResourceLocation output(Direction side, String kind) {
		return OBRegistry.id("block/vacuum_hopper_" + side.getName() + "_" + kind);
	}

	static void register(ModelEvent.RegisterAdditional evt) {
		evt.register(FRAME_X);
		evt.register(FRAME_Y);
		evt.register(FRAME_Z);
		for (Direction side : Direction.values())
			for (String kind : OUTPUTS)
				evt.register(output(side, kind));
	}

	static void install(ModelEvent.ModifyBakingResult evt) {
		final Map<ResourceLocation, BakedModel> models = evt.getModels();

		final List<List<BakedQuad>> edges = new ArrayList<>();
		final BiFunction<ResourceLocation, Vector3f, List<BakedQuad>> edge = (id, offset) ->
				QuadTransformers.applying(new Transformation(offset, null, null, null)).process(PartsModel.allQuads(models.get(id)));
		// mesma ordem dos bits de tankEdges
		edges.add(edge.apply(FRAME_Y, new Vector3f(0, 0, 0)));
		edges.add(edge.apply(FRAME_Y, new Vector3f(1, 0, 0)));
		edges.add(edge.apply(FRAME_Y, new Vector3f(1, 0, 1)));
		edges.add(edge.apply(FRAME_Y, new Vector3f(0, 0, 1)));
		edges.add(edge.apply(FRAME_Z, new Vector3f(0, 1, 0)));
		edges.add(edge.apply(FRAME_Z, new Vector3f(1, 1, 0)));
		edges.add(edge.apply(FRAME_Z, new Vector3f(1, 0, 0)));
		edges.add(edge.apply(FRAME_Z, new Vector3f(0, 0, 0)));
		edges.add(edge.apply(FRAME_X, new Vector3f(0, 1, 0)));
		edges.add(edge.apply(FRAME_X, new Vector3f(0, 1, 1)));
		edges.add(edge.apply(FRAME_X, new Vector3f(0, 0, 1)));
		edges.add(edge.apply(FRAME_X, new Vector3f(0, 0, 0)));
		wrap(models, MachineContent.TANK.get(), edges, PartsModels::tankEdges);

		final List<List<BakedQuad>> outputs = new ArrayList<>();
		for (Direction side : Direction.values())
			for (String kind : OUTPUTS)
				outputs.add(PartsModel.allQuads(models.get(output(side, kind))));
		wrap(models, MachineContent.VACUUM_HOPPER.get(), outputs, PartsModels::hopperOutputs);
	}

	private static void wrap(Map<ResourceLocation, BakedModel> models, Block block, List<List<BakedQuad>> parts, PartsModel.Selector selector) {
		for (BlockState state : block.getStateDefinition().getPossibleStates()) {
			final ModelResourceLocation id = BlockModelShaper.stateToModelLocation(state);
			models.computeIfPresent(id, (k, model) -> new PartsModel(model, parts, selector));
		}
	}

	// ---- tanque: as arestas somem entre tanques ligados

	private static boolean connects(BlockAndTintGetter level, BlockPos pos, FluidStack fluid, int x, int y, int z) {
		return level.getBlockEntity(pos.offset(x, y, z)) instanceof TankBlockEntity tank && tank.accepts(fluid);
	}

	private static boolean edgeT(boolean a, boolean b, boolean ab) {
		return a == b && !ab;
	}

	/** Versão assimétrica, para que a aresta entre dois tanques em diagonal não seja desenhada duas vezes. */
	private static boolean edgeB(boolean a, boolean b, boolean ab) {
		return !a && !b || a && b && !ab;
	}

	private static int tankEdges(BlockAndTintGetter level, BlockPos pos) {
		final FluidStack f = level.getBlockEntity(pos) instanceof TankBlockEntity tank? tank.getTank().getFluid() : FluidStack.EMPTY;
		final boolean n = connects(level, pos, f, 0, 0, -1);
		final boolean s = connects(level, pos, f, 0, 0, 1);
		final boolean e = connects(level, pos, f, 1, 0, 0);
		final boolean w = connects(level, pos, f, -1, 0, 0);
		final boolean t = connects(level, pos, f, 0, 1, 0);
		final boolean b = connects(level, pos, f, 0, -1, 0);
		final boolean[] edges = {
				edgeT(n, w, connects(level, pos, f, -1, 0, -1)),
				edgeT(n, e, connects(level, pos, f, 1, 0, -1)),
				edgeB(s, e, connects(level, pos, f, 1, 0, 1)),
				edgeB(s, w, connects(level, pos, f, -1, 0, 1)),
				edgeB(t, w, connects(level, pos, f, -1, 1, 0)),
				edgeB(t, e, connects(level, pos, f, 1, 1, 0)),
				edgeT(b, e, connects(level, pos, f, 1, -1, 0)),
				edgeT(b, w, connects(level, pos, f, -1, -1, 0)),
				edgeB(t, n, connects(level, pos, f, 0, 1, -1)),
				edgeB(t, s, connects(level, pos, f, 0, 1, 1)),
				edgeT(b, s, connects(level, pos, f, 0, -1, 1)),
				edgeT(b, n, connects(level, pos, f, 0, -1, -1)) };
		int mask = 0;
		for (int i = 0; i < edges.length; i++)
			if (edges[i]) mask |= 1 << i;
		return mask;
	}

	private static int hopperOutputs(BlockAndTintGetter level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof VacuumHopperBlockEntity hopper)) return 0;
		final SideConfig config = hopper.getSideConfig();
		int mask = 0;
		for (Direction side : Direction.values()) {
			final boolean items = config.sides(VacuumHopperBlockEntity.CHANNEL_ITEMS).contains(side);
			final boolean fluids = config.sides(VacuumHopperBlockEntity.CHANNEL_XP).contains(side);
			if (items || fluids) mask |= 1 << side.ordinal() * 3 + (items && fluids? 2 : fluids? 1 : 0);
		}
		return mask;
	}
}
