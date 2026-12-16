package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArenaFollowSlotsTest {
	private static final float GAP = ArenaFollowSlots.gap(32, 16);

	private static double distance(final float[] slot, final float x, final float y) {
		return Math.hypot(slot[0] - x, slot[1] - y);
	}

	@Test
	void aFollowerNearTheHeroIsLeftAlone() {
		assertFalse(ArenaFollowSlots.beyondLeash(GAP + 100, GAP));
		assertTrue(ArenaFollowSlots.beyondLeash(GAP + ArenaFollowSlots.LEASH + 1, GAP));
	}

	@Test
	void theFirstFollowerStandsOneGapFromTheHeroOnTheSideItCameFrom() {
		final float[] slot = new float[2];
		ArenaFollowSlots.slot(0, 0, 0, false, -600, 0, GAP, 0, slot);
		assertEquals(GAP, distance(slot, 0, 0), 0.01);
		assertEquals(-GAP, slot[0], 0.01);
	}

	@Test
	void aWalkingHeroKeepsItsFrontFree() {
		final float[] slot = new float[2];
		// The follower is straight ahead of a hero walking east.
		ArenaFollowSlots.slot(0, 0, 0, true, 600, 5, GAP, 0, slot);
		final double angle = Math.atan2(slot[1], slot[0]);
		assertTrue(Math.abs(angle) >= ArenaFollowSlots.FRONT_CONE - 0.001, "angle " + angle);
		assertFalse(ArenaFollowSlots.inLane(0, 0, 0, slot[0], slot[1], 32, 16));
	}

	@Test
	void severalFollowersTakeDifferentPlaces() {
		final float[][] slots = new float[8][2];
		for (int i = 0; i < slots.length; i++) {
			ArenaFollowSlots.slot(0, 0, 0, false, -600, 0, GAP, i, slots[i]);
		}
		for (int a = 0; a < slots.length; a++) {
			for (int b = a + 1; b < slots.length; b++) {
				assertTrue(Math.hypot(slots[a][0] - slots[b][0], slots[a][1] - slots[b][1]) > 20, a + " and " + b);
			}
		}
	}

	@Test
	void aFollowerAheadOfAWalkingHeroIsInItsLane() {
		assertTrue(ArenaFollowSlots.inLane(0, 0, 0, 120, 10, 32, 16));
		assertFalse(ArenaFollowSlots.inLane(0, 0, 0, -120, 10, 32, 16));
		assertFalse(ArenaFollowSlots.inLane(0, 0, 0, 120, 300, 32, 16));
		assertFalse(ArenaFollowSlots.inLane(0, 0, 0, 1000, 0, 32, 16));
	}

	@Test
	void aFollowerStandingInTheLaneIsMovedEvenWhenItsNewPlaceIsNearTheOldOne() {
		final int recent = ArenaFollowSlots.REORDER_STEPS - 1;
		assertFalse(ArenaFollowSlots.keepsOrder(true, 120, true, false, recent, 120), "idle in the lane: a new walk");
		assertTrue(ArenaFollowSlots.keepsOrder(true, 120, true, true, recent, 120), "already walking out: kept");
		assertTrue(ArenaFollowSlots.keepsOrder(true, 120, false, false, recent, 120), "not in the lane: as before");
		assertTrue(ArenaFollowSlots.keepsOrder(true, 120, true, false, recent, 10), "already at its place: kept");
		assertFalse(ArenaFollowSlots.keepsOrder(false, 0, false, false, recent, 0));
	}

	@Test
	void theFollowDistanceScalesTheGapTheLeashAndTheRings() {
		assertEquals(ArenaFollowSlots.gap(32, 16), ArenaFollowSlots.gap(32, 16, 1f), 0f);
		assertEquals(32 + 16 + (ArenaFollowSlots.EDGE_GAP * 2), ArenaFollowSlots.gap(32, 16, 2f), 0.001f);
		assertFalse(ArenaFollowSlots.beyondLeash(GAP + ArenaFollowSlots.LEASH + 1, GAP, 2f));
		assertTrue(ArenaFollowSlots.beyondLeash(GAP + (ArenaFollowSlots.LEASH * 2) + 1, GAP, 2f));
		final float[] usual = new float[2];
		final float[] wide = new float[2];
		ArenaFollowSlots.slot(0, 0, 0, false, -600, 0, GAP, ArenaFollowSlots.RING_SIZE, usual);
		ArenaFollowSlots.slot(0, 0, 0, false, -600, 0, GAP, ArenaFollowSlots.RING_SIZE, 1f, wide);
		assertEquals(usual[0], wide[0], 0f);
		assertEquals(usual[1], wide[1], 0f);
		ArenaFollowSlots.slot(0, 0, 0, false, -600, 0, GAP, ArenaFollowSlots.RING_SIZE, 2f, wide);
		assertEquals(GAP + (2 * ArenaFollowSlots.RING_STEP), distance(wide, 0, 0), 0.01);
	}
}
