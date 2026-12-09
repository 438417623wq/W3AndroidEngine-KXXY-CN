package com.etheller.warsmash.android.hall;

/** Keeps the information card inside the screen and beside the dot whenever there is room. */
final class HallOverlayPlacement {
	final float x;
	final float y;

	private HallOverlayPlacement(final float x, final float y) {
		this.x = x;
		this.y = y;
	}

	static HallOverlayPlacement calculate(final int width, final int height, final float dotX, final float dotY,
			final int touchSize, final int cardWidth, final int cardHeight, final int margin, final int gap) {
		float x = dotX + (touchSize / 2f) > width / 2f ? dotX + touchSize - cardWidth : dotX;
		float y;
		if (dotY + touchSize + gap + cardHeight <= height - margin) {
			y = dotY + touchSize + gap;
		}
		else if (dotY - gap - cardHeight >= margin) {
			y = dotY - gap - cardHeight;
		}
		else {
			// Landscape screens often have no room above OR below; clamping above would cover the dot.
			y = dotY + (touchSize - cardHeight) / 2f;
			if (dotX - gap - cardWidth >= margin) {
				x = dotX - gap - cardWidth;
			}
			else if (dotX + touchSize + gap + cardWidth <= width - margin) {
				x = dotX + touchSize + gap;
			}
			// If neither side fits, the dot remains above the card in drawing and touch order.
		}
		return new HallOverlayPlacement(clamp(x, margin, width - cardWidth - margin),
				clamp(y, margin, height - cardHeight - margin));
	}

	private static float clamp(final float value, final int min, final int max) {
		return Math.max(min, Math.min(Math.max(min, max), value));
	}
}
