package com.etheller.warsmash.launcher;

/** The warm light inside the classic skin's chosen tab: black at its rim, parchment gold in the middle. */
public final class TabGlow {
	private static final float RED = 112;
	private static final float GREEN = 101;
	private static final float BLUE = 68;

	private TabGlow() {
	}

	/** The colour at a point of the glow, each axis from -1 (left, top) to 1 (right, bottom). */
	public static int argb(final float nx, final float ny) {
		final float x = Math.min(1, Math.abs(nx));
		final float y = Math.min(1, Math.abs(ny));
		final float light = (1 - (float) Math.pow(x, 2.2)) * (1 - (float) Math.pow(y, 1.8));
		return 0xFF000000 | (Math.round(RED * light) << 16) | (Math.round(GREEN * light) << 8)
				| Math.round(BLUE * light);
	}

	/** The glow as a width x height picture of ARGB pixels. */
	public static int[] pixels(final int width, final int height) {
		final int[] out = new int[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				out[(y * width) + x] = argb((((x + 0.5f) * 2) / width) - 1, (((y + 0.5f) * 2) / height) - 1);
			}
		}
		return out;
	}
}
