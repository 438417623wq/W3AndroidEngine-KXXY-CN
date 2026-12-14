package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** The range check returns what the centre-to-centre distance comparison returns, for every input. */
class GroupRangeCheckTest {
	private static boolean reference(final float dx, final float dy, final float radius) {
		return StrictMath.hypot(dx, dy) <= radius;
	}

	@Test
	void matchesHypotOnRandomValues() {
		final Random random = new Random(1129);
		for (int i = 0; i < 4_000_000; i++) {
			final float radius = (i % 7 == 0) ? (float) (random.nextInt(2000)) : random.nextFloat() * 2500f;
			final float dx = (random.nextFloat() - 0.5f) * 2f * radius * 1.2f;
			final float dy = (random.nextFloat() - 0.5f) * 2f * radius * 1.2f;
			assertEquals(reference(dx, dy, radius), GroupNatives.withinRange(dx, dy, radius), dx + " " + dy + " " + radius);
		}
	}

	@Test
	void matchesHypotAtTheBorder() {
		final Random random = new Random(7);
		for (int i = 0; i < 2_000_000; i++) {
			final float radius = 1f + random.nextInt(4000) + random.nextFloat();
			final double angle = random.nextDouble() * Math.PI * 2;
			final float dx = (float) (Math.cos(angle) * radius);
			final float dy = (float) (Math.sin(angle) * radius);
			for (int k = -2; k <= 2; k++) {
				float x = dx;
				float y = dy;
				for (int s = 0; s < Math.abs(k); s++) {
					x = (k < 0) ? Math.nextDown(x) : Math.nextUp(x);
				}
				assertEquals(reference(x, y, radius), GroupNatives.withinRange(x, y, radius), x + " " + y + " " + radius);
			}
		}
	}

	@Test
	void matchesHypotOnAxesAndSpecialValues() {
		final float[] values = { 0f, -0f, 1f, -1f, 0.5f, 512f, -512f, 1e-30f, 1e30f, Float.MAX_VALUE,
				Float.MIN_VALUE, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN, 3f, 4f, 5f,
				-5f, 300f, 4096f };
		for (final float dx : values) {
			for (final float dy : values) {
				for (final float radius : values) {
					assertEquals(reference(dx, dy, radius), GroupNatives.withinRange(dx, dy, radius),
							dx + " " + dy + " " + radius);
				}
			}
		}
	}
}
