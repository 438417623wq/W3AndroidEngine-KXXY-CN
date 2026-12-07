package com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;

/** The distance estimate to the goal points is the largest of the distances to each of them, as it always was. */
class CPathfindingEstimateTest {
	private static float largestOfRoots(final float[] goalX, final float[] goalY, final int goals, final float x,
			final float y) {
		float bestDistance = 0;
		for (int i = 0; i < goals; i++) {
			final double dx = (double) goalX[i] - x;
			final double dy = (double) goalY[i] - y;
			final float possibleDistance = (float) Math.sqrt((dx * dx) + (dy * dy));
			if (possibleDistance > bestDistance) {
				bestDistance = possibleDistance;
			}
		}
		return bestDistance;
	}

	@Test
	void estimateEqualsTheLargestOfTheRoots() {
		final Random random = new Random(21);
		final CPathfindingProcessor processor = TestObjects.allocate(CPathfindingProcessor.class);
		final float[] goalX = new float[9];
		final float[] goalY = new float[9];
		TestObjects.set(processor, "goalCellX", goalX);
		TestObjects.set(processor, "goalCellY", goalY);
		for (int round = 0; round < 20000; round++) {
			final int goals = random.nextInt(10);
			final float scale = (round % 3) == 0 ? 1e7f : 8192f;
			for (int i = 0; i < goals; i++) {
				// ties are common: goal points on the same ring round a point
				goalX[i] = (round % 5) == 0 ? 96f : (random.nextFloat() - 0.5f) * scale;
				goalY[i] = (round % 5) == 0 ? 160f : (random.nextFloat() - 0.5f) * scale;
			}
			TestObjects.set(processor, "goals", goals);
			final float x = (random.nextFloat() - 0.5f) * scale;
			final float y = (random.nextFloat() - 0.5f) * scale;
			final Object estimate = TestObjects.call(processor, "h", new Class<?>[] { float.class, float.class }, x, y);
			assertEquals(Float.floatToIntBits(largestOfRoots(goalX, goalY, goals, x, y)),
					Float.floatToIntBits((Float) estimate), goals + " goals at " + x + ", " + y);
		}
	}
}
