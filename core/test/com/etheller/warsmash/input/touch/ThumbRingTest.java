package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThumbRingTest {
	private static ThumbRing ring() {
		final ThumbRing ring = new ThumbRing(10f);
		ring.place(200, 500, 100);
		return ring;
	}

	@Test
	void theRingTakesFingersOnItAndAQuarterRadiusBeyondItsEdge() {
		final ThumbRing ring = ring();
		assertTrue(ring.contains(200, 500));
		assertTrue(ring.contains(200 + 100, 500));
		assertTrue(ring.contains(200 + 124, 500));
		assertFalse(ring.contains(200 + 130, 500));
		assertFalse(ring.contains(200, 500 - 130));
	}

	@Test
	void aFingerInTheMiddleGivesNoPush() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 0);
		ring.move(205, 504);
		assertEquals(0f, ring.right(), 0f);
		assertEquals(0f, ring.up(), 0f);
	}

	@Test
	void theLeanIsMeasuredFromWhereTheThumbLandedNotFromTheMiddle() {
		final ThumbRing ring = ring();
		ring.down(0, 280, 520, 0);
		ring.move(284, 517);
		assertEquals(0f, ring.right(), 0f);
		assertEquals(0f, ring.up(), 0f);
		assertEquals(204f, ring.knobX(), 0.001f);
		assertEquals(497f, ring.knobY(), 0.001f);
		ring.move(180, 520);
		assertEquals(-1f, ring.right(), 0.001f);
		assertEquals(0f, ring.up(), 0.001f);
	}

	@Test
	void theFingerLeansTheCameraTheWayItLeansAndUpIsUp() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 0);
		ring.move(300, 500);
		assertEquals(1f, ring.right(), 0.001f);
		assertEquals(0f, ring.up(), 0.001f);
		ring.move(200, 400);
		assertEquals(0f, ring.right(), 0.001f);
		assertEquals(1f, ring.up(), 0.001f);
		ring.move(200, 600);
		assertEquals(-1f, ring.up(), 0.001f);
		ring.move(100, 500);
		assertEquals(-1f, ring.right(), 0.001f);
	}

	@Test
	void theCurveIsSoftNearTheMiddleAndFullAtTheEdge() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 0);
		ring.move(250, 500);
		final float half = ring.right();
		assertTrue(half > 0.2f && half < 0.4f, "half way: " + half);
		ring.move(400, 500);
		assertEquals(1f, ring.right(), 0.001f);
		ring.move(200 + 12, 500);
		assertEquals(0f, ring.right(), 0f);
	}

	@Test
	void aDiagonalLeanIsNotFasterThanOneAlongAnAxis() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 0);
		ring.move(300, 400);
		final float x = ring.right();
		final float y = ring.up();
		assertTrue(Math.sqrt((x * x) + (y * y)) <= 1.001);
	}

	@Test
	void aShortTouchThatDoesNotMoveIsATap() {
		final ThumbRing ring = ring();
		ring.down(0, 210, 500, 1000);
		assertFalse(ring.pushes(1100));
		assertTrue(ring.up(212, 501, 1200));
		assertFalse(ring.isHeld());
	}

	@Test
	void aDragOrAHoldIsNoTapAndPushes() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 1000);
		ring.move(260, 500);
		assertTrue(ring.pushes(1010));
		assertFalse(ring.up(260, 500, 1100));
		ring.down(0, 200, 500, 2000);
		assertFalse(ring.pushes(2200));
		assertTrue(ring.pushes(2300));
		assertFalse(ring.up(200, 500, 2300));
	}

	@Test
	void aTouchThatMovedAndCameBackIsStillNoTap() {
		final ThumbRing ring = ring();
		ring.down(0, 200, 500, 1000);
		ring.move(280, 500);
		ring.move(200, 500);
		assertFalse(ring.up(200, 500, 1100));
	}

	@Test
	void cancelLetsGoWithoutATap() {
		final ThumbRing ring = ring();
		ring.down(3, 200, 500, 0);
		assertEquals(3, ring.pointerId());
		ring.cancel();
		assertFalse(ring.isHeld());
		assertEquals(-1, ring.pointerId());
	}

	@Test
	void theDeadZoneSettingMovesWhereTheThumbStartsToPush() {
		final ThumbRing ring = ring();
		ring.setDeadZone(0.3f);
		ring.down(0, 200, 500, 0);
		ring.move(200 + 20, 500);
		assertEquals(0f, ring.right(), 0f);
		ring.setDeadZone(0f);
		assertTrue(ring.right() > 0f);
		ring.move(200 + 100, 500);
		assertEquals(1f, ring.right(), 0.001f);
	}
}
