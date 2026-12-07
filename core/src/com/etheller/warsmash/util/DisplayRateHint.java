package com.etheller.warsmash.util;

/**
 * Lets a platform tell its display what frame rate the game is capped at, so a screen that can change its refresh rate
 * runs at one the cap fits instead of drawing frames that are thrown away. The platform installs one at start.
 */
public interface DisplayRateHint {
	/** @param fps the frame rate cap, 0 for none */
	void frameCap(int fps);

	final class Holder {
		private static volatile DisplayRateHint installed;

		private Holder() {
		}

		public static void install(final DisplayRateHint hint) {
			installed = hint;
		}

		public static void frameCap(final int fps) {
			final DisplayRateHint hint = installed;
			if (hint != null) {
				hint.frameCap(fps);
			}
		}
	}
}
