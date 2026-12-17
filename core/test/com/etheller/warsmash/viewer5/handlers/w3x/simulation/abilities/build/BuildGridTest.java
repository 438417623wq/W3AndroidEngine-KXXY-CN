package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.build;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Where a structure's centre goes on the build grid for its pathing map size. */
class BuildGridTest {
	@Test
	void evenHalvesSitOnTheGrid() {
		assertEquals(960f, AbstractCAbilityBuild.roundToBuildGrid(1008f, 4));
		assertEquals(-64f, AbstractCAbilityBuild.roundToBuildGrid(-100f, 8));
		assertEquals(0f, AbstractCAbilityBuild.roundToBuildGrid(-63f, 16));
	}

	@Test
	void oddHalvesSitHalfAStepAwayFromZero() {
		assertEquals(992f, AbstractCAbilityBuild.roundToBuildGrid(1008f, 2));
		assertEquals(-864f, AbstractCAbilityBuild.roundToBuildGrid(-890f, 6));
		assertEquals(-32f, AbstractCAbilityBuild.roundToBuildGrid(-10f, 6));
	}

	@Test
	void oddCellCountsSitOnACellCentre() {
		assertEquals(80f, AbstractCAbilityBuild.roundToBuildGrid(100f, 1));
		assertEquals(-80f, AbstractCAbilityBuild.roundToBuildGrid(-100f, 1));
		assertEquals(112f, AbstractCAbilityBuild.roundToBuildGrid(100f, 3));
		assertEquals(-112f, AbstractCAbilityBuild.roundToBuildGrid(-100f, 3));
		assertEquals(80f, AbstractCAbilityBuild.roundToBuildGrid(100f, 5));
	}
}
