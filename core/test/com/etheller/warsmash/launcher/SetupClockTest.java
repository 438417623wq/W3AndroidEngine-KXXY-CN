package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The bar of a setup window: unmeasured work fills towards a limit, measured work carries on from it, never back. */
class SetupClockTest {
	@Test
	void unmeasuredWorkStaysBelowItsLimitAndStartsAtNothing() {
		final SetupClock clock = new SetupClock();
		final double first = clock.fraction("check", -1, 0.3, 4);
		assertTrue(first >= 0);
		assertTrue(first < 0.05);
		assertTrue(clock.fraction("check", -1, 0.3, 4) < 0.3);
	}

	@Test
	void measuredWorkFillsTheRestAndTheBarNeverGoesBack() {
		final SetupClock clock = new SetupClock();
		assertEquals(0.3, clock.fraction("check", 0, 0.3, 4), 1e-9);
		assertEquals(0.65, clock.fraction("check", 0.5, 0.3, 4), 1e-9);
		assertEquals(0.65, clock.fraction("check", -1, 0.3, 4), 1e-9);
		assertEquals(1, clock.fraction("check", 1, 0.3, 4), 1e-9);
	}

	@Test
	void aNewStageOrAResetStartsAgain() {
		final SetupClock clock = new SetupClock();
		clock.fraction("a", 1, 0.3, 4);
		assertTrue(clock.fraction("b", -1, 0.3, 4) < 0.05);
		clock.fraction("b", 1, 0.3, 4);
		clock.reset();
		assertTrue(clock.fraction("b", -1, 0.3, 4) < 0.05);
	}
}
