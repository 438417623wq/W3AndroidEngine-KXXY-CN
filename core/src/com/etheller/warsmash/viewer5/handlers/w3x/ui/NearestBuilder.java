package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * Picks the worker that puts a building up when several of the same kind are selected: the one nearest to the site,
 * the earlier one in the selection when they stand equally near.
 */
final class NearestBuilder {
	private NearestBuilder() {
	}

	static int pick(final float[] xs, final float[] ys, final float siteX, final float siteY) {
		int best = 0;
		float bestDistance = Float.MAX_VALUE;
		for (int i = 0; i < xs.length; i++) {
			final float dx = xs[i] - siteX;
			final float dy = ys[i] - siteY;
			final float distance = (dx * dx) + (dy * dy);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		return best;
	}
}
