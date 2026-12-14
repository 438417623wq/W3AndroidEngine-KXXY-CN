package com.etheller.warsmash.util;

public final class RangeCheck {
	private RangeCheck() {
	}

	/**
	 * What {@code StrictMath.hypot(dx, dy) <= radius} gives. The squares decide every pair that is not within a
	 * thousandth of a millionth of the radius (the float differences square exactly in a double, and the hypot is
	 * within an ulp of the root), so the hypot runs only at the border.
	 */
	public static boolean withinRange(final float dx, final float dy, final float radius) {
		if (radius >= 0f) {
			final double radiusSquared = (double) radius * radius;
			final double distanceSquared = ((double) dx * dx) + ((double) dy * dy);
			if (distanceSquared < (radiusSquared * 0.999999999)) {
				return true;
			}
			if (distanceSquared > (radiusSquared * 1.000000001)) {
				return false;
			}
		}
		return StrictMath.hypot(dx, dy) <= radius;
	}
}
