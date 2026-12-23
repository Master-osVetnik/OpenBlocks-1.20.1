package openblocks.curio;

import com.google.gson.JsonObject;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import openblocks.OBRegistry;

/** Gatilhos dos avanços "oops" e "tma2". */
public final class Triggers {
	private Triggers() {}

	public static final DevNull DEV_NULL_STACKED = new DevNull();
	public static final Brick BRICK_DROPPED = new Brick();

	static void init() {
		CriteriaTriggers.register(DEV_NULL_STACKED);
		CriteriaTriggers.register(BRICK_DROPPED);
	}

	public static final class DevNull extends SimpleCriterionTrigger<DevNull.Instance> {
		private static final ResourceLocation ID = OBRegistry.id("dev_null_stacked");

		@Override
		public ResourceLocation getId() {
			return ID;
		}

		@Override
		protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
			return new Instance(player, GsonHelper.getAsInt(json, "depth"));
		}

		public void trigger(ServerPlayer player, int depth) {
			trigger(player, i -> i.depth <= depth);
		}

		public static final class Instance extends AbstractCriterionTriggerInstance {
			private final int depth;

			Instance(ContextAwarePredicate player, int depth) {
				super(ID, player);
				this.depth = depth;
			}

			@Override
			public JsonObject serializeToJson(SerializationContext ctx) {
				final JsonObject json = super.serializeToJson(ctx);
				json.addProperty("depth", depth);
				return json;
			}
		}
	}

	public static final class Brick extends SimpleCriterionTrigger<Brick.Instance> {
		private static final ResourceLocation ID = OBRegistry.id("brick_dropped");

		@Override
		public ResourceLocation getId() {
			return ID;
		}

		@Override
		protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
			return new Instance(player);
		}

		public void trigger(ServerPlayer player) {
			trigger(player, i -> true);
		}

		public static final class Instance extends AbstractCriterionTriggerInstance {
			Instance(ContextAwarePredicate player) {
				super(ID, player);
			}
		}
	}
}
