package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Blight shapes by radius in tiles, as measured on 1.29 (tile counts and row widths of SetBlight).
 */
class CBlightShapeTest {
	private static int tiles(final int[] rows) {
		int count = 0;
		for (int row = 0; row < (rows.length / 2); row++) {
			count += (rows[(row * 2) + 1] - rows[row * 2]) + 1;
		}
		return count;
	}

	@Test
	void tileCounts() {
		final int[] expected = { 4, 4, 22, 52, 80, 120, 156, 208, 256, 316 };
		for (int radius = 0; radius < expected.length; radius++) {
			assertEquals(expected[radius], tiles(CBlight.shapeRows(radius)), "radius " + radius);
		}
	}

	@Test
	void twoTileShapeReachesFurtherTowardMinusX() {
		assertArrayEquals(new int[] { -1, 0, -2, 1, -3, 1, -3, 1, -2, 1, -1, 0 }, CBlight.shapeRows(2));
	}

	@Test
	void circleRowsAreSymmetric() {
		final int[] rows = CBlight.shapeRows(7);
		final int[] widths = { 6, 10, 12, 14, 14, 16, 16, 16, 16, 16, 16, 14, 14, 12, 10, 6 };
		for (int row = 0; row < widths.length; row++) {
			assertEquals(widths[row], (rows[(row * 2) + 1] - rows[row * 2]) + 1, "row " + row);
			assertEquals(-rows[row * 2], rows[(row * 2) + 1] + 1, "row " + row);
		}
	}

	@Test
	void radiusRoundsToNearestTile() {
		assertEquals(1, CBlight.getBlightCornerRadius(190));
		assertEquals(2, CBlight.getBlightCornerRadius(192));
		assertEquals(2, CBlight.getBlightCornerRadius(310));
		assertEquals(3, CBlight.getBlightCornerRadius(340));
		assertEquals(7, CBlight.getBlightCornerRadius(880));
	}
}
