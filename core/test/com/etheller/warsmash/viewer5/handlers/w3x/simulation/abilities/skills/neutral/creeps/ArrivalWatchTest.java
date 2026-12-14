package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArrivalWatchTest {
	private static void look(final ArrivalWatch watch, final int... handles) {
		watch.beginLook();
		for (final int handle : handles) {
			watch.record(handle);
		}
		watch.endLook();
	}

	private static int[] handles(final int count, final int first) {
		final int[] handles = new int[count];
		for (int i = 0; i < count; i++) {
			// descending, so the order they are met in is not the order they are kept in
			handles[i] = first + ((count - 1 - i) * 7);
		}
		return handles;
	}

	@Test
	void twentyEnemiesInReachAreAllRememberedAndOnlyTheNewcomerIsNew() {
		final ArrivalWatch watch = new ArrivalWatch();
		assertFalse(watch.isStarted());
		final int[] enemies = handles(20, 100);
		look(watch, enemies);
		assertTrue(watch.isStarted());
		assertEquals(20, watch.size());

		for (final int enemy : enemies) {
			assertTrue(watch.wasSeen(enemy), "enemy " + enemy);
		}
		assertFalse(watch.wasSeen(5000));

		// the same twenty and one that walked in
		final int[] withNewcomer = new int[21];
		System.arraycopy(enemies, 0, withNewcomer, 0, 20);
		withNewcomer[20] = 5000;
		int arrived = 0;
		for (final int enemy : withNewcomer) {
			if (!watch.wasSeen(enemy)) {
				arrived++;
				assertEquals(5000, enemy);
			}
		}
		assertEquals(1, arrived);
		look(watch, withNewcomer);
		assertEquals(21, watch.size());
		assertTrue(watch.wasSeen(5000));
	}

	@Test
	void whatIsKeptDoesNotDependOnTheOrderTheEnemiesWereMetIn() {
		final int[] enemies = handles(40, 3);
		final int[] reversed = new int[enemies.length];
		for (int i = 0; i < enemies.length; i++) {
			reversed[i] = enemies[enemies.length - 1 - i];
		}
		final ArrivalWatch forward = new ArrivalWatch();
		final ArrivalWatch backward = new ArrivalWatch();
		look(forward, enemies);
		look(backward, reversed);
		for (int handle = 0; handle < 400; handle++) {
			assertEquals(forward.wasSeen(handle), backward.wasSeen(handle), "handle " + handle);
		}
	}

	@Test
	void anEnemyThatLeftReachIsNewWhenItComesBack() {
		final ArrivalWatch watch = new ArrivalWatch();
		look(watch, 10, 20, 30);
		look(watch, 10, 30);
		assertFalse(watch.wasSeen(20));
		assertTrue(watch.wasSeen(10));
	}

	@Test
	void aFightThatEndsStartsTheNextWithALookThatOnlyRemembers() {
		final ArrivalWatch watch = new ArrivalWatch();
		look(watch, 1, 2, 3);
		watch.reset();
		assertFalse(watch.isStarted());
		assertEquals(0, watch.size());
		assertFalse(watch.wasSeen(1));
	}
}
