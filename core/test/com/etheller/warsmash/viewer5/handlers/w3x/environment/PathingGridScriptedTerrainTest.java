package com.etheller.warsmash.viewer5.handlers.w3x.environment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;

/** The scripted-terrain query against a scan of every cell around the point, over random grids and script changes. */
class PathingGridScriptedTerrainTest {
	private static final int SIZE = 40;
	private static final short[] FLAGS = { PathingGrid.SCRIPT_PEON_BLOCKED, PathingGrid.SCRIPT_PEON_OPEN,
			PathingGrid.SCRIPT_AMPHIBIOUS_BLOCKED, PathingGrid.SCRIPT_AMPHIBIOUS_OPEN };

	private static PathingGrid grid() throws IOException {
		final War3MapWpm wpm = new War3MapWpm(null);
		wpm.getSize()[0] = SIZE;
		wpm.getSize()[1] = SIZE;
		wpm.setPathing(new short[SIZE * SIZE]);
		return new PathingGrid(wpm, new float[] { 0, 0 });
	}

	private static boolean reference(final PathingGrid grid, final float x, final float y, final int cells) {
		final short[] flags = (short[]) TestObjects.get(grid, "scriptFlags");
		if (flags == null) {
			return false;
		}
		final int centerX = grid.getCellX(x);
		final int centerY = grid.getCellY(y);
		for (int cellY = centerY - cells; cellY <= (centerY + cells); cellY++) {
			for (int cellX = centerX - cells; cellX <= (centerX + cells); cellX++) {
				if ((cellX >= 0) && (cellY >= 0) && (cellX < SIZE) && (cellY < SIZE)
						&& ((flags[(cellY * SIZE) + cellX] & (PathingGrid.SCRIPT_PEON_BLOCKED
								| PathingGrid.SCRIPT_PEON_OPEN)) != 0)) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void queryMatchesTheFullScanAcrossSetAndClear() throws IOException {
		final Random random = new Random(5);
		for (int round = 0; round < 40; round++) {
			final PathingGrid grid = grid();
			final int changes = random.nextInt(60);
			for (int step = 0; step < (changes + 80); step++) {
				if (step < changes) {
					final short on = FLAGS[random.nextInt(FLAGS.length)];
					final short off = FLAGS[random.nextInt(FLAGS.length)];
					final float x = (random.nextInt(SIZE + 4) - 2) * 32f + 16f;
					final float y = (random.nextInt(SIZE + 4) - 2) * 32f + 16f;
					grid.setScriptFlag(x, y, on, off, random.nextBoolean());
				}
				final float x = (random.nextInt(SIZE + 8) - 4) * 32f + random.nextInt(32);
				final float y = (random.nextInt(SIZE + 8) - 4) * 32f + random.nextInt(32);
				final int cells = random.nextInt(7);
				assertEquals(reference(grid, x, y, cells), grid.isTerrainScripted(x, y, cells));
			}
		}
	}
}
