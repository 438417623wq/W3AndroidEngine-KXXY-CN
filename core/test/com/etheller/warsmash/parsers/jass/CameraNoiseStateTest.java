package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A shake lasts as long as the script keeps a magnitude on either of its sources, however long that is.
 */
class CameraNoiseStateTest {
	@Test
	void shakesUntilBothSourcesAreZero() {
		final CameraNoiseState noise = new CameraNoiseState();
		assertFalse(noise.isShaking());
		noise.setSource(5f);
		assertTrue(noise.isShaking());
		noise.setTarget(2f);
		noise.setSource(0f);
		assertTrue(noise.isShaking());
		noise.setTarget(0f);
		assertFalse(noise.isShaking());
	}
}
