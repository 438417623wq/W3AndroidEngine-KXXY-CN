package com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;

/**
 * A missile whose speed is its distance over a zero cast point (0/0) and a missile launched on its own target land at
 * once, where they were launched.
 */
class CProjectileZeroFlightTest {
	private static final class Missile extends CProjectile {
		int hits;

		Missile(final float speed, final float targetX) {
			super(100, 200, speed, new AbilityPointTarget(targetX, 200), false, null);
		}

		@Override
		protected void onHitTarget(final CSimulation game) {
			this.hits++;
		}
	}

	private static CSimulation game() {
		return TestObjects.allocate(CSimulation.class);
	}

	@Test
	void nanSpeedOnItsOwnTargetLandsAtOnce() {
		final Missile missile = new Missile(0f / 0f, 100);
		assertTrue(missile.update(game()));
		assertEquals(1, missile.hits);
		assertEquals(100f, missile.getX());
		assertEquals(200f, missile.getY());
	}

	@Test
	void positiveSpeedOnItsOwnTargetStaysWhereLaunched() {
		final Missile missile = new Missile(900, 100);
		assertTrue(missile.update(game()));
		assertEquals(1, missile.hits);
		assertEquals(100f, missile.getX());
	}
}
