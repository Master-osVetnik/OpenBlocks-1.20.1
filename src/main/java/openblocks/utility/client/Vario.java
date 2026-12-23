package openblocks.utility.client;

import openblocks.utility.IVarioController;

/** Liga e desliga o variômetro; um vigia corta o som se o jogo parar de atualizar. */
public final class Vario {
	private static final int WATCHDOG_PERIOD = 1000 / 20;
	private static final int WATCHDOG_TIMEOUT_TICKS = 10;
	private static final int VOL_MIN = 2;
	private static final int VOL_MAX = 20;

	public static final Vario INSTANCE = new Vario();

	private final BeepGenerator beeper = new BeepGenerator();
	private int volume = 8;
	private volatile boolean enabled;
	private IVarioController active = IVarioController.NULL;
	private Watchdog watchdog;

	private Vario() {
		changeVolume(0);
	}

	private class Controller implements IVarioController {
		private boolean valid = true;

		@Override
		public void setFrequencies(double tone, double beep) {
			if (valid) beeper.setFrequencies(tone, beep);
		}

		@Override
		public void keepAlive() {
			if (!valid || !enabled) return;
			if (watchdog == null || !watchdog.isAlive() || !watchdog.active) {
				watchdog = new Watchdog();
				watchdog.start();
			} else watchdog.missedTicks = 0;
		}

		@Override
		public void kill() {
			if (valid && watchdog != null) watchdog.active = false;
		}

		@Override
		public boolean isValid() {
			return valid;
		}

		@Override
		public void release() {
			valid = false;
		}
	}

	private class Watchdog extends Thread {
		private volatile boolean active = true;
		private volatile int missedTicks;

		Watchdog() {
			super("OpenBlocks vario watchdog");
			setDaemon(true);
		}

		@Override
		public void run() {
			try {
				while (active && enabled && missedTicks++ <= WATCHDOG_TIMEOUT_TICKS) {
					if (!beeper.isRunning()) beeper.start();
					Thread.sleep(WATCHDOG_PERIOD);
				}
			} catch (InterruptedException e) {
				// encerrando
			} finally {
				active = false;
				beeper.stop();
			}
		}
	}

	public void changeVolume(int delta) {
		volume = Math.max(VOL_MIN, Math.min(VOL_MAX, volume + delta));
		beeper.setVolume(volume << 8);
	}

	public void toggle() {
		enabled = !enabled;
	}

	public IVarioController acquire() {
		if (active.isValid()) active.release();
		return active = new Controller();
	}
}
