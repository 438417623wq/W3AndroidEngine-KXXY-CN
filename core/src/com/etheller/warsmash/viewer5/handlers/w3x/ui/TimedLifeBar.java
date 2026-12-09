package com.etheller.warsmash.viewer5.handlers.w3x.ui;

final class TimedLifeBar {
	private TimedLifeBar() {
	}

	/** The part of a timed life bar that is left; a buff without a duration shows an empty bar, not NaN. */
	static float fraction(final float durationRemaining, final float durationMax) {
		return durationMax > 0 ? durationRemaining / durationMax : 0f;
	}
}
