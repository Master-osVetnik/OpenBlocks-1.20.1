package openblocks.building.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.material.MapColor;
import openblocks.building.HeightMapData;
import org.joml.Matrix4f;

/** Mapa de relevo como planos horizontais: 1 bloco de lado e 1/64 de bloco por metro de altura. */
final class HeightMapRenderer {
	private HeightMapRenderer() {}

	private static final float PLANE_HEIGHT = 1F / 64;
	private static final float CELL = 1F / HeightMapData.SIZE;

	private record Compiled(HeightMapData source, VertexBuffer buffer) {
		void close() {
			if (buffer != null) buffer.close();
		}
	}

	private record Cell(int index, int height, int argb) {}

	private static final Map<Integer, Compiled> CACHE = new HashMap<>();

	static void render(int mapId, HeightMapData data, Matrix4f pose) {
		Compiled compiled = CACHE.get(mapId);
		// cada atualização chega do servidor como um objeto novo
		if (compiled == null || compiled.source != data) {
			if (compiled != null) compiled.close();
			compiled = new Compiled(data, compile(data));
			CACHE.put(mapId, compiled);
		}
		if (compiled.buffer != null) LateRenderer.draw(BuildingRenderTypes.GLASS_COLOR, compiled.buffer, pose, GameRenderer::getPositionColorShader, 0xFFFFFF);
	}

	private static VertexBuffer compile(HeightMapData data) {
		final List<Cell> cells = new ArrayList<>();
		for (HeightMapData.Layer layer : data.layers)
			for (int i = 0; i < layer.colors.length; i++)
				if (layer.colors[i] != 0) cells.add(new Cell(i, Math.max(0, layer.heights[i]), layer.alpha << 24 | MapColor.byId(layer.colors[i]).col));
		if (cells.isEmpty()) return null;
		// de baixo para cima, para a água misturar com o fundo
		cells.sort(Comparator.comparingInt(Cell::height));
		final BufferBuilder builder = new BufferBuilder(cells.size() * 4 * DefaultVertexFormat.POSITION_COLOR.getVertexSize());
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (Cell cell : cells) {
			final float x = cell.index % HeightMapData.SIZE * CELL, y = cell.height * PLANE_HEIGHT, z = cell.index / HeightMapData.SIZE * CELL;
			builder.vertex(x, y, z).color(cell.argb).endVertex();
			builder.vertex(x, y, z + CELL).color(cell.argb).endVertex();
			builder.vertex(x + CELL, y, z + CELL).color(cell.argb).endVertex();
			builder.vertex(x + CELL, y, z).color(cell.argb).endVertex();
		}
		final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
		buffer.bind();
		buffer.upload(builder.end());
		VertexBuffer.unbind();
		return buffer;
	}

	static void clear() {
		CACHE.values().forEach(Compiled::close);
		CACHE.clear();
	}
}
