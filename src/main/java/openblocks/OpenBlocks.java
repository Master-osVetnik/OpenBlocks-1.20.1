package openblocks;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import openblocks.client.OBClient;
import openblocks.network.OBNetwork;
import openblocks.utility.UtilityContent;
import org.slf4j.Logger;

@Mod(OpenBlocks.MODID)
public class OpenBlocks {
	public static final String MODID = "openblocks";
	public static final Logger LOG = LogUtils.getLogger();

	public OpenBlocks() {
		final IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
		bus.addListener(Config::onConfigEvent);
		OBNetwork.init();
		OBSounds.init();
		UtilityContent.init();
		openblocks.machine.MachineContent.init();
		openblocks.curio.CurioContent.init();
		openblocks.paint.PaintContent.init();
		openblocks.building.BuildingContent.init();
		openblocks.utility.RadioVillager.init(bus);
		OBRegistry.register(bus);
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> OBClient.init(bus));
	}
}
