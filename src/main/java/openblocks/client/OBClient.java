package openblocks.client;

import net.minecraftforge.eventbus.api.IEventBus;

/** Entrada do lado cliente; nunca carregada em servidor dedicado. */
public final class OBClient {
	private OBClient() {}

	public static void init(IEventBus bus) {
		openblocks.utility.client.UtilityClient.init(bus);
		openblocks.machine.client.MachineClient.init(bus);
		openblocks.curio.client.CurioClient.init(bus);
		openblocks.paint.client.PaintClient.init(bus);
		openblocks.building.client.BuildingClient.init(bus);
	}
}
