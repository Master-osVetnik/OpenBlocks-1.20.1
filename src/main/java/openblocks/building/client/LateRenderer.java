package openblocks.building.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Desenhos que precisam vir depois dos blocos translúcidos (era o segundo passe de renderização do original). */
final class LateRenderer {
	private LateRenderer() {}

	private static final List<Runnable> QUEUE = new ArrayList<>();

	static void add(Runnable task) {
		QUEUE.add(task);
	}

	static void onStage(RenderLevelStageEvent evt) {
		if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || QUEUE.isEmpty()) return;
		final List<Runnable> tasks = new ArrayList<>(QUEUE);
		QUEUE.clear();
		tasks.forEach(Runnable::run);
	}

	static void draw(RenderType type, VertexBuffer buffer, Matrix4f pose, Supplier<ShaderInstance> shader, int rgb) {
		type.setupRenderState();
		RenderSystem.setShaderColor((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F, 1);
		buffer.bind();
		buffer.drawWithShader(pose, RenderSystem.getProjectionMatrix(), shader.get());
		VertexBuffer.unbind();
		RenderSystem.setShaderColor(1, 1, 1, 1);
		type.clearRenderState();
	}
}
