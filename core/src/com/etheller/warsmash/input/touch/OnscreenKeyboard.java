package com.etheller.warsmash.input.touch;

/**
 * How much of the bottom of the screen the platform's on-screen keyboard covers. The game surface stays full screen
 * under the keyboard (it is neither resized nor panned), so text lines that sit low have to move up by themselves.
 */
public final class OnscreenKeyboard {
	private static volatile int coveredHeightPixels;
	private static volatile boolean physicalKeyboard;

	private OnscreenKeyboard() {
	}

	/** Set by the platform when the keyboard opens, closes or changes height. */
	public static void setCoveredHeightPixels(final int pixels) {
		coveredHeightPixels = Math.max(0, pixels);
	}

	/** Set by the platform while a physical keyboard is connected: text boxes then need no on-screen keyboard. */
	public static void setPhysicalKeyboard(final boolean present) {
		physicalKeyboard = present;
	}

	public static boolean isPhysicalKeyboard() {
		return physicalKeyboard;
	}

	public static int getCoveredHeightPixels() {
		return coveredHeightPixels;
	}
}
