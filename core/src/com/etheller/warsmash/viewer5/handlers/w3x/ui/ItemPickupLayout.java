package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * Where the pick-up buttons of the items on the ground stand on the screen: each above its item, the ones nearest the
 * middle of the screen first, close items sharing one button, no more buttons than a screen can carry, and none over
 * what the interface or a unit's bar already holds. Plain screen pixels with y down; nothing here knows the game.
 */
final class ItemPickupLayout {
	/** What a button must keep clear of: the interface, the bars of the units, the stick. */
	interface Blocker {
		boolean blocked(float centreX, float centreY, float radius);
	}

	/** A button stands this many diameters above the point of its item on the ground. */
	static final float LIFT = 0.85f;
	/** Items whose buttons would stand closer than this many diameters share the nearest one's button. */
	static final float GROUP_DISTANCE = 0.9f;
	/** The places tried in turn for a button, in diameters from where it would stand over its item. */
	private static final float[][] SHIFTS = { { 0, 0 }, { 0, -1.1f }, { 1.15f, 0 }, { -1.15f, 0 }, { 1.15f, -1.1f },
			{ -1.15f, -1.1f }, { 0, -2.2f }, { 1.15f, 1.1f }, { -1.15f, 1.1f } };

	private final int maxShown;
	final float[] x;
	final float[] y;
	/** For each button, the index of the item it takes. */
	final int[] lead;
	/** For each button, how many items share it. */
	final int[] count;
	int size;
	private final float[] anchorX;
	private final float[] anchorY;
	private int[] order = new int[0];
	private float[] distance = new float[0];

	ItemPickupLayout(final int maxShown) {
		this.maxShown = maxShown;
		this.x = new float[maxShown];
		this.y = new float[maxShown];
		this.lead = new int[maxShown];
		this.count = new int[maxShown];
		this.anchorX = new float[maxShown];
		this.anchorY = new float[maxShown];
	}

	/**
	 * @param itemX the screen point of each item on the ground
	 * @param left the free part of the screen where buttons may stand, down to its bottom edge where the console is
	 */
	void place(final float[] itemX, final float[] itemY, final int items, final float diameter, final float left,
			final float top, final float right, final float bottom, final float centreX, final float centreY,
			final Blocker blocker) {
		this.size = 0;
		if ((this.order.length < items)) {
			this.order = new int[items];
			this.distance = new float[items];
		}
		final float radius = diameter / 2;
		int candidates = 0;
		for (int i = 0; i < items; i++) {
			if ((itemX[i] < (left - radius)) || (itemX[i] > (right + radius)) || (itemY[i] < top)
					|| (itemY[i] > bottom)) {
				continue;
			}
			final float dx = itemX[i] - centreX;
			final float dy = itemY[i] - centreY;
			final float d = (dx * dx) + (dy * dy);
			int at = candidates++;
			while ((at > 0) && (this.distance[at - 1] > d)) {
				this.order[at] = this.order[at - 1];
				this.distance[at] = this.distance[at - 1];
				at--;
			}
			this.order[at] = i;
			this.distance[at] = d;
		}
		final float minX = left + radius;
		final float maxX = right - radius;
		final float minY = top + radius;
		final float maxY = bottom - radius;
		for (int k = 0; k < candidates; k++) {
			final int item = this.order[k];
			final float ax = clamp(itemX[item], minX, maxX);
			final float ay = clamp(itemY[item] - (LIFT * diameter), minY, maxY);
			final int near = groupOf(ax, ay, diameter * GROUP_DISTANCE);
			if (near >= 0) {
				this.count[near]++;
				continue;
			}
			if (this.size >= this.maxShown) {
				continue;
			}
			for (final float[] shift : SHIFTS) {
				final float px = ax + (shift[0] * diameter);
				final float py = ay + (shift[1] * diameter);
				if ((px < minX) || (px > maxX) || (py < minY) || (py > maxY) || overlaps(px, py, diameter)
						|| ((blocker != null) && blocker.blocked(px, py, radius))) {
					continue;
				}
				this.x[this.size] = px;
				this.y[this.size] = py;
				this.anchorX[this.size] = ax;
				this.anchorY[this.size] = ay;
				this.lead[this.size] = item;
				this.count[this.size] = 1;
				this.size++;
				break;
			}
		}
	}

	private int groupOf(final float ax, final float ay, final float distance) {
		for (int i = 0; i < this.size; i++) {
			final float dx = this.anchorX[i] - ax;
			final float dy = this.anchorY[i] - ay;
			if (((dx * dx) + (dy * dy)) < (distance * distance)) {
				return i;
			}
		}
		return -1;
	}

	private boolean overlaps(final float px, final float py, final float diameter) {
		for (int i = 0; i < this.size; i++) {
			final float dx = this.x[i] - px;
			final float dy = this.y[i] - py;
			if (((dx * dx) + (dy * dy)) < (diameter * diameter * 0.81f)) {
				return true;
			}
		}
		return false;
	}

	/** The button under the point (the nearest of those that hold it), or -1. */
	int buttonAt(final float px, final float py, final float diameter) {
		final float radius = diameter / 2;
		int best = -1;
		float bestDistance = radius * radius;
		for (int i = 0; i < this.size; i++) {
			final float dx = this.x[i] - px;
			final float dy = this.y[i] - py;
			final float d = (dx * dx) + (dy * dy);
			if (d <= bestDistance) {
				bestDistance = d;
				best = i;
			}
		}
		return best;
	}

	private static float clamp(final float value, final float low, final float high) {
		return high < low ? (low + high) / 2 : Math.max(low, Math.min(high, value));
	}
}
