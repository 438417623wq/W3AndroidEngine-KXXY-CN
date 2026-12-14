package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UnitAnimationSpeedTest {
	@Test
	void aScriptsSpeedStaysWhenTheTypeChanges() {
		assertEquals(320f, War3MapRenderController.animationSpeed(320f, 270f));
		assertEquals(0f, War3MapRenderController.animationSpeed(0f, 270f));
	}

	@Test
	void theTypeSpeedStandsWithoutAScriptsSpeed() {
		assertEquals(270f, War3MapRenderController.animationSpeed(null, 270f));
	}
}
