package com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.PathingFlags;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing.CPathfindingProcessor.Reachability;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing.CPathfindingProcessor.SharedGraph;

/**
 * Every mutator of the terrain cells must leave the overlay version, and so the reachability kept over it, as a
 * grid read from scratch would see it: a kept answer may not depend on whether an entry was built before the change.
 */
class TerrainMutatorVersionTest {
	private static final int SIZE = 48;

	private static PathingGrid grid() throws IOException {
		final War3MapWpm wpm = new War3MapWpm(null);
		wpm.getSize()[0] = SIZE;
		wpm.getSize()[1] = SIZE;
		wpm.setPathing(new short[SIZE * SIZE]);
		return new PathingGrid(wpm, new float[] { 0, 0 });
	}

	private static float world(final int cell) {
		return (cell * 32f) + 16f;
	}

	private static void assertSame(final SharedGraph graph, final PathingGrid grid, final Reachability kept) {
		kept.validate(graph, grid);
		final Reachability fresh = new Reachability(grid, MovementType.FOOT, 16f, false);
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				assertEquals(fresh.part(graph, grid, x, y) == 0, kept.part(graph, grid, x, y) == 0,
						"open at " + x + "," + y);
			}
		}
		final int keptHome = kept.part(graph, grid, 1, 1);
		final int freshHome = fresh.part(graph, grid, 1, 1);
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				assertEquals(fresh.part(graph, grid, x, y) == freshHome, kept.part(graph, grid, x, y) == keptHome,
						"home part at " + x + "," + y);
			}
		}
	}

	private interface Change {
		void apply(PathingGrid grid, int x, int y, boolean on);
	}

	private static void run(final Change change) throws IOException {
		for (int seed = 0; seed < 20; seed++) {
			final Random random = new Random(seed);
			final PathingGrid grid = grid();
			final SharedGraph graph = new SharedGraph();
			final Reachability kept = new Reachability(grid, MovementType.FOOT, 16f, false);
			for (int round = 0; round < 30; round++) {
				kept.part(graph, grid, 1, 1);
				kept.part(graph, grid, SIZE - 2, SIZE - 2);
				for (int i = 0; i < 1 + random.nextInt(4); i++) {
					change.apply(grid, 3 + random.nextInt(SIZE - 6), 3 + random.nextInt(SIZE - 6), random.nextBoolean());
				}
				// a wall that splits the map, so a stale answer would differ
				if ((round % 7) == 3) {
					final int at = 3 + random.nextInt(SIZE - 6);
					for (int i = 0; i < SIZE; i++) {
						change.apply(grid, at, i, true);
					}
				}
				assertSame(graph, grid, kept);
			}
		}
	}

	@Test
	void setCellPathingInvalidates() throws IOException {
		run((grid, x, y, on) -> grid.setCellPathing(x, y, on ? PathingFlags.UNWALKABLE : 0));
	}

	@Test
	void setTerrainFlagInvalidates() throws IOException {
		run((grid, x, y, on) -> grid.setTerrainFlag(world(x), world(y), PathingFlags.UNWALKABLE, on));
	}

	@Test
	void blightChangesLeaveTheVersionAndAnswers() throws IOException {
		final PathingGrid grid = grid();
		final SharedGraph graph = new SharedGraph();
		final Reachability kept = new Reachability(grid, MovementType.FOOT, 16f, false);
		kept.part(graph, grid, 1, 1);
		final int version = grid.getOverlayVersion();
		grid.setCellBlighted(5, 5, true);
		grid.setBlighted(world(6), world(6), true);
		grid.setTerrainFlag(world(7), world(7), PathingFlags.BLIGHTED, true);
		assertEquals(version, grid.getOverlayVersion());
		assertSame(graph, grid, kept);
		grid.setCellBlighted(5, 5, false);
		assertEquals(version, grid.getOverlayVersion());
		grid.setCellPathing(5, 5, (short) (PathingFlags.UNWALKABLE | PathingFlags.BLIGHTED));
		assertNotEquals(version, grid.getOverlayVersion());
		assertSame(graph, grid, kept);
	}
}
