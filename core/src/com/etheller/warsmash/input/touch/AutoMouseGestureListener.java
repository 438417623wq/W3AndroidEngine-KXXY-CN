package com.etheller.warsmash.input.touch;

import java.util.function.Supplier;

import com.badlogic.gdx.Gdx;

/**
 * Gesture listener for the standalone {@link ControlScheme#AUTO_LR} ("Auto L/R") scheme:
 * <ul>
 * <li>One-finger tap: zero-latency context-aware left or right click via {@link AutoMouseResolver} (pure right-click
 * move on open ground, right-click attack/gather/rally/pickup/interact, left-click on UI/own units/shops/minimap).</li>
 * <li>One-finger drag: pans the camera immediately (scaled by pan speed), while drags starting on UI/minimap/inventory
 * or while aiming a command keep their native meaning.</li>
 * <li>One-finger pause ({@code boxHoldMs}) then drag: draws a left-click selection box (with edge scroll).</li>
 * <li>One-finger pause then release (no drag): forces a left click so the player can inspect enemies, select allied
 * units, or select damaged own structures without issuing an order.</li>
 * <li>Long press on the minimap: issues a right-click map-wide move / rally order at that minimap spot.</li>
 * <li>Two-finger tap: cancels an active command / building ghost / carried item, or otherwise sends a fallback right
 * click (e.g. force-walk to a shop or follow an ally).</li>
 * <li>Two-finger drag / pinch: pans and zooms the camera.</li>
 * </ul>
 */
public final class AutoMouseGestureListener implements GestureListener {
	private static final String LOG_TAG = "WarsmashTouch";

	private final GestureListener delegate;
	private final RtsTouchAdapter adapter;
	private final Supplier<TouchTarget> targets;
	private final RtsOverlayState state;
	private final boolean debugLog;

	private boolean panning;
	private boolean uiDrag;
	private boolean boxSelect;
	private boolean boxArmed;
	private boolean minimapLongPress;
	private float panOriginX;
	private float panOriginY;

	public AutoMouseGestureListener(final RtsTouchAdapter adapter, final RtsOverlayState state,
			final boolean debugLog) {
		this(adapter, adapter, () -> TouchTarget.of(Gdx.input.getInputProcessor()), state, debugLog);
	}

	AutoMouseGestureListener(final GestureListener delegate, final RtsTouchAdapter adapter,
			final Supplier<TouchTarget> targets, final RtsOverlayState state, final boolean debugLog) {
		this.delegate = delegate;
		this.adapter = adapter;
		this.targets = targets;
		this.state = state;
		this.debugLog = debugLog;
	}

	private TouchTarget target() {
		return this.targets.get();
	}

	private boolean overUi(final float x, final float y) {
		final TouchTarget target = target();
		if (target == null) {
			return false;
		}
		final int sx = Math.round(x);
		final int sy = Math.round(y);
		return target.isOverClickableUi(sx, sy) || (target.touchOverlaySlotAt(sx, sy) >= 0)
				|| target.isOverMinimap(sx, sy);
	}

	private void resetGesture() {
		this.panning = false;
		this.uiDrag = false;
		this.boxSelect = false;
		this.boxArmed = false;
		this.minimapLongPress = false;
	}

	private void tapPrimary(final float x, final float y, final boolean pen, final boolean placeAtOnce) {
		if (this.adapter != null) {
			this.adapter.tap(x, y, pen, placeAtOnce);
		}
		else {
			this.delegate.tap(x, y, pen);
		}
	}

	@Override
	public void pressed(final float x, final float y, final long timeMillis) {
		resetGesture();
		this.delegate.pressed(x, y, timeMillis);
		this.delegate.pointerAt(x, y);
	}

	@Override
	public void pointerAt(final float x, final float y) {
		this.delegate.pointerAt(x, y);
	}

	@Override
	public void tap(final float x, final float y, final boolean pen) {
		final TouchTarget target = target();
		if (target == null) {
			tapPrimary(x, y, pen, true);
			return;
		}
		final int sx = Math.round(x);
		final int sy = Math.round(y);
		if (target.isOverClickableUi(sx, sy) || (target.touchOverlaySlotAt(sx, sy) >= 0)
				|| target.isOverMinimap(sx, sy)) {
			tapPrimary(x, y, pen, false);
			return;
		}
		final AutoMouseResolver.TargetKind kind = target.autoTargetKindAt(sx, sy);
		final int capabilities = target.autoSelectionCapabilities();
		final AutoMouseResolver.MouseAction action = AutoMouseResolver.resolve(target.hasActiveCommand(),
				target.isPlacingBuilding(), target.isCarryingItem(), kind, capabilities);
		log("auto-lr tap " + sx + "," + sy + " kind=" + kind + " caps=" + capabilities + " -> " + action);
		if (action == AutoMouseResolver.MouseAction.RIGHT_CLICK) {
			this.delegate.secondaryTap(x, y);
		}
		else {
			tapPrimary(x, y, pen, true);
		}
	}

	@Override
	public void secondaryTap(final float x, final float y) {
		this.delegate.secondaryTap(x, y);
	}

	@Override
	public void longPress(final float x, final float y) {
		final TouchTarget target = target();
		final int sx = Math.round(x);
		final int sy = Math.round(y);
		if (target != null) {
			if (target.isOverMinimap(sx, sy)) {
				this.minimapLongPress = true;
				this.state.feedback();
				this.delegate.secondaryTap(x, y);
				log("auto-lr minimap hold -> right click at " + sx + "," + sy);
				return;
			}
			if (target.isOverClickableUi(sx, sy) || (target.touchOverlaySlotAt(sx, sy) >= 0)) {
				this.delegate.longPress(x, y);
				return;
			}
			if (target.skipCinematic()) {
				log("auto-lr long press -> skip cinematic");
				return;
			}
		}
		this.delegate.pointerAt(x, y);
		this.boxArmed = true;
		this.state.feedback();
	}

	@Override
	public void longPressEnd(final float x, final float y) {
		if (this.minimapLongPress) {
			this.minimapLongPress = false;
			return;
		}
		if (this.boxSelect) {
			this.boxArmed = false;
			return;
		}
		final boolean forceLeftClick = this.boxArmed;
		this.boxArmed = false;
		final TouchTarget target = target();
		if (forceLeftClick) {
			if ((target != null) && target.hasActiveCommand() && !target.isPlacingBuilding()) {
				this.delegate.longPressEnd(x, y);
				return;
			}
			if (target != null) {
				target.endTouchHover();
			}
			log("auto-lr hold release -> forced left click at " + Math.round(x) + "," + Math.round(y));
			tapPrimary(x, y, false, true);
			return;
		}
		this.delegate.longPressEnd(x, y);
	}

	@Override
	public void holdTap(final float heldX, final float heldY) {
		this.delegate.holdTap(heldX, heldY);
	}

	@Override
	public float dragSlopFactor(final float x, final float y) {
		return this.delegate.dragSlopFactor(x, y);
	}

	@Override
	public boolean canDragAfterLongPress(final float x, final float y) {
		final TouchTarget target = target();
		if ((target != null) && target.isOverMinimap(Math.round(x), Math.round(y))) {
			return false;
		}
		if (overUi(x, y)) {
			return this.delegate.canDragAfterLongPress(x, y);
		}
		return true;
	}

	@Override
	public void dragStart(final float x, final float y, final boolean pen) {
		if (overUi(x, y)) {
			this.delegate.dragStart(x, y, pen);
			this.uiDrag = true;
			return;
		}
		final TouchTarget target = target();
		if ((target != null) && (target.hasActiveCommand() || target.isCarryingItem())) {
			this.delegate.dragStart(x, y, pen);
			this.uiDrag = true;
			return;
		}
		if (this.boxArmed) {
			this.boxSelect = true;
			this.delegate.dragStart(x, y, pen);
			return;
		}
		this.panning = true;
		this.panOriginX = x;
		this.panOriginY = y;
		this.delegate.panStart(x, y);
	}

	@Override
	public void drag(final float x, final float y) {
		if (this.uiDrag || this.boxSelect) {
			this.delegate.drag(x, y);
			return;
		}
		if (this.panning) {
			final float speed = this.state.panSpeed();
			this.delegate.pan(this.panOriginX + ((x - this.panOriginX) * speed),
					this.panOriginY + ((y - this.panOriginY) * speed));
		}
	}

	@Override
	public void dragEnd(final float x, final float y) {
		if (this.uiDrag) {
			this.uiDrag = false;
			this.delegate.dragEnd(x, y);
			return;
		}
		if (this.boxSelect) {
			this.boxSelect = false;
			this.boxArmed = false;
			this.delegate.dragEnd(x, y);
			return;
		}
		if (this.panning) {
			this.panning = false;
			final float speed = this.state.panSpeed();
			this.delegate.panEnd(this.panOriginX + ((x - this.panOriginX) * speed),
					this.panOriginY + ((y - this.panOriginY) * speed));
		}
	}

	@Override
	public void panStart(final float x, final float y) {
		this.panning = false;
		this.panOriginX = x;
		this.panOriginY = y;
		this.delegate.panStart(x, y);
	}

	@Override
	public void pan(final float x, final float y) {
		final float speed = this.state.panSpeed();
		this.delegate.pan(this.panOriginX + ((x - this.panOriginX) * speed),
				this.panOriginY + ((y - this.panOriginY) * speed));
	}

	@Override
	public void panEnd(final float x, final float y) {
		final float speed = this.state.panSpeed();
		this.delegate.panEnd(this.panOriginX + ((x - this.panOriginX) * speed),
				this.panOriginY + ((y - this.panOriginY) * speed));
	}

	@Override
	public void zoom(final float steps) {
		this.delegate.zoom(steps);
	}

	@Override
	public void twoFingerTap(final float x, final float y) {
		final TouchTarget target = target();
		if (target != null) {
			if (target.isCarryingItem()) {
				target.cancelCarriedItem();
				log("auto-lr two finger tap -> cancel carried item");
				return;
			}
			if (target.hasActiveCommand() || target.isPlacingBuilding()) {
				this.delegate.twoFingerTap(x, y);
				return;
			}
			if (!overUi(x, y)) {
				this.delegate.secondaryTap(x, y);
				log("auto-lr two finger tap -> fallback right click");
				return;
			}
		}
		this.delegate.twoFingerTap(x, y);
	}

	@Override
	public void cancel() {
		resetGesture();
		this.delegate.cancel();
	}

	private void log(final String message) {
		if (this.debugLog && (Gdx.app != null)) {
			Gdx.app.log(LOG_TAG, message);
		}
	}
}
