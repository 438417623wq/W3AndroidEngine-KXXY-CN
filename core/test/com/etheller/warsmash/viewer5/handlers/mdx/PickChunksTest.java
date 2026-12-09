package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.CharBuffer;
import java.nio.FloatBuffer;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.etheller.warsmash.util.RenderMathUtils;

class PickChunksTest {
	private static final class Mesh {
		final FloatBuffer vertices;
		final CharBuffer faces;

		Mesh(final float[] vertices, final char[] faces) {
			this.vertices = FloatBuffer.wrap(vertices);
			this.faces = CharBuffer.wrap(faces);
		}
	}

	/** A bumpy sheet whose faces are in no spatial order. */
	private static Mesh sheet(final Random random, final int size) {
		final float[] vertices = new float[size * size * 3];
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				final int v = ((y * size) + x) * 3;
				vertices[v] = (x * 16) + (random.nextFloat() * 6);
				vertices[v + 1] = (y * 16) + (random.nextFloat() * 6);
				vertices[v + 2] = random.nextFloat() * 90;
			}
		}
		final char[] faces = new char[(size - 1) * (size - 1) * 6];
		int f = 0;
		for (int y = 0; y < (size - 1); y++) {
			for (int x = 0; x < (size - 1); x++) {
				final char a = (char) ((y * size) + x);
				final char b = (char) (a + 1);
				final char c = (char) (a + size);
				final char d = (char) (c + 1);
				faces[f++] = a;
				faces[f++] = b;
				faces[f++] = c;
				faces[f++] = b;
				faces[f++] = d;
				faces[f++] = c;
			}
		}
		shuffle(random, faces);
		return new Mesh(vertices, faces);
	}

	/** A closed ball, so that a ray crosses it twice and the nearest of two hits has to win. */
	private static Mesh ball(final Random random, final int rings, final int segments, final float radius) {
		final float[] vertices = new float[((rings + 1) * segments * 3)];
		for (int r = 0; r <= rings; r++) {
			final double pitch = (Math.PI * r) / rings;
			for (int s = 0; s < segments; s++) {
				final double yaw = (2 * Math.PI * s) / segments;
				final int v = ((r * segments) + s) * 3;
				vertices[v] = (float) (radius * Math.sin(pitch) * Math.cos(yaw)) + 300;
				vertices[v + 1] = (float) (radius * Math.sin(pitch) * Math.sin(yaw)) - 40;
				vertices[v + 2] = (float) (radius * Math.cos(pitch)) + 20;
			}
		}
		final char[] faces = new char[rings * segments * 6];
		int f = 0;
		for (int r = 0; r < rings; r++) {
			for (int s = 0; s < segments; s++) {
				final char a = (char) ((r * segments) + s);
				final char b = (char) ((r * segments) + ((s + 1) % segments));
				final char c = (char) (a + segments);
				final char d = (char) (b + segments);
				faces[f++] = a;
				faces[f++] = b;
				faces[f++] = c;
				faces[f++] = b;
				faces[f++] = d;
				faces[f++] = c;
			}
		}
		shuffle(random, faces);
		return new Mesh(vertices, faces);
	}

	private static void shuffle(final Random random, final char[] faces) {
		for (int t = (faces.length / 3) - 1; t > 0; t--) {
			final int u = random.nextInt(t + 1);
			for (int k = 0; k < 3; k++) {
				final char swap = faces[(t * 3) + k];
				faces[(t * 3) + k] = faces[(u * 3) + k];
				faces[(u * 3) + k] = swap;
			}
		}
	}

	private static int compare(final Mesh mesh, final Random random, final int rays, final boolean grazing) {
		final PickChunks chunks = new PickChunks(mesh.vertices, mesh.faces, 3);
		final Ray ray = new Ray();
		final Vector3 expected = new Vector3();
		final Vector3 actual = new Vector3();
		final Vector3 target = new Vector3();
		int hits = 0;
		for (int i = 0; i < rays; i++) {
			final int vertex = random.nextInt(mesh.vertices.limit() / 3) * 3;
			target.set(mesh.vertices.get(vertex), mesh.vertices.get(vertex + 1), mesh.vertices.get(vertex + 2));
			switch (random.nextInt(5)) {
			case 0:
				// through a vertex exactly, from far away
				ray.set(target.cpy().add((random.nextFloat() - 0.5f) * 2000, (random.nextFloat() - 0.5f) * 2000,
						300 + (random.nextFloat() * 1500)), target.cpy());
				ray.direction.set(target).sub(ray.origin).nor();
				break;
			case 1:
				// near a vertex, from a camera like angle
				ray.set(target.x + (random.nextFloat() * 20) - 10, target.y + (random.nextFloat() * 20) - 10,
						target.z + 900, 0.4f + (random.nextFloat() * 0.3f), 0.5f, -1);
				break;
			case 2:
				// along an axis: a direction with zero components
				ray.set(target.x + (random.nextFloat() * 8), target.y - 600, target.z + (random.nextFloat() * 8), 0, 1, 0);
				break;
			case 3:
				// from inside the model
				ray.set(target.x + 1, target.y + 1, target.z + 1, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f,
						random.nextFloat() - 0.5f);
				break;
			default:
				// almost parallel to the surface
				ray.set(target.x - 500, target.y - 500, target.z + (grazing ? 0.01f : 2), 1, 1, grazing ? 0.0001f : 0.01f);
				break;
			}
			final boolean all = RenderMathUtils.intersectRayTriangles(ray, mesh.vertices, mesh.faces, 3, expected);
			final boolean fast = RenderMathUtils.intersectRayTriangles(ray, mesh.vertices, mesh.faces, 3, chunks.total(),
					chunks.bounds(), chunks.chunkStart(), chunks.faces(), actual);
			assertEquals(all, fast, "ray " + i);
			if (all) {
				hits++;
				assertEquals(expected.x, actual.x, 0f);
				assertEquals(expected.y, actual.y, 0f);
				assertEquals(expected.z, actual.z, 0f);
			}
		}
		return hits;
	}

	@Test
	void raysAtAnAngleFindWhatTestingEveryTriangleFinds() {
		final Random random = new Random(11);
		final int hits = compare(sheet(random, 60), random, 6000, false);
		assertTrue(hits > 1500, "hits " + hits);
	}

	@Test
	void theNearerHitOfAClosedBallWins() {
		final Random random = new Random(12);
		final int hits = compare(ball(random, 30, 40, 80), random, 6000, false);
		assertTrue(hits > 1500, "hits " + hits);
	}

	@Test
	void raysAlongTheSurfaceAnswerAsTestingEveryTriangleDoes() {
		final Random random = new Random(13);
		compare(sheet(random, 30), random, 6000, true);
	}

	@Test
	void aModelWithoutTrianglesHasNoGroups() {
		final PickChunks chunks = new PickChunks(FloatBuffer.wrap(new float[0]), CharBuffer.wrap(new char[0]), 3);
		assertEquals(0, chunks.bounds().length);
		assertEquals(0, chunks.faces().length);
	}

	@Test
	void everyTriangleIsInExactlyOneGroup() {
		final Random random = new Random(14);
		final Mesh mesh = sheet(random, 25);
		final PickChunks chunks = new PickChunks(mesh.vertices, mesh.faces, 3);
		final boolean[] seen = new boolean[mesh.faces.limit()];
		for (final int face : chunks.faces()) {
			assertTrue(!seen[face]);
			seen[face] = true;
		}
		for (int i = 0; i < seen.length; i += 3) {
			assertTrue(seen[i]);
		}
	}
}
