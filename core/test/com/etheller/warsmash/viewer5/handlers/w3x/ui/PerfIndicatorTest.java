package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.LauncherOptions;
import com.etheller.warsmash.util.FrameSampler;

class PerfIndicatorTest {
	private static FrameSampler sampled() {
		final FrameSampler sampler = new FrameSampler();
		long now = 1_000_000_000L;
		sampler.frame(now);
		while (!sampler.frame(now += 16_000_000L)) {
			// until the first figures
		}
		return sampler;
	}

	@Test
	void fpsModeIsOneShortLine() {
		final String text = PerfIndicator.format(LauncherOptions.PERF_FPS, sampled(), null, new StringBuilder());
		assertTrue(text.matches("FPS: [0-9]+"), text);
	}

	@Test
	void fullModeAddsFrameTimesAndMemory() {
		final String text = PerfIndicator.format(LauncherOptions.PERF_FULL, sampled(), null, new StringBuilder());
		assertTrue(text.contains("Frame: 16.0 ms (max 16.0)"), text);
		assertTrue(text.contains("Heap: "), text);
		assertFalse(text.contains("Temp"), text);
		assertFalse(text.contains("Native"), text);
	}

	@Test
	void fullModeShowsWhatThePlatformKnows() {
		final PerfIndicator.Probe hot = new PerfIndicator.Probe() {
			@Override
			public float temperatureC() {
				return 41.5f;
			}

			@Override
			public int thermalStatus() {
				return 3;
			}

			@Override
			public long nativeBytes() {
				return 300L << 20;
			}
		};
		final String text = PerfIndicator.format(LauncherOptions.PERF_FULL, sampled(), hot, new StringBuilder());
		assertTrue(text.contains("Temp: 41.5 C (thermal 3)"), text);
		assertTrue(text.contains("Native: 300 MB"), text);
	}

	@Test
	void unknownTemperatureIsLeftOut() {
		final PerfIndicator.Probe unknown = new PerfIndicator.Probe() {
			@Override
			public float temperatureC() {
				return Float.NaN;
			}

			@Override
			public int thermalStatus() {
				return -1;
			}

			@Override
			public long nativeBytes() {
				return -1;
			}
		};
		final String text = PerfIndicator.format(LauncherOptions.PERF_FULL, sampled(), unknown, new StringBuilder());
		assertFalse(text.contains("Temp"), text);
		assertEquals(-1, text.indexOf("Native"), text);
	}
}
