package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** The range test the cargo search runs on cell centres gives what the hypot comparison gives. */
class RangeCheckTest {
	@Test
	void cellCentresAroundAPointMatchTheHypot() {
		final Random random = new Random(7);
		final float[] ranges = { 0f, 32f, 128f, 256f, 400f, 800f, 1024.5f };
		for (int i = 0; i < 200_000; i++) {
			final float x = (random.nextFloat() * 16000f) - 8000f;
			final float y = (random.nextFloat() * 16000f) - 8000f;
			final float range = ranges[random.nextInt(ranges.length)];
			final int cells = (int) Math.ceil(range / 32f);
			final int dx = random.nextInt((2 * cells) + 1) - cells;
			final int dy = random.nextInt((2 * cells) + 1) - cells;
			final float worldX = (((int) Math.floor(x / 32f)) + dx) * 32f + 16f;
			final float worldY = (((int) Math.floor(y / 32f)) + dy) * 32f + 16f;
			assertEquals(StrictMath.hypot(worldX - x, worldY - y) <= range,
					RangeCheck.withinRange(worldX - x, worldY - y, range), worldX + " " + worldY + " " + x + " " + y);
		}
	}

	@Test
	void pairsOnTheBorderMatchTheHypot() {
		for (int a = -300; a <= 300; a += 3) {
			for (int b = -300; b <= 300; b += 3) {
				final float range = (float) StrictMath.hypot(a, b);
				for (final float r : new float[] { range, Math.nextUp(range), Math.nextDown(range) }) {
					assertEquals(StrictMath.hypot(a, b) <= r, RangeCheck.withinRange(a, b, r), a + " " + b + " " + r);
				}
			}
		}
	}
}
