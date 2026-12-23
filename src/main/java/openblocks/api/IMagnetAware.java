package openblocks.api;

/** Entidade que decide se o imã do guindaste pode soltá-la agora. */
public interface IMagnetAware {
	boolean canRelease();
}
