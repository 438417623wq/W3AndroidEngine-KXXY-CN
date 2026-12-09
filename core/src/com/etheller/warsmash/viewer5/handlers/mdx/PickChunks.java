package com.etheller.warsmash.viewer5.handlers.mdx;

import java.nio.CharBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;

/**
 * The triangles of a geoset gathered by position into small groups with a box around each, so that a ray that is not
 * vertical (a camera ray) only tests the triangles of the groups its path passes instead of every triangle of the
 * model. Each box is widened by {@link #MARGIN}, as {@link PickGrid}'s cells are, so a group holds every triangle a
 * ray that passes its box can hit; a triangle's answer does not depend on the group it is tested in.
 */
public final class PickChunks {
	/** How far past a triangle's bounds a ray still counts as passing it, in model units. */
	static final float MARGIN = 0.05f;
	/** The widening of a box that grows with the size of the group, which covers the rounding of the ray test. */
	private static final float RELATIVE_MARGIN = 1e-3f;
	private static final int TRIANGLES_PER_CHUNK = 16;
	private static final int MORTON_BITS = 10;

	private final float[] bounds;
	private final int[] chunkStart;
	private final int[] faces;
	private final float[] total = new float[6];

	PickChunks(final FloatBuffer vertices, final CharBuffer indices, final int vertexSize) {
		final int triangles = indices.limit() / 3;
		final float[] min = { Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE };
		final float[] max = { -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE };
		final float[] centers = new float[triangles * 3];
		for (int t = 0; t < triangles; t++) {
			for (int axis = 0; axis < 3; axis++) {
				float sum = 0;
				for (int corner = 0; corner < 3; corner++) {
					sum += vertices.get((indices.get((t * 3) + corner) * vertexSize) + axis);
				}
				final float center = sum / 3;
				centers[(t * 3) + axis] = center;
				min[axis] = Math.min(min[axis], center);
				max[axis] = Math.max(max[axis], center);
			}
		}
		final long[] order = new long[triangles];
		final float[] scale = new float[3];
		for (int axis = 0; axis < 3; axis++) {
			final float extent = max[axis] - min[axis];
			scale[axis] = (extent > 0) ? (((1 << MORTON_BITS) - 1) / extent) : 0;
		}
		for (int t = 0; t < triangles; t++) {
			long code = 0;
			for (int bit = 0; bit < MORTON_BITS; bit++) {
				for (int axis = 0; axis < 3; axis++) {
					final int cell = (int) ((centers[(t * 3) + axis] - min[axis]) * scale[axis]);
					code |= (long) ((cell >> bit) & 1) << ((bit * 3) + axis);
				}
			}
			order[t] = (code << 32) | t;
		}
		Arrays.sort(order);

		final int chunks = (triangles + TRIANGLES_PER_CHUNK - 1) / TRIANGLES_PER_CHUNK;
		this.bounds = new float[chunks * 6];
		this.chunkStart = new int[chunks + 1];
		this.faces = new int[triangles];
		Arrays.fill(this.total, 0, 3, Float.MAX_VALUE);
		Arrays.fill(this.total, 3, 6, -Float.MAX_VALUE);
		for (int chunk = 0; chunk < chunks; chunk++) {
			final int first = chunk * TRIANGLES_PER_CHUNK;
			final int last = Math.min(triangles, first + TRIANGLES_PER_CHUNK);
			final int boxAt = chunk * 6;
			for (int axis = 0; axis < 3; axis++) {
				this.bounds[boxAt + axis] = Float.MAX_VALUE;
				this.bounds[boxAt + 3 + axis] = -Float.MAX_VALUE;
			}
			this.chunkStart[chunk] = first;
			for (int n = first; n < last; n++) {
				final int face = (int) order[n] * 3;
				this.faces[n] = face;
				for (int corner = 0; corner < 3; corner++) {
					final int at = indices.get(face + corner) * vertexSize;
					for (int axis = 0; axis < 3; axis++) {
						final float value = vertices.get(at + axis);
						this.bounds[boxAt + axis] = Math.min(this.bounds[boxAt + axis], value);
						this.bounds[boxAt + 3 + axis] = Math.max(this.bounds[boxAt + 3 + axis], value);
					}
				}
			}
			float size = 0;
			for (int axis = 0; axis < 3; axis++) {
				size = Math.max(size, this.bounds[boxAt + 3 + axis] - this.bounds[boxAt + axis]);
			}
			final float margin = MARGIN + (size * RELATIVE_MARGIN);
			for (int axis = 0; axis < 3; axis++) {
				this.bounds[boxAt + axis] -= margin;
				this.bounds[boxAt + 3 + axis] += margin;
				this.total[axis] = Math.min(this.total[axis], this.bounds[boxAt + axis]);
				this.total[3 + axis] = Math.max(this.total[3 + axis], this.bounds[boxAt + 3 + axis]);
			}
		}
		this.chunkStart[chunks] = triangles;
	}

	/** Boxes of the groups, six floats each: the lowest corner and the highest. */
	public float[] bounds() {
		return this.bounds;
	}

	/** The group of index c holds the faces from chunkStart()[c] to chunkStart()[c + 1] of {@link #faces()}. */
	public int[] chunkStart() {
		return this.chunkStart;
	}

	/** The first corners of the triangles, grouped. */
	public int[] faces() {
		return this.faces;
	}

	/** The box around every group. */
	public float[] total() {
		return this.total;
	}
}
