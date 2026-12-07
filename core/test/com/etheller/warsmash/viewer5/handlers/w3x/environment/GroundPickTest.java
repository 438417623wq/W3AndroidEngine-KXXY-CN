package com.etheller.warsmash.viewer5.handlers.w3x.environment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Constructor;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.etheller.warsmash.util.FixedIntersector;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.Terrain.SoftwareGroundMesh;

class GroundPickTest {
	private static final int COLUMNS = 70;
	private static final int ROWS = 52;
	private static final float OFFSET_X = -4480;
	private static final float OFFSET_Y = -3328;

	private static SoftwareGroundMesh mesh(final Random random) throws Exception {
		final float[] corners = new float[COLUMNS * ROWS];
		for (int y = 0; y < ROWS; y++) {
			for (int x = 0; x < COLUMNS; x++) {
				corners[(y * COLUMNS) + x] = (float) ((Math.sin(x / 5.0) * Math.cos(y / 7.0) * 1.5) + (random.nextFloat() * 0.3));
			}
		}
		final Constructor<SoftwareGroundMesh> constructor = SoftwareGroundMesh.class.getDeclaredConstructor(float[].class,
				float[].class, int.class, int.class);
		constructor.setAccessible(true);
		return constructor.newInstance(corners, new float[] { OFFSET_X, OFFSET_Y }, COLUMNS, ROWS);
	}

	/** The mesh tried tile by tile from the first to the last, as it was before it followed the ray. */
	private static boolean everyTile(final SoftwareGroundMesh mesh, final Ray ray, final Vector3 out) {
		final float[][] quad = { { 1, 1 }, { 0, 1 }, { 0, 0 }, { 1, 0 } };
		final int[][] indices = { { 1, 3, 0 }, { 2, 3, 1 } };
		final Vector3 a = new Vector3();
		final Vector3 b = new Vector3();
		final Vector3 c = new Vector3();
		final Vector3 hit = new Vector3();
		float best = Float.MAX_VALUE;
		boolean found = false;
		for (int tile = 0; tile < ((COLUMNS - 1) * (ROWS - 1)); tile++) {
			final int x = tile % (COLUMNS - 1);
			final int y = tile / (COLUMNS - 1);
			for (final int[] triangle : indices) {
				final Vector3[] corners = { a, b, c };
				for (int i = 0; i < 3; i++) {
					final float[] q = quad[triangle[i]];
					corners[i].set(((q[0] + x) * 128f) + OFFSET_X, ((q[1] + y) * 128f) + OFFSET_Y,
							mesh.height((tile * 4) + triangle[i]));
				}
				if (FixedIntersector.intersectRayTriangle(ray, a, b, c, hit)) {
					final float distance = ray.origin.dst2(hit);
					if (distance < best) {
						best = distance;
						out.set(hit);
						found = true;
					}
				}
			}
		}
		return found;
	}

	@Test
	void followingTheRayFindsWhatEveryTileFinds() throws Exception {
		final Random random = new Random(7);
		final SoftwareGroundMesh mesh = mesh(random);
		final Vector3 expected = new Vector3();
		final Vector3 actual = new Vector3();
		int hits = 0;
		for (int i = 0; i < 600; i++) {
			final float originX = OFFSET_X + (random.nextFloat() * (COLUMNS - 1) * 128f);
			final float originY = OFFSET_Y + (random.nextFloat() * (ROWS - 1) * 128f);
			final float originZ = 200 + (random.nextFloat() * 3000);
			final double yaw = random.nextDouble() * Math.PI * 2;
			// from nearly flat to straight down, as a camera and its far corners look
			final double pitch = -0.02 - (random.nextDouble() * (Math.PI / 2 - 0.02));
			final Vector3 direction = new Vector3((float) (Math.cos(yaw) * Math.cos(pitch)),
					(float) (Math.sin(yaw) * Math.cos(pitch)), (float) Math.sin(pitch)).nor();
			final Ray ray = new Ray(new Vector3(originX, originY, originZ), direction);
			final boolean expectedHit = everyTile(mesh, ray, expected);
			final boolean actualHit = mesh.intersect(ray, actual);
			assertEquals(expectedHit, actualHit, "ray " + i);
			if (expectedHit) {
				hits++;
				assertEquals(expected.x, actual.x, 0f, "ray " + i);
				assertEquals(expected.y, actual.y, 0f, "ray " + i);
				assertEquals(expected.z, actual.z, 0f, "ray " + i);
			}
		}
		assertEquals(true, hits > 200, "rays that hit: " + hits);
	}

	@Test
	void aRayPointingUpOrFlatAboveTheGroundMeetsNothing() throws Exception {
		final SoftwareGroundMesh mesh = mesh(new Random(3));
		final Vector3 out = new Vector3();
		assertEquals(false, mesh.intersect(new Ray(new Vector3(0, 0, 500), new Vector3(0, 0, 1)), out));
		assertEquals(false, mesh.intersect(new Ray(new Vector3(0, 0, 500), new Vector3(1, 0, 0)), out));
	}

	@Test
	void heightsWrittenLaterAreFound() throws Exception {
		final SoftwareGroundMesh mesh = mesh(new Random(5));
		final Vector3 out = new Vector3();
		// a tile raised far above the rest, as a terrain deformation does
		for (int vertex = 0; vertex < 4; vertex++) {
			mesh.setHeight((10 * 4) + vertex, 6000f);
		}
		final Ray ray = new Ray(new Vector3(OFFSET_X + (10.5f * 128f), OFFSET_Y + 64f, 9000f), new Vector3(0, 0, -1));
		assertEquals(true, mesh.intersect(ray, out));
		assertEquals(6000f, out.z, 0.01f);
	}
}
