package com.etheller.warsmash.input.touch;

/**
 * What the RTS scheme and its floating layer keep in common: the feel of the gestures, which native controls stay on
 * screen, and the custom key layout. The engine reads it from its rendering and input code, the Android overlay writes
 * it, so both always agree without either owning the other.
 */
public final class RtsOverlayState {
	public static final float MIN_PAN_SPEED = 0.5f;
	public static final float MAX_PAN_SPEED = 2f;
	public static final long MIN_BOX_HOLD_MS = 120;
	public static final long MAX_BOX_HOLD_MS = 500;
	public static final float MIN_ZOOM = 0.5f;
	public static final float MAX_ZOOM = 2f;
	/** Zoom steps one whole turn of the slider spans; the camera moves in whole presets. */
	private static final float ZOOM_STEPS_PER_UNIT = 4f;

	private static final RtsOverlayState INSTANCE = new RtsOverlayState();

	public static RtsOverlayState get() {
		return INSTANCE;
	}

	private volatile float panSpeed = 1f;
	private volatile long boxHoldMs = 260;
	private volatile float zoom = 1f;
	private volatile boolean rightButton;
	private volatile boolean groupBarVisible = true;
	private volatile boolean shiftVisible = true;
	private volatile boolean keyLayerVisible = true;
	private volatile RtsLayoutBook book = RtsLayoutBook.fresh();
	private volatile Runnable feedback;
	private volatile boolean zoomDirty;

	private RtsOverlayState() {
	}

	public float panSpeed() {
		return this.panSpeed;
	}

	public void setPanSpeed(final float panSpeed) {
		this.panSpeed = clamp(panSpeed, MIN_PAN_SPEED, MAX_PAN_SPEED);
	}

	public long boxHoldMs() {
		return this.boxHoldMs;
	}

	public void setBoxHoldMs(final long boxHoldMs) {
		this.boxHoldMs = Math.max(MIN_BOX_HOLD_MS, Math.min(MAX_BOX_HOLD_MS, boxHoldMs));
	}

	public float zoom() {
		return this.zoom;
	}

	/** @param zoom 1 is the camera as the map made it; above it moves nearer, below it farther */
	public void setZoom(final float zoom) {
		final float next = clamp(zoom, MIN_ZOOM, MAX_ZOOM);
		if (Math.abs(next - this.zoom) > 0.001f) {
			this.zoom = next;
			this.zoomDirty = true;
		}
	}

	/** How many camera presets away from the map's own view the slider asks for. */
	public int zoomSteps() {
		return Math.round((this.zoom - 1f) * ZOOM_STEPS_PER_UNIT);
	}

	/** Whether the slider moved since the engine last applied it. */
	public boolean zoomDirty() {
		return this.zoomDirty;
	}

	/** Cleared once the camera has been moved, so zooming by hand afterwards keeps its effect. */
	public void clearZoomDirty() {
		this.zoomDirty = false;
	}

	public boolean rightButton() {
		return this.rightButton;
	}

	public void setRightButton(final boolean rightButton) {
		this.rightButton = rightButton;
	}

	public void toggleRightButton() {
		this.rightButton = !this.rightButton;
		feedback();
	}

	public boolean groupBarVisible() {
		return this.groupBarVisible;
	}

	public void setGroupBarVisible(final boolean visible) {
		this.groupBarVisible = visible;
	}

	public boolean shiftVisible() {
		return this.shiftVisible;
	}

	public void setShiftVisible(final boolean visible) {
		this.shiftVisible = visible;
	}

	public boolean keyLayerVisible() {
		return this.keyLayerVisible;
	}

	public void setKeyLayerVisible(final boolean visible) {
		this.keyLayerVisible = visible;
	}

	public RtsKeyLayout layout() {
		return this.book.activeLayout();
	}

	/** Replaces what the active layout holds, keeping the other layouts of the book untouched. */
	public void setLayout(final RtsKeyLayout layout) {
		this.book.active().setLayout((layout == null) ? RtsKeyLayout.defaultLayout() : layout);
	}

	public RtsLayoutBook book() {
		return this.book;
	}

	public void setBook(final RtsLayoutBook book) {
		this.book = (book == null) ? RtsLayoutBook.fresh() : book;
	}

	/** @return whether the book knew that layout; the active one then changes at once */
	public boolean selectLayout(final String id) {
		return this.book.select(id);
	}

	public String activeLayoutName() {
		return this.book.active().name();
	}

	/** A short shake the platform may give when a gesture changes state; harmless when the platform sets none. */
	public void feedback() {
		final Runnable runnable = this.feedback;
		if (runnable != null) {
			runnable.run();
		}
	}

	public void setFeedback(final Runnable feedback) {
		this.feedback = feedback;
	}

	private static float clamp(final float value, final float min, final float max) {
		return Math.max(min, Math.min(max, value));
	}
}
