package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class CUnitPlacementSpiralTest {
	@Test
	void aSpiralWithNoFreeCellGivesNothing() {
		assertNull(CUnitPlacement.firstFreeCellBeyond(100f, 100f, 1, (x, y) -> false));
		assertNull(CUnitPlacement.firstFreeCellBeyond(100f, 100f, 0, (x, y) -> false));
	}

	@Test
	void theCellsRoundThePointAreSkipped() {
		// Point in the cell at 96,96; with skipCells 1 the first cell outside the 3x3 block is one west and two south.
		assertArrayEquals(new float[] { 96f - 32f + 16f, 96f - 64f + 16f },
				CUnitPlacement.firstFreeCellBeyond(100f, 100f, 1, (x, y) -> true));
	}

	@Test
	void theFirstFreeCellOfTheSpiralIsTaken() {
		assertArrayEquals(new float[] { 96f + 16f, 96f - 32f + 16f },
				CUnitPlacement.firstFreeCellBeyond(100f, 100f, 0, (x, y) -> !((x == 96f) && (y == 96f))));
	}
}
