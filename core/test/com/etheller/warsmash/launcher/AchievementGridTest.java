package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Summary's achievement tiles keep their corner chips inside the panel. */
class AchievementGridTest {
	@Test
	void roomyPanelKeepsTheDesignSizes() {
		final float[] grid = ProfileLogic.achievementGrid(100, 100, 80, 1000, 2, 0.95f, 15);
		assertEquals(80, grid[1], 0.001f);
		assertEquals(57.6f, grid[0], 0.001f);
	}

	@Test
	void tightPanelShrinksUntilTheLastChipFits() {
		final float edge = 0.95f;
		final float half = 14;
		final float[] grid = ProfileLogic.achievementGrid(447, 150, 85, 540, 2, edge, half);
		final float chipBottom = 447 + grid[1] + (grid[0] * (edge - 0.5f)) + half;
		assertTrue(chipBottom <= 540.01f, "chip bottom " + chipBottom);
		assertTrue(grid[1] < 85);
		assertTrue(grid[0] <= grid[1] * 0.72f + 0.001f);
	}
}
