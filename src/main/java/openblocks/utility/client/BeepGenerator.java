package openblocks.utility.client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import openblocks.OpenBlocks;

/** Sintetizador de tom/bipe do variômetro. */
class BeepGenerator {
	private static final int SAMPLE_RATE = 44100;
	private static final int SAMPLES_PER_BUFFER = SAMPLE_RATE / 8;
	private static final int BYTES_PER_SAMPLE = 2;
	private static final int BYTES_PER_BUFFER = BYTES_PER_SAMPLE * SAMPLES_PER_BUFFER;
	private static final double BUFFER_DURATION = (double)SAMPLES_PER_BUFFER / SAMPLE_RATE;
	private static final double MAX_FREQUENCY_CHANGE = 50.0;
	private static final byte[] ZERO_BUFFER = new byte[BYTES_PER_BUFFER];

	private final byte[] scratch = new byte[BYTES_PER_BUFFER];
	private volatile int volume = 2560;
	private double wavePhase;
	private int beepPhase;
	private double toneFrequency;
	private volatile double targetToneFrequency;
	private volatile int samplesPerBeep;
	private WriterThread writer;

	private class WriterThread extends Thread {
		private final SourceDataLine line;
		private volatile boolean running = true;

		WriterThread(SourceDataLine line) {
			super("OpenBlocks vario");
			this.line = line;
			setDaemon(true);
		}

		@Override
		public void run() {
			line.start();
			try {
				while (running) {
					if (line.available() >= SAMPLES_PER_BUFFER) writeSample(line);
					Thread.sleep(100); // precisa ser menor que BUFFER_DURATION
				}
			} catch (InterruptedException e) {
				// encerrando
			} finally {
				running = false;
				line.close();
			}
		}
	}

	synchronized void start() {
		wavePhase = 0;
		beepPhase = 0;
		if (isRunning()) return;
		final AudioFormat format = new AudioFormat(SAMPLE_RATE, 8 * BYTES_PER_SAMPLE, 1, true, true);
		try {
			final SourceDataLine line = AudioSystem.getSourceDataLine(format);
			line.open(format, SAMPLE_RATE);
			writer = new WriterThread(line);
			writer.start();
		} catch (LineUnavailableException | IllegalArgumentException e) {
			OpenBlocks.LOG.warn("Não foi possível abrir o áudio do variômetro", e);
		}
	}

	synchronized void stop() {
		if (writer != null) writer.running = false;
		setFrequencies(0, 0);
	}

	synchronized boolean isRunning() {
		return writer != null && writer.isAlive() && writer.running;
	}

	void setFrequencies(double tone, double beep) {
		targetToneFrequency = tone;
		samplesPerBeep = beep == 0? 0 : (int)(SAMPLE_RATE / beep);
	}

	void setVolume(int volume) {
		this.volume = volume;
	}

	private void writeSample(SourceDataLine line) {
		final double target = targetToneFrequency;
		final double from;
		if (toneFrequency == 0 || target == 0) from = toneFrequency = target;
		else {
			from = toneFrequency;
			toneFrequency += Mth.clamp(target - toneFrequency, -MAX_FREQUENCY_CHANGE, MAX_FREQUENCY_CHANGE);
		}
		final byte[] buffer = generate(from, toneFrequency);
		line.write(buffer, 0, buffer.length);
	}

	private static double phase(double phase0, double f0, double k, double t) {
		return phase0 + 2.0 * Math.PI * (f0 + k / 2.0 * t) * t;
	}

	private byte[] generate(double f0, double f1) {
		final float master = Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER);
		if (f0 == 0 && f1 == 0 || master == 0) return ZERO_BUFFER;
		final float amplitude = Math.max(volume * master, 2);
		final double k = (f1 - f0) / BUFFER_DURATION;
		final int perBeep = samplesPerBeep;
		for (int i = 0; i < SAMPLES_PER_BUFFER; i++) {
			final boolean silent = perBeep != 0 && beepPhase >= perBeep;
			final short v = silent? 0 : (short)(amplitude * Math.sin(phase(wavePhase, f0, k, (double)i / SAMPLE_RATE)));
			scratch[2 * i] = (byte)(v >> 8);
			scratch[2 * i + 1] = (byte)v;
			if (perBeep != 0 && beepPhase++ >= 2 * perBeep) beepPhase = 0;
		}
		wavePhase = phase(wavePhase, f0, k, BUFFER_DURATION) % (2 * Math.PI);
		return scratch;
	}
}
