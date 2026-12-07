package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThumbRingViewTest {
	@Test
	void theHeroIconIsCutToACircleWithItsPictureTurningWithIt() {
		final float[] fan = new float[32 * 20];
		ThumbRingView.fillFan(fan, 100f, 50f, 10f, 1f, 0.46f);
		for (int quad = 0; quad < 32; quad++) {
			for (int corner = 0; corner < 4; corner++) {
				final int at = (quad * 20) + (corner * 5);
				final float dx = fan[at] - 100f;
				final float dy = fan[at + 1] - 50f;
				assertTrue(Math.sqrt((dx * dx) + (dy * dy)) <= 10.001f);
				final float du = fan[at + 3] - 0.5f;
				final float dv = fan[at + 4] - 0.5f;
				assertTrue(Math.sqrt((du * du) + (dv * dv)) <= 0.4601f);
				// the picture's top is the circle's top
				assertEquals(Math.signum(dy), -Math.signum(dv), 0f);
			}
		}
	}

	private static float[] direction(final float dx, final float dy, final double yawDegrees) {
		// A camera that looks to the north at yaw 0 and turns to the left: right and forward on the ground.
		final double yaw = Math.toRadians(yawDegrees);
		final float forwardX = (float) -Math.sin(yaw);
		final float forwardY = (float) Math.cos(yaw);
		final float[] out = new float[2];
		ThumbRingView.screenDirection(dx, dy, forwardY, -forwardX, forwardX, forwardY, forwardX, forwardY, out);
		return out;
	}

	@Test
	void theHeroLiesTowardsItsSideOfTheViewWhateverTheDistance() {
		for (final float far : new float[] { 300f, 1e6f }) {
			final float[] north = direction(0, far, 0);
			assertEquals(0f, north[0], far * 1e-5f);
			assertTrue(north[1] > 0);
			final float[] east = direction(far, 0, 0);
			assertTrue(east[0] > 0);
			assertEquals(0f, east[1], far * 1e-5f);
			final float[] south = direction(0, -far, 0);
			assertTrue(south[1] < 0);
			final float[] west = direction(-far, 0, 0);
			assertTrue(west[0] < 0);
			final float[] northEast = direction(far, far, 0);
			assertTrue(northEast[0] > 0);
			assertTrue(northEast[1] > 0);
			assertEquals(northEast[0], northEast[1], far * 1e-5f);
		}
	}

	@Test
	void aTurnedCameraTurnsTheDirectionWithIt() {
		// Turned 90 degrees to the left it looks west: the north is on its right, the west ahead.
		final float[] north = direction(0, 100, 90);
		assertTrue(north[0] > 0);
		assertEquals(0f, north[1], 1e-3f);
		final float[] west = direction(-100, 0, 90);
		assertTrue(west[1] > 0);
		assertEquals(0f, west[0], 1e-3f);
		final float[] east = direction(100, 0, 90);
		assertTrue(east[1] < 0);
		final float[] northEast = direction(100, 100, 90);
		assertTrue(northEast[0] > 0);
		assertTrue(northEast[1] < 0);
	}

	@Test
	void aCameraLookingAlongTheGroundUsesItsForwardAsUp() {
		final float[] out = new float[2];
		ThumbRingView.screenDirection(0, 50, 1, 0, 0, 0, 0, 1, out);
		assertEquals(50f, out[1], 1e-4f);
	}
}
