package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;

class CGroupMoveTest {
	// A build order takes no formation slots, so the units can stand in as nulls and the action decides who accepts.
	private static final int BUILD_ORDER = 1751674741;

	private static List<CUnit> units(final int count) {
		return new ArrayList<>(Arrays.asList(new CUnit[count]));
	}

	@Test
	void anOrderIsAcceptedWhenOneUnitAcceptsIt() {
		final int[] calls = new int[1];
		final boolean result = CGroupMove.order(null, units(3), BUILD_ORDER, 10f, 20f, (unit, x, y) -> {
			calls[0]++;
			return calls[0] == 2;
		});
		assertTrue(result);
		assertEquals(3, calls[0]);
	}

	@Test
	void anOrderNoUnitAcceptsIsRefused() {
		assertFalse(CGroupMove.order(null, units(3), BUILD_ORDER, 10f, 20f, (unit, x, y) -> false));
	}

	@Test
	void everyUnitGetsThePoint() {
		final List<float[]> points = new ArrayList<>();
		CGroupMove.order(null, units(2), BUILD_ORDER, 10f, 20f, (unit, x, y) -> points.add(new float[] { x, y }));
		assertEquals(2, points.size());
		assertEquals(10f, points.get(1)[0]);
		assertEquals(20f, points.get(1)[1]);
	}

	@Test
	void anEmptyGroupKeepsItsResult() {
		assertTrue(CGroupMove.order(null, units(0), BUILD_ORDER, 0f, 0f, (unit, x, y) -> false));
	}
}
