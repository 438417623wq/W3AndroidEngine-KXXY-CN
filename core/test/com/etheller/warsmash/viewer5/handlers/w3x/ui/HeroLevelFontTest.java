package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeroLevelFontTest {
	// A face whose digits are 0.7 of the pixel size tall and 0.55 wide.
	private static final int PROBE = 64;
	private static final float HEIGHT = 44.8f;
	private static final float WIDTH1 = 30f;
	private static final float WIDTH2 = 66f;

	@Test
	void oneDigitFillsTheBoxHeight() {
		for (final float side : new float[] { 16, 32 }) {
			final int pixels = MeleeUITooltips.levelFontPixels(PROBE, HEIGHT, WIDTH1, side);
			final float digitHeight = (HEIGHT * pixels) / PROBE;
			assertEquals(side * 0.92f, digitHeight, side * 0.06f);
		}
	}

	@Test
	void wideNumbersShrinkToTheBoxWidth() {
		final int one = MeleeUITooltips.levelFontPixels(PROBE, HEIGHT, WIDTH1, 16);
		final int two = MeleeUITooltips.levelFontPixels(PROBE, HEIGHT, WIDTH2, 16);
		assertTrue(two < one);
		assertTrue(((WIDTH2 * two) / PROBE) <= 16 * 0.98f + 0.5f);
	}

	@Test
	void unmeasurableFacesFallBack() {
		assertEquals(11, MeleeUITooltips.levelFontPixels(PROBE, 0, 0, 16));
	}
}
