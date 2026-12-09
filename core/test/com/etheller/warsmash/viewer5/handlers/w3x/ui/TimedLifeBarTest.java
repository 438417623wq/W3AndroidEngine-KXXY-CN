package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class TimedLifeBarTest {
	@Test
	public void fractionIsTheShareOfTheDurationLeft() {
		assertEquals(0.25f, TimedLifeBar.fraction(5f, 20f));
	}

	@Test
	public void noDurationGivesAnEmptyBarNotNaN() {
		assertEquals(0f, TimedLifeBar.fraction(0f, 0f));
		assertEquals(0f, TimedLifeBar.fraction(3f, 0f));
	}
}
