package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.util.SessionResources;

/**
 * The pulsing red outline round the bar of the Hero Arena scheme's locked target. It lies in the layer of the world
 * bars, under their clip, and is drawn from the bar's own bounds as the bar is drawn in the same frame, so it moves,
 * hides and is cut exactly as the bar is.
 */
final class ArenaLockMarker extends AbstractRenderableFrame {
	/** The outline's gap to the bar and its line, in the bars' units. */
	private static final float GAP = 2;
	private static final float LINE = 3;
	private static final long PULSE_MS = 1000;
	private static final float PULSE_LOW = 0.35f;

	private Texture white;
	private AbstractRenderableFrame top;
	private AbstractRenderableFrame bottom;
	private UIFrame shown;
	private final Rectangle box = new Rectangle();

	ArenaLockMarker(final UIFrame parent) {
		super("SmashArenaLockMarker", parent);
	}

	/**
	 * Puts the outline round a bar for this frame.
	 *
	 * @param top the frame whose top edge and sides the outline takes
	 * @param bottom the frame whose bottom edge it takes, the same one or the mana bar under it
	 * @param shown the frame the bar is shown with: the outline is drawn only while it is
	 */
	void mark(final AbstractRenderableFrame top, final AbstractRenderableFrame bottom, final UIFrame shown) {
		this.top = top;
		this.bottom = bottom;
		this.shown = shown;
		setVisible(true);
	}

	/** The outline's outer edge: round the upper bar's top and sides and the lower bar's bottom, a gap and a line out. */
	static Rectangle outline(final Rectangle upper, final Rectangle lower, final Rectangle out) {
		final float pad = GAP + LINE;
		return out.set(upper.x - pad, lower.y - pad, upper.width + (2 * pad),
				((upper.y + upper.height) - lower.y) + (2 * pad));
	}

	/** The pulse runs on the clock of the screen, so the outline looks the same whatever the game does. */
	static float pulseAlpha(final long nowMs) {
		final double phase = (nowMs % PULSE_MS) / (double) PULSE_MS;
		final float wave = (float) (0.5 - (0.5 * Math.cos(phase * 2 * Math.PI)));
		return PULSE_LOW + ((1 - PULSE_LOW) * wave);
	}

	@Override
	protected void innerPositionBounds(final GameUI gameUI, final Viewport viewport) {
	}

	@Override
	protected void internalRender(final SpriteBatch batch, final BitmapFont baseFont, final GlyphLayout glyphLayout) {
		if (this.white == null) {
			final Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
			pixmap.setColor(1f, 1f, 1f, 1f);
			pixmap.fill();
			this.white = SessionResources.track(new Texture(pixmap));
			pixmap.dispose();
		}
		if ((this.top == null) || !this.shown.isVisible() || !this.top.isVisible()) {
			return;
		}
		final Rectangle box = outline(this.top.getRenderBounds(), this.bottom.getRenderBounds(), this.box);
		final float x = box.x;
		final float y = box.y;
		final float w = box.width;
		final float h = box.height;
		final float line = Math.min(LINE, Math.min(w, h) / 2);
		batch.setColor(1f, 0.16f, 0.12f, pulseAlpha(TimeUtils.millis()));
		batch.draw(this.white, x, y + h - line, w, line);
		batch.draw(this.white, x, y, w, line);
		batch.draw(this.white, x, y + line, line, h - (2 * line));
		batch.draw(this.white, x + w - line, y + line, line, h - (2 * line));
		batch.setColor(1f, 1f, 1f, 1f);
	}
}
