package openblocks.utility;

/** Variômetro (bipe conforme a velocidade vertical); só existe de verdade no cliente. */
public interface IVarioController {
	IVarioController NULL = new IVarioController() {
		@Override
		public void setFrequencies(double toneFrequency, double beepFrequency) {}

		@Override
		public void keepAlive() {}

		@Override
		public void kill() {}

		@Override
		public boolean isValid() {
			return false;
		}

		@Override
		public void release() {}
	};

	void setFrequencies(double toneFrequency, double beepFrequency);

	void keepAlive();

	void kill();

	boolean isValid();

	void release();
}
