package com.etheller.warsmash.viewer5;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;

class PickReachTest {
	private static Ray randomRay(final Random random) {
		final Ray ray = new Ray();
		ray.origin.set((random.nextFloat() - 0.5f) * 4000, -3000 - (random.nextFloat() * 1000),
				1500 + (random.nextFloat() * 500));
		final Vector3 target = new Vector3((random.nextFloat() - 0.5f) * 8000, (random.nextFloat() - 0.5f) * 8000, 0);
		ray.direction.set(target).sub(ray.origin).nor();
		return ray;
	}

	@Test
	void aSphereTheRayHitsIsNeverRejected() {
		final Random random = new Random(7);
		final Vector3 hit = new Vector3();
		int hits = 0;
		for (int i = 0; i < 200000; i++) {
			final Ray ray = randomRay(random);
			final float cx = (random.nextFloat() - 0.5f) * 8000;
			final float cy = (random.nextFloat() - 0.5f) * 8000;
			final float cz = random.nextFloat() * 300;
			final float radius = 5 + (random.nextFloat() * 200);
			final boolean hitByGdx = Intersector.intersectRaySphere(ray, new Vector3(cx, cy, cz), radius, hit);
			if (hitByGdx) {
				hits++;
				assertFalse(PickReach.lineMissesSphere(ray, cx, cy, cz, radius));
			}
		}
		assertTrue(hits > 100);
	}

	@Test
	void aPickThroughTheReachSpheresFindsTheSameWidgetAsThePickOfEveryWidget() {
		final Random random = new Random(11);
		final int widgets = 3000;
		final float[][] reach = new float[widgets][4];
		final float[][][] shapes = new float[widgets][3][4];
		for (int i = 0; i < widgets; i++) {
			reach[i][0] = (random.nextFloat() - 0.5f) * 8000;
			reach[i][1] = (random.nextFloat() - 0.5f) * 8000;
			reach[i][2] = random.nextFloat() * 100;
			reach[i][3] = 30 + (random.nextFloat() * 120);
			for (final float[] shape : shapes[i]) {
				// the shapes of a model lie inside the sphere that is grown 1.5 times from its bounds
				shape[0] = reach[i][0] + ((random.nextFloat() - 0.5f) * reach[i][3]);
				shape[1] = reach[i][1] + ((random.nextFloat() - 0.5f) * reach[i][3]);
				shape[2] = reach[i][2] + ((random.nextFloat() - 0.5f) * reach[i][3]);
				shape[3] = 5 + (random.nextFloat() * reach[i][3] * 0.3f);
			}
		}
		final Vector3 hit = new Vector3();
		final Vector3 center = new Vector3();
		int picks = 0;
		long allNanos = 0;
		long reachNanos = 0;
		for (int r = 0; r < 4000; r++) {
			final Ray ray = randomRay(random);
			long start = System.nanoTime();
			int expected = -1;
			float expectedDistance = Float.MAX_VALUE;
			for (int i = 0; i < widgets; i++) {
				for (final float[] shape : shapes[i]) {
					if (Intersector.intersectRaySphere(ray, center.set(shape[0], shape[1], shape[2]), shape[3], hit)
							&& (hit.dst2(ray.origin) < expectedDistance)) {
						expectedDistance = hit.dst2(ray.origin);
						expected = i;
					}
				}
			}
			allNanos += System.nanoTime() - start;
			start = System.nanoTime();
			int found = -1;
			float foundDistance = Float.MAX_VALUE;
			for (int i = 0; i < widgets; i++) {
				if (PickReach.lineMissesSphere(ray, reach[i][0], reach[i][1], reach[i][2], reach[i][3])) {
					continue;
				}
				for (final float[] shape : shapes[i]) {
					if (Intersector.intersectRaySphere(ray, center.set(shape[0], shape[1], shape[2]), shape[3], hit)
							&& (hit.dst2(ray.origin) < foundDistance)) {
						foundDistance = hit.dst2(ray.origin);
						found = i;
					}
				}
			}
			reachNanos += System.nanoTime() - start;
			assertEquals(expected, found);
			if (expected >= 0) {
				picks++;
			}
		}
		assertTrue(picks > 20);
		System.out.println("pick of " + widgets + " widgets, per ray: all " + (allNanos / 4000) + " ns, with reach "
				+ (reachNanos / 4000) + " ns, rays that hit " + picks);
	}
}
