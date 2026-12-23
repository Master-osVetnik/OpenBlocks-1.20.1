package openblocks;

import static openblocks.OBRegistry.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;

public final class OBSounds {
	private OBSounds() {}

	public static final RegistryObject<SoundEvent> BLOCK_ELEVATOR_ACTIVATE = sound("elevator.activate");
	public static final RegistryObject<SoundEvent> BLOCK_GRAVE_ROB = sound("grave.rob");
	public static final RegistryObject<SoundEvent> BLOCK_BEARTRAP_OPEN = sound("beartrap.open");
	public static final RegistryObject<SoundEvent> BLOCK_BEARTRAP_CLOSE = sound("beartrap.close");
	public static final RegistryObject<SoundEvent> BLOCK_CANNON_ACTIVATE = sound("cannon.activate");
	public static final RegistryObject<SoundEvent> BLOCK_TARGET_OPEN = sound("target.open");
	public static final RegistryObject<SoundEvent> BLOCK_TARGET_CLOSE = sound("target.close");
	public static final RegistryObject<SoundEvent> BLOCK_XPBOTTLER_DONE = sound("bottler.signal");
	public static final RegistryObject<SoundEvent> ITEM_CRAYON_PLACE = sound("crayon.place");
	public static final RegistryObject<SoundEvent> ENTITY_LUGGAGE_WALK = sound("luggage.walk");
	public static final RegistryObject<SoundEvent> ENTITY_LUGGAGE_EAT_FOOD = sound("luggage.eat.food");
	public static final RegistryObject<SoundEvent> ENTITY_LUGGAGE_EAT_ITEM = sound("luggage.eat.item");
	public static final RegistryObject<SoundEvent> ITEM_PEDOMETER_USE = sound("pedometer.use");
	public static final RegistryObject<SoundEvent> ITEM_SLIMALYZER_PING = sound("slimalyzer.signal");
	public static final RegistryObject<SoundEvent> ITEM_SQUEEGEE_ACTION = sound("squeegee.use");
	public static final RegistryObject<SoundEvent> PLAYER_WHOOPS = sound("best.feature.ever.fart");
	public static final RegistryObject<SoundEvent> MISC_MOSQUITO = sound("annoying.mosquito");
	public static final RegistryObject<SoundEvent> MISC_ALARM_CLOCK = sound("annoying.alarmclock");
	public static final RegistryObject<SoundEvent> MISC_VIBRATE = sound("annoying.vibrate");
	public static final RegistryObject<SoundEvent> PAGE_TURN = sound("pageturn");

	static void init() {}
}
