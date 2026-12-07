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

	public HudViewport(final float designWidth, final float designHeight, final Camera camera) {
		super(designWidth, designHeight, camera);
		this.designWidth = designWidth;
		this.designHeight = designHeight;
	}

	public void setRequestedScale(final float requestedScale) {
		this.requestedScale = requestedScale;
	}

	/** The scale in force: the one asked for, as far as the screen is wide enough for the 4:3 design at that size. */
	public float getScale() {
		return this.scale;
	}

	@Override
	public void update(final int screenWidth, final int screenHeight, final boolean centerCamera) {
		final float wideness = (screenWidth * this.designHeight) / (Math.max(1, screenHeight) * this.designWidth);
		this.scale = Math.max(1, Math.min(this.requestedScale, wideness));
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
