package com.etheller.warsmash.viewer5;

import com.badlogic.gdx.math.collision.Ray;

/** Cheap rejections for the unit pick, which tries a ray on every widget before it tests any of its shapes. */
public final class PickReach {
	private PickReach() {
	}

	/**
	 * Whether the whole line of the ray stays farther than the radius from the centre. A ray that misses the sphere
	 * through its line cannot hit anything inside the sphere; the slack covers the rounding of a far camera.
	 */
	public static boolean lineMissesSphere(final Ray ray, final float cx, final float cy, final float cz,
			final float radius) {
		final double wx = cx - ray.origin.x;
		final double wy = cy - ray.origin.y;
		final double wz = cz - ray.origin.z;
		final double t = (wx * ray.direction.x) + (wy * ray.direction.y) + (wz * ray.direction.z);
		final double distance2 = ((wx * wx) + (wy * wy) + (wz * wz)) - (t * t);
		final double reach = radius * 1.001;
		return distance2 > ((reach * reach) + 1);
	}
}
