package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.etheller.warsmash.input.touch.TouchHudGeometry;

/** The part of the interface's design space the screen shows, in the design's own units (0.8 across, 0.6 high). */
final class HudScreen {
	private HudScreen() {
	}

	/**
	 * @param out left edge, right edge and top edge of the visible screen, then the bottom and the top of the band
	 *            between the console and the top bar
	 */
	static void bounds(final Viewport viewport, final boolean packageInterface, final float[] out) {
		final ExtendViewport extend = (ExtendViewport) viewport;
		final float minWidth = extend.getMinWorldWidth();
		final float minHeight = extend.getMinWorldHeight();
		out[0] = ((minWidth - viewport.getWorldWidth()) / 2 / minWidth) * TouchHudGeometry.DESIGN_WIDTH;
		out[1] = ((minWidth + viewport.getWorldWidth()) / 2 / minWidth) * TouchHudGeometry.DESIGN_WIDTH;
		out[2] = (viewport.getWorldHeight() / minHeight) * TouchHudGeometry.DESIGN_HEIGHT;
		out[3] = TouchHudGeometry.freeBottom(packageInterface);
		out[4] = TouchHudGeometry.freeTop(out[2], packageInterface);
	}
}
