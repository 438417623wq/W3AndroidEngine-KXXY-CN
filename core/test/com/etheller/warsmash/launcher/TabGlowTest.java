package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The chosen classic tab is gold in its middle and black at its rim. */
class TabGlowTest {
	@Test
	void middleIsLightAndRimIsBlack() {
		final int middle = TabGlow.argb(0, 0);
		assertEquals(112, (middle >> 16) & 0xFF);
		assertEquals(0xFF000000, TabGlow.argb(1, 0));
		assertEquals(0xFF000000, TabGlow.argb(0, -1));
	}

	@Test
	void pixelsFillTheRequestedSize() {
		final int[] pixels = TabGlow.pixels(8, 4);
		assertEquals(32, pixels.length);
		assertTrue(((pixels[(2 * 8) + 4] >> 16) & 0xFF) > ((pixels[0] >> 16) & 0xFF));
	}
}
