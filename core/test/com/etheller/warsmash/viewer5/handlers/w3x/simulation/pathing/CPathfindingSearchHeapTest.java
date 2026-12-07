package com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing.CPathfindingProcessor.SearchGrid;

/**
 * The open set of a search takes its scores from the one page of a small map and from the pages of a big one: the
 * same additions, changes of a score in place (which the heap does not follow) and removals come out in the same order.
 */
class CPathfindingSearchHeapTest {
	private static PathingGrid grid(final int size) throws IOException {
		final War3MapWpm wpm = new War3MapWpm(null);
		wpm.getSize()[0] = size;
		wpm.getSize()[1] = size;
		wpm.setPathing(new short[size * size]);
		return new PathingGrid(wpm, new float[] { 0, 0 });
	}

	private static SearchGrid searchGrid(final PathingGrid grid) throws ReflectiveOperationException {
		final Constructor<SearchGrid> constructor = SearchGrid.class.getDeclaredConstructor(PathingGrid.class,
				boolean.class, SearchGrid.class);
		constructor.setAccessible(true);
		return constructor.newInstance(grid, false, null);
	}

	private static void call(final SearchGrid grid, final String name, final Class<?>[] types, final Object... args) {
		TestObjects.call(grid, name, types, args);
	}

	private static List<Integer> play(final SearchGrid grid, final long seed) {
		final Random random = new Random(seed);
		final BitSet open = new BitSet();
		final List<Integer> openList = new ArrayList<>();
		final List<Integer> polled = new ArrayList<>();
		call(grid, "clearOpen", new Class<?>[0]);
		for (int step = 0; step < 6000; step++) {
			final int kind = random.nextInt(10);
			if ((kind < 5) || openList.isEmpty()) {
				final int index = random.nextInt(20000);
				if (!open.get(index)) {
					call(grid, "touch", new Class<?>[] { int.class, int.class }, index, 7);
					final double f = random.nextInt(40) * 0.5;
					call(grid, "setScores", new Class<?>[] { int.class, double.class, double.class }, index, f, f);
					call(grid, "add", new Class<?>[] { int.class }, index);
					open.set(index);
					openList.add(index);
				}
			}
			else if (kind < 7) {
				final int index = openList.get(random.nextInt(openList.size()));
				final double f = random.nextInt(40) * 0.5;
				call(grid, "setScores", new Class<?>[] { int.class, double.class, double.class }, index, f, f);
			}
			else {
				final int index = (Integer) TestObjects.call(grid, "poll", new Class<?>[0]);
				polled.add(index);
				open.clear(index);
				openList.remove(Integer.valueOf(index));
			}
		}
		return polled;
	}

	@Test
	void onePageAndManyPagesPollInTheSameOrder() throws Exception {
		// 150 x 150 points are one page; 1100 x 1100 are more than a page holds
		final SearchGrid flat = searchGrid(grid(150));
		final SearchGrid paged = searchGrid(grid(1100));
		for (long seed = 1; seed <= 6; seed++) {
			assertEquals(play(paged, seed), play(flat, seed));
		}
	}
}
