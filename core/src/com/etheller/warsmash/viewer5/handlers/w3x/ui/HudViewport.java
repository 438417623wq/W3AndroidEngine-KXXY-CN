package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/**
 * The interface's viewport with a size choice: the interface is laid out in the units of its 4:3 design, and a larger
 * interface shows a smaller part of that design space on the same screen, anchored at the bottom. The design size is
 * what the layout code reads as the minimum world; the part really fitted to the screen is smaller by the scale. The
 * scale never takes the 4:3 design wider than the screen.
 */
public final class HudViewport extends ExtendViewport {
	private final float designWidth;
	private final float designHeight;
	private float requestedScale = 1;
	private float scale = 1;
	private boolean stretched;
	private boolean unscaled;
	private int screenWidth;
	private int screenHeight;
	private Runnable scaleListener;

	public HudViewport(final float designWidth, final float designHeight, final Camera camera) {
		super(designWidth, designHeight, camera);
		this.designWidth = designWidth;
		this.designHeight = designHeight;
	}

	public void setRequestedScale(final float requestedScale) {
		this.requestedScale = requestedScale;
	}

	/**
	 * The console of the older versions has no art for a wider screen: like the original, the whole 4:3 design is
	 * stretched over the screen instead of being centered, so that the console and the world fill it.
	 */
	public void setStretched(final boolean stretched) {
		this.stretched = stretched;
	}

	/** Called after {@link #setUnscaled} changed the scale, to refit what is laid out beside the camera. */
	public void setScaleListener(final Runnable scaleListener) {
		this.scaleListener = scaleListener;
	}

	/**
	 * A full page or a dialog (score screen, game menu, allies, quests, chat, script dialogs) is laid out at the design's
	 * own size whatever the interface size is: it is wider and taller than the part of the design a larger interface
	 * shows, and its buttons would lie outside the screen. The interface size is back when the page is closed.
	 */
	public void setUnscaled(final boolean unscaled) {
		if (this.unscaled == unscaled) {
			return;
		}
		this.unscaled = unscaled;
		if (this.screenWidth > 0) {
			update(this.screenWidth, this.screenHeight, false);
			centerOnDesign(getCamera());
			getCamera().update();
			if (this.scaleListener != null) {
				this.scaleListener.run();
			}
		}
	}

	/** The scale in force: the one asked for, as far as the screen is wide enough for the 4:3 design at that size. */
	public float getScale() {
		return this.scale;
	}

	@Override
	public void update(final int screenWidth, final int screenHeight, final boolean centerCamera) {
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		final float requestedScale = this.unscaled ? 1 : this.requestedScale;
		if (this.stretched) {
			this.scale = Math.max(1, requestedScale);
			setWorldSize(this.designWidth / this.scale, this.designHeight / this.scale);
			setScreenBounds(0, 0, screenWidth, screenHeight);
			apply(centerCamera);
			return;
		}
		final float wideness = (screenWidth * this.designHeight) / (Math.max(1, screenHeight) * this.designWidth);
		this.scale = Math.max(1, Math.min(requestedScale, wideness));
		setMinWorldWidth(this.designWidth / this.scale);
		setMinWorldHeight(this.designHeight / this.scale);
		super.update(screenWidth, screenHeight, centerCamera);
	}

	@Override
	public float getMinWorldWidth() {
		return this.designWidth;
	}

	@Override
	public float getMinWorldHeight() {
		return this.designHeight;
	}

	/** Where the camera of the interface looks: the design's middle sideways, the visible middle upwards. */
	public void centerOnDesign(final Camera camera) {
		camera.position.set(this.designWidth / 2, Math.min(this.designHeight, getWorldHeight()) / 2, 0);
	}
}
