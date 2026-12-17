package com.etheller.warsmash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GammaOverlayTest {
	@Test
	void middleLeavesThePictureAlone() {
		assertEquals(1f, GammaOverlay.power(50), 0f);
	}

	@Test
	void brightLiftsTheMiddleTonesWithoutClipping() {
		final float power = GammaOverlay.power(100);
		assertTrue(power < 1f);
		final double middle = Math.pow(0.5, power);
		assertTrue((middle > 0.55) && (middle < 0.65), "middle tone " + middle);
		// A lit surface at 0.9 stays below white, where a gain of the same middle lift took it to 1.
		assertTrue(Math.pow(0.9, power) < 0.95);
	}

	@Test
	void darkLowersTheMiddleTones() {
		final float power = GammaOverlay.power(0);
		assertTrue(power > 1f);
		assertEquals(1f, GammaOverlay.power(0) * GammaOverlay.power(100), 0.0001f);
	}

	@Test
	void growsWithTheSlider() {
		for (int i = 1; i <= 100; i++) {
			assertTrue(GammaOverlay.power(i) < GammaOverlay.power(i - 1));
		}
	}
}
