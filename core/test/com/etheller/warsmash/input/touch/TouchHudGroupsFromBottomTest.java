package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TouchHudGroupsFromBottomTest {
	@Test
	void columnStartsOnTheConsoleAtTheRightEdge() {
		final float[] out = new float[4];
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.5f, 0.5f, out);
		assertEquals(0.13f, out[1], 0f);
		assertEquals(0.37f, out[3], 1e-6f);
		assertEquals(0.8f - TouchHudGeometry.GROUP_GAP, out[0] + out[2], 1e-6f);
	}

	@Test
	void aLowerLimitShortensTheColumnButKeepsTheButtonSize() {
		final float[] tall = new float[4];
		final float[] low = new float[4];
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.5f, 0.5f, tall);
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.3f, 0.5f, low);
		assertEquals(tall[2], low[2], 0f);
		assertTrue(low[3] < tall[3]);
	}

	@Test
	void aLimitBelowOneButtonStillHoldsOne() {
		final float[] out = new float[4];
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.1f, 0.5f, out);
		assertEquals(out[2], out[3], 0f);
	}

	@Test
	void onTheStripBesideTheConsoleTheColumnStillStartsOnTheConsoleTop() {
		final float[] on = new float[4];
		final float[] beside = new float[4];
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.5f, 0.5f, on);
		TouchHudGeometry.groupsFromBottom(0.96f, 0.13f, 0.5f, 0.5f, beside);
		assertEquals(0.13f, beside[1], 0f);
		assertEquals(on[2], beside[2], 0f);
		assertEquals(on[3], beside[3], 1e-6f);
		assertEquals(0.96f - TouchHudGeometry.GROUP_GAP, beside[0] + beside[2], 1e-6f);
	}

	@Test
	void aFullColumnStillFits() {
		final float[] out = new float[4];
		TouchHudGeometry.groupsFromBottom(0.8f, 0.13f, 0.5f, 0.5f, out);
		final float full = TouchHudGeometry.groupFullSize(0.37f);
		assertEquals(full * TouchHudGeometry.GROUP_SIZE_FACTOR, out[2], 1e-6f);
		final int rows = TouchHudGeometry.GROUP_SLOTS + 1;
		final float crowded = TouchHudGeometry.groupRowSize(out[2], out[3], TouchHudGeometry.GROUP_GAP, rows);
		assertTrue(((crowded * rows) + (TouchHudGeometry.GROUP_GAP * (rows - 1))) <= (out[3] + 1e-6f));
	}
}
