package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.vision.CPlayerFogOfWar;

/** The cells in sight are the same ones the rounded square root gives, and along a row they come first. */
class CSightShapeTest {
	private static boolean reference(final int dx, final int dy, final int sightCells) {
		final int far = Math.max(Math.abs(dx), Math.abs(dy));
		final int near = Math.min(Math.abs(dx), Math.abs(dy));
		if (far > sightCells) {
			return false;
		}
		return Math.floor(Math.sqrt((sightCells * sightCells) - (near * near)) + 0.5) >= far;
	}

	@Test
	void sameCellsAsTheRoundedSquareRoot() {
		for (int sightCells = 0; sightCells <= 160; sightCells++) {
			for (int dx = -sightCells - 2; dx <= (sightCells + 2); dx++) {
				for (int dy = -sightCells - 2; dy <= (sightCells + 2); dy++) {
					assertEquals(reference(dx, dy, sightCells), CPlayerFogOfWar.isInSight(dx, dy, sightCells),
							dx + "," + dy + " of " + sightCells);
				}
			}
		}
	}

	@Test
	void alongARowTheCellsInSightComeFirst() {
		for (int sightCells = 1; sightCells <= 160; sightCells++) {
			for (int y = 1; y <= sightCells; y++) {
				boolean out = false;
				for (int x = 1; x <= sightCells; x++) {
					final boolean in = CPlayerFogOfWar.isInSight(x, y, sightCells);
					if (out) {
						assertFalse(in, x + "," + y + " of " + sightCells);
					}
					out |= !in;
				}
			}
		}
	}
}
