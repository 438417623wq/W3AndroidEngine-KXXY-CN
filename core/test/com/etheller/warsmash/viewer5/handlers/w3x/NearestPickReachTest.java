package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class NearestPickReachTest {
	@Test
	void aUnitWithinTheFingerReachIsNeverPassedOver() {
		final Random random = new Random(21);
		int taken = 0;
		for (int i = 0; i < 2_000_000; i++) {
			final float scale = 20 + (random.nextFloat() * 400);
			final float radius = scale / 2;
			final float tolerance = random.nextFloat() * 120;
			final float range = (random.nextInt(4) == 0) ? 1000000 : 400;
			final float dx = (random.nextFloat() - 0.5f) * range;
			final float dy = (random.nextFloat() - 0.5f) * range;
			final float gap = (float) Math.hypot(dx, dy) - radius;
			if (gap <= tolerance) {
				taken++;
				assertFalse(MapViewerSelection.farBeyondReach(dx, dy, radius + tolerance), dx + " " + dy);
			}
		}
		assertTrue(taken > 100000);
	}

	@Test
	void aTreeWithinItsWidenedCircleIsNeverPassedOver() {
		final Random random = new Random(22);
		int taken = 0;
		for (int i = 0; i < 2_000_000; i++) {
			final float radius = (random.nextFloat() * 90) + (random.nextFloat() * 120);
			final float dx = (random.nextFloat() - 0.5f) * 500;
			final float dy = (random.nextFloat() - 0.5f) * 500;
			final float distance = (dx * dx) + (dy * dy);
			if (distance <= (radius * radius)) {
				taken++;
				assertFalse(MapViewerSelection.farBeyondReach(dx, dy, radius), dx + " " + dy);
			}
		}
		assertTrue(taken > 100000);
	}

	@Test
	void aPointOnTheEdgeAndFarAwayAreTold() {
		assertFalse(MapViewerSelection.farBeyondReach(30, 40, 50));
		assertFalse(MapViewerSelection.farBeyondReach(0, 0, 0));
		assertTrue(MapViewerSelection.farBeyondReach(1000, 1000, 50));
		assertFalse(MapViewerSelection.farBeyondReach(Float.NaN, 3, 50));
	}
}
