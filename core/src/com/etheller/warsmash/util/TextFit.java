package com.etheller.warsmash.util;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;

/** Cuts a line of text to a width, with the ellipsis the other fixed-width texts of the interface use. */
public final class TextFit {
	private static final String ELLIPSIS = "...";
	private static final GlyphLayout LAYOUT = new GlyphLayout();

	private TextFit() {
	}

	/** The text, or its longest start that fits maxWidth with an ellipsis after it. Allocates; cache the result. */
	public static String cut(final BitmapFont font, final String text, final float maxWidth) {
		if ((text == null) || text.isEmpty() || (maxWidth <= 0) || (width(font, text) <= maxWidth)) {
			return text;
		}
		int low = 0;
		int high = text.length() - 1;
		while (low < high) {
			final int mid = (low + high + 1) >>> 1;
			if (width(font, text.substring(0, mid).trim() + ELLIPSIS) <= maxWidth) {
				low = mid;
			}
			else {
				high = mid - 1;
			}
		}
		return text.substring(0, low).trim() + ELLIPSIS;
	}

	private static float width(final BitmapFont font, final String text) {
		LAYOUT.setText(font, text);
		return LAYOUT.width;
	}
}
