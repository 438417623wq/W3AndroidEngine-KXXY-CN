package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeroArenaBarTest {
	@Test
	void withoutFramesTheLayoutLineStays() {
		assertEquals(0.57f, HeroArenaBar.topEdge(0.57f, Float.NaN, 0.003f), 0f);
	}

	@Test
	void framesAboveTheLineLeaveIt() {
		assertEquals(0.57f, HeroArenaBar.topEdge(0.57f, 0.59f, 0.003f), 0f);
	}

	@Test
	void framesBelowTheLinePushTheWingsUnderThem() {
		assertEquals(0.557f, HeroArenaBar.topEdge(0.57f, 0.56f, 0.003f), 1e-6f);
	}
}
