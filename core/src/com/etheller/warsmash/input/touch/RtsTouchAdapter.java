package com.etheller.warsmash.input.touch;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;

/**
 * Gives gestures their mouse meaning on whichever screen owns input: tap is a left click, a long press is a right
 * click (an order) the moment it is recognized, one finger drag is a left drag (selection box), two finger drag is a
 * middle drag (camera) and pinch steps are wheel steps. On an interface button a long press shows the tooltip, and on
 * a button with autocast it is the right click that toggles it. A two finger tap cancels an active command.
 * <p>
 * While a command waits for a target, a one finger drag aims instead of drawing a box: the cursor follows the finger
 * (raised above it for a building, so the ghost is not hidden under the finger) and releasing casts. A building ghost
 * is only put down on release; tapping the ghost builds there and tapping elsewhere moves it. A ghost that was put
 * down belongs to its map point, so the cursor follows that point when the camera moves.
 * <p>
 * An item is carried as the mouse carries it: a drag from an inventory slot, at once or after holding the slot (the
 * hold alone only shows the tooltip), picks the item up and its icon follows the finger. Releasing it on another slot
 * moves it there, in the world drops it at the point or gives it to the unit there, and on its own slot or elsewhere on
 * the interface puts it back.
 */
public final class RtsTouchAdapter implements GestureListener {
	private static final String LOG_TAG = "WarsmashTouch";
	private final TouchSettings settings;
	private final boolean debugLog;
	private final java.util.function.Supplier<InputProcessor> processors;
	private static final int SHIFT_SLOT = 10;
	private static final int BOX_READY_VIBRATION_MS = 15;
	/** A drag from an item slot picks the item up, so a tap there may drift further before it becomes one. */
	private static final float INVENTORY_DRAG_SLOPS = 2.5f;
	/** How much one step of a pinch changes the eye distance. */
	private static final float ZOOM_STEP = 1.08f;
	private volatile boolean longPressOrders;
	private boolean aiming;
	/** A drag that means nothing: from the control group bar, or from a slot without an item. */
	private boolean inertDrag;
	private int groupDragSlot = -1;
	private boolean itemDrag;
	private int itemDragSlot = -1;
	private boolean aimingBuilding;
	private float aimX;
	private float aimY;
	private int aimStartCursorX;
	private int aimStartCursorY;
	private boolean ghostPlaced;
	private float ghostX;
	private float ghostY;
	private final float[] ghostWorld = new float[3];
	private final float[] ghostScreen = new float[2];
	private final EdgeScroll edgeScroll;
	private final float[] scrollBounds = new float[4];
	private float dragX;
	private float dragY;
	private long lastUpdateMs = -1;

	public RtsTouchAdapter(final TouchSettings settings, final boolean debugLog) {
		this(settings, debugLog, () -> Gdx.input.getInputProcessor());
	}

	RtsTouchAdapter(final TouchSettings settings, final boolean debugLog,
			final java.util.function.Supplier<InputProcessor> processors) {
		this.settings = settings;
		this.debugLog = debugLog;
		this.processors = processors;
		this.edgeScroll = new EdgeScroll(settings.edgeScrollZonePx, settings.edgeScrollSpeed);
	}

	/** While a finger drags a box, an aimed command or a ghost near the edge, the camera scrolls under it. */
	private void updateEdgeScroll(final long nowMs) {
		final float dt = (this.lastUpdateMs < 0) ? 0 : (nowMs - this.lastUpdateMs) / 1000f;
		this.lastUpdateMs = nowMs;
		if (!this.edgeScroll.kind().scrolls) {
			return;
		}
		final TouchTarget target = target();
		final InputProcessor processor = processor();
		if ((target == null) || (processor == null) || !target.touchScrollBounds(this.scrollBounds)) {
			this.edgeScroll.reset();
			return;
		}
		if (!this.edgeScroll.update(this.dragX, this.dragY, this.scrollBounds[0], this.scrollBounds[1],
				this.scrollBounds[2], this.scrollBounds[3], dt)) {
			return;
		}
		target.touchScroll(this.edgeScroll.x(), this.edgeScroll.y());
		// The box, the target and the ghost belong to the point under the finger, which the camera moves away from.
		if (this.aiming) {
			aimAt(processor, this.dragX, this.dragY);
		}
		else if (this.edgeScroll.kind() == EdgeScroll.Kind.BOX) {
			VirtualCursor.moveTo(Math.round(this.dragX), Math.round(this.dragY));
			processor.touchDragged(Math.round(this.dragX), Math.round(this.dragY), 0);
		}
	}

	private void putGhost(final TouchTarget target, final float x, final float y) {
		if (!target.screenToWorld(Math.round(x), Math.round(y), this.ghostWorld)) {
			// Off the map: the ghost stays where it last was.
			return;
		}
		this.ghostX = x;
		this.ghostY = y;
		this.ghostPlaced = true;
	}

	/** Called once a frame after the gestures of the frame. */
	void update(final long nowMs) {
		updateEdgeScroll(nowMs);
		if (!this.ghostPlaced) {
			return;
		}
		final TouchTarget target = target();
		if ((target == null) || !target.isPlacingBuilding()) {
			this.ghostPlaced = false;
			return;
		}
		if (this.aiming) {
			return;
		}
		target.worldToScreen(this.ghostWorld, this.ghostScreen);
		// Only on a real change: the cursor may rest on a button under a finger in the meantime.
		if ((Math.round(this.ghostScreen[0]) != Math.round(this.ghostX))
				|| (Math.round(this.ghostScreen[1]) != Math.round(this.ghostY))) {
			this.ghostX = this.ghostScreen[0];
			this.ghostY = this.ghostScreen[1];
			moveTo(processor(), this.ghostX, this.ghostY);
		}
	}

	private void aimAt(final InputProcessor processor, final float x, final float y) {
		this.aimX = x;
		this.aimY = this.aimingBuilding ? Math.max(0, y - this.settings.buildAimOffsetPx) : y;
		moveTo(processor, this.aimX, this.aimY);
	}

	/** With double tap orders a long press on the world gives no order; on the interface it keeps its meaning. */
	void setLongPressOrders(final boolean longPressOrders) {
		this.longPressOrders = longPressOrders;
	}

	private InputProcessor processor() {
		return this.processors.get();
	}

	private TouchTarget target() {
		return TouchTarget.of(processor());
	}

	private static void moveTo(final InputProcessor processor, final float x, final float y) {
		VirtualCursor.moveTo(Math.round(x), Math.round(y));
		processor.mouseMoved(Math.round(x), Math.round(y));
	}

	private static void click(final InputProcessor processor, final float x, final float y, final int button) {
		processor.touchDown(Math.round(x), Math.round(y), 0, button);
		processor.touchUp(Math.round(x), Math.round(y), 0, button);
	}

	@Override
	public void pointerAt(final float x, final float y) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		// The finger may still become a two finger pan, so the ghost waits for a tap or a drag before it moves.
		if ((target != null) && VirtualCursor.isFingerInput() && target.isPlacingBuilding()
				&& !target.isOverClickableUi(Math.round(x), Math.round(y))) {
			return;
		}
		if (processor != null) {
			moveTo(processor, x, y);
		}
	}

	@Override
	public void tap(final float x, final float y, final boolean pen) {
		tap(x, y, pen, false);
	}

	/**
	 * @param placeAtOnce true under the RTS scheme, where one tap is one click: a building goes down where the finger
	 *            fell instead of taking a second tap to confirm. A spot the game refuses leaves the ghost standing, so
	 *            the player can simply tap somewhere else.
	 */
	public void tap(final float x, final float y, final boolean pen, final boolean placeAtOnce) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		final int slot = (target == null) ? -1 : target.touchOverlaySlotAt(Math.round(x), Math.round(y));
		if (slot == SHIFT_SLOT) {
			return;
		}
		if (slot >= 0) {
			// A group button taps out the same three things a keyboard does with the digits: a bare tap selects the
			// group, Shift stores the selection into it, Ctrl overwrites it. Ctrl wins when both are held, as it does
			// in the engine's own digit handling.
			final boolean add = VirtualModifiers.isShiftDown();
			if (add || VirtualModifiers.isControlDown()) {
				target.assignControlGroupSlot(slot, add);
				log("assign group slot " + slot + (add ? " (add)" : " (overwrite)"));
			}
			else {
				target.selectControlGroupSlot(slot);
				log("select group slot " + slot);
			}
			return;
		}
		if ((processor != null) && (target != null) && target.isPlacingBuilding()
				&& !target.isOverClickableUi(Math.round(x), Math.round(y))) {
			if (this.ghostPlaced
					&& (Math.hypot(x - this.ghostX, y - this.ghostY) <= this.settings.ghostTapRadiusPx)) {
				moveTo(processor, this.ghostX, this.ghostY);
				click(processor, this.ghostX, this.ghostY, Input.Buttons.LEFT);
				this.ghostPlaced = target.isPlacingBuilding();
				log("tap on ghost -> build" + (this.ghostPlaced ? " refused, ghost kept" : ""));
			}
			else {
				moveTo(processor, x, y);
				putGhost(target, x, y);
				if (placeAtOnce) {
					click(processor, x, y, Input.Buttons.LEFT);
					this.ghostPlaced = target.isPlacingBuilding();
					log("tap -> build at " + (int) x + "," + (int) y
							+ (this.ghostPlaced ? " refused, ghost kept" : ""));
				}
				else {
					log("ghost moved to " + (int) x + "," + (int) y);
				}
			}
			return;
		}
		this.ghostPlaced = false;
		if (processor != null) {
			moveTo(processor, x, y);
			click(processor, x, y, Input.Buttons.LEFT);
			log("tap " + (int) x + "," + (int) y);
			if ((target != null) && !pen) {
				target.endTouchHover();
			}
		}
	}

	@Override
	public void secondaryTap(final float x, final float y) {
		final InputProcessor processor = processor();
		if (processor != null) {
			moveTo(processor, x, y);
			click(processor, x, y, Input.Buttons.RIGHT);
			log("pen button tap " + (int) x + "," + (int) y + " -> right click");
		}
	}

	/** A custom key that stands for a mouse button clicks where the cursor is, as the real button would. */
	public void clickAtCursor(final int button) {
		final InputProcessor processor = processor();
		if (processor != null) {
			click(processor, VirtualCursor.getX(), VirtualCursor.getY(), button);
			log("key click button " + button + " at " + VirtualCursor.getX() + "," + VirtualCursor.getY());
		}
	}

	@Override
	public void attackMoveTap(final float x, final float y) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		if ((processor == null) || (target == null)) {
			secondaryTap(x, y);
			return;
		}
		moveTo(processor, x, y);
		target.attackMoveAt(Math.round(x), Math.round(y));
		log("tap order " + (int) x + "," + (int) y + " -> attack move");
	}

	@Override
	public void longPress(final float x, final float y) {
		final InputProcessor processor = processor();
		if (processor == null) {
			return;
		}
		if ((processor instanceof SliderHost) && ((SliderHost) processor).isOverSlider(Math.round(x), Math.round(y))) {
			moveTo(processor, x, y);
			return;
		}
		final TouchTarget target = target();
		if ((target != null) && target.skipCinematic()) {
			log("long press -> skip cinematic");
			return;
		}
		moveTo(processor, x, y);
		final int slot = (target == null) ? -1 : target.touchOverlaySlotAt(Math.round(x), Math.round(y));
		if ((slot >= 0) && (slot != SHIFT_SLOT)) {
			target.assignControlGroupSlot(slot, VirtualModifiers.isShiftDown());
			log("assign group slot " + slot);
			return;
		}
		if (slot == SHIFT_SLOT) {
			return;
		}
		if ((target != null) && target.isOverAutocastButton(Math.round(x), Math.round(y))) {
			click(processor, x, y, Input.Buttons.RIGHT);
			log("long press on autocast button -> right click");
			return;
		}
		if ((target != null) && target.isOverClickableUi(Math.round(x), Math.round(y))) {
			log("long press on interface: tooltip only");
			return;
		}
		if (this.longPressOrders) {
			click(processor, x, y, Input.Buttons.RIGHT);
			log("long press on the world: right click");
		}
		else {
			log("long press on the world: no order");
		}
	}

	@Override
	public float dragSlopFactor(final float x, final float y) {
		final TouchTarget target = target();
		return ((target != null) && target.isOverInventorySlot(Math.round(x), Math.round(y))) ? INVENTORY_DRAG_SLOPS
				: 1;
	}

	@Override
	public boolean canDragAfterLongPress(final float x, final float y) {
		final InputProcessor processor = processor();
		if ((processor instanceof SliderHost) && ((SliderHost) processor).isOverSlider(Math.round(x), Math.round(y))) {
			return true;
		}
		final TouchTarget target = target();
		// A finger that rested on the world while aiming a spell aims on as it moves, like one that moved at once.
		return (target != null) && ((target.inventorySlotAt(Math.round(x), Math.round(y)) >= 0)
				|| target.hasActiveCommand());
	}

	@Override
	public void longPressEnd(final float x, final float y) {
		final TouchTarget target = target();
		if (target == null) {
			return;
		}
		target.endTouchHover();
		final int sx = Math.round(x);
		final int sy = Math.round(y);
		final InputProcessor processor = processor();
		// A spell aimed with a finger that rested to see the area is cast where it lifts, as after a tap.
		if ((processor != null) && target.hasActiveCommand() && !target.isPlacingBuilding()
				&& !target.isOverClickableUi(sx, sy) && (target.pointKindAt(sx, sy) != PointKind.INTERFACE)) {
			moveTo(processor, x, y);
			click(processor, x, y, Input.Buttons.LEFT);
			log("hold released with a spell -> cast at " + sx + "," + sy);
		}
	}

	@Override
	public void holdTap(final float heldX, final float heldY) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		// The hold itself has already toggled autocast; a second right click would only undo it.
		if ((processor != null) && (target != null)
				&& target.isOverClickableUi(Math.round(heldX), Math.round(heldY))
				&& !target.isOverAutocastButton(Math.round(heldX), Math.round(heldY))) {
			click(processor, heldX, heldY, Input.Buttons.RIGHT);
			log("hold and tap -> right click on button (item pick up)");
		}
	}

	@Override
	public void dragStart(final float x, final float y, final boolean pen) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		this.dragX = x;
		this.dragY = y;
		this.edgeScroll.setKind(EdgeScroll.Kind.INTERFACE);
		final int overlaySlot = (target == null) ? -1 : target.touchOverlaySlotAt(Math.round(x), Math.round(y));
		if (overlaySlot >= 0) {
			this.inertDrag = true;
			if (overlaySlot < SHIFT_SLOT) {
				this.groupDragSlot = overlaySlot;
				target.dragControlGroupSlot(overlaySlot, Math.round(x), Math.round(y), false);
			}
			return;
		}
		if ((processor != null) && (target != null) && target.isOverInventorySlot(Math.round(x), Math.round(y))) {
			target.endTouchHover();
			target.cancelCarriedItem();
			moveTo(processor, x, y);
			click(processor, x, y, Input.Buttons.RIGHT);
			if (target.isCarryingItem()) {
				this.itemDrag = true;
				this.edgeScroll.setKind(EdgeScroll.Kind.ITEM);
				this.itemDragSlot = target.inventorySlotAt(Math.round(x), Math.round(y));
				log("item picked up from slot " + this.itemDragSlot);
			}
			else {
				this.inertDrag = true;
				log("drag from a slot without an item");
			}
			return;
		}
		if ((processor != null) && (target != null) && target.hasActiveCommand()
				&& !target.isOverClickableUi(Math.round(x), Math.round(y))) {
			this.aiming = true;
			this.aimingBuilding = target.isPlacingBuilding() && !pen;
			this.aimStartCursorX = VirtualCursor.getX();
			this.aimStartCursorY = VirtualCursor.getY();
			this.edgeScroll.setKind(this.aimingBuilding ? EdgeScroll.Kind.BUILDING : EdgeScroll.Kind.AIM);
			aimAt(processor, x, y);
			log("aim start" + (this.aimingBuilding ? " (building)" : ""));
			return;
		}
		if (processor != null) {
			moveTo(processor, x, y);
			processor.touchDown(Math.round(x), Math.round(y), 0, Input.Buttons.LEFT);
			// A drag that began on a button, the minimap or a slider belongs to it and never scrolls.
			if ((target != null) && !target.isOverInterface(Math.round(x), Math.round(y))) {
				this.edgeScroll.setKind(EdgeScroll.Kind.BOX);
			}
			log("drag start " + (int) x + "," + (int) y);
		}
	}

	@Override
	public void drag(final float x, final float y) {
		this.dragX = x;
		this.dragY = y;
		if (this.inertDrag) {
			final TouchTarget target = target();
			if ((this.groupDragSlot >= 0) && (target != null)) {
				target.dragControlGroupSlot(this.groupDragSlot, Math.round(x), Math.round(y), false);
			}
			return;
		}
		final InputProcessor processor = processor();
		if ((processor != null) && (this.aiming || this.itemDrag)) {
			if (this.itemDrag) {
				moveTo(processor, x, y);
			}
			else {
				aimAt(processor, x, y);
			}
			return;
		}
		if (processor != null) {
			VirtualCursor.moveTo(Math.round(x), Math.round(y));
			processor.touchDragged(Math.round(x), Math.round(y), 0);
		}
	}

	@Override
	public void dragEnd(final float x, final float y) {
		this.edgeScroll.setKind(EdgeScroll.Kind.NONE);
		if (this.inertDrag) {
			this.inertDrag = false;
			final TouchTarget target = target();
			if ((this.groupDragSlot >= 0) && (target != null)) {
				target.dragControlGroupSlot(this.groupDragSlot, Math.round(x), Math.round(y), true);
			}
			this.groupDragSlot = -1;
			return;
		}
		final InputProcessor processor = processor();
		if (this.itemDrag) {
			this.itemDrag = false;
			final TouchTarget target = target();
			if ((processor != null) && (target != null)) {
				moveTo(processor, x, y);
				releaseItem(processor, target, x, y);
				target.endTouchHover();
			}
			return;
		}
		if ((processor != null) && this.aiming) {
			this.aiming = false;
			aimAt(processor, x, y);
			final TouchTarget target = target();
			if ((target != null) && target.isPlacingBuilding()) {
				putGhost(target, this.aimX, this.aimY);
				log("ghost placed at " + (int) this.aimX + "," + (int) this.aimY);
			}
			else {
				click(processor, this.aimX, this.aimY, Input.Buttons.LEFT);
				log("aim release -> cast at " + (int) this.aimX + "," + (int) this.aimY);
			}
			return;
		}
		if (processor != null) {
			moveTo(processor, x, y);
			processor.touchUp(Math.round(x), Math.round(y), 0, Input.Buttons.LEFT);
			log("drag end " + (int) x + "," + (int) y);
		}
	}

	private void releaseItem(final InputProcessor processor, final TouchTarget target, final float x, final float y) {
		if (!target.isCarryingItem()) {
			log("item released, but it is no longer carried");
			return;
		}
		final int slot = target.inventorySlotAt(Math.round(x), Math.round(y));
		if (slot == this.itemDragSlot) {
			target.cancelCarriedItem();
			log("item released on its own slot -> put back");
		}
		else if (slot >= 0) {
			// A right click on a slot moves the carried item there, as with the mouse.
			click(processor, x, y, Input.Buttons.RIGHT);
			log("item released on slot " + slot);
		}
		else if (target.isOverInterface(Math.round(x), Math.round(y))) {
			target.cancelCarriedItem();
			log("item released on the interface -> put back");
		}
		else {
			// A left click in the world drops the item at the point or gives it to the unit there.
			click(processor, x, y, Input.Buttons.LEFT);
			log("item released in the world");
		}
	}

	@Override
	public boolean panOnDrag(final float x, final float y) {
		final InputProcessor processor = processor();
		if ((processor instanceof SliderHost) && ((SliderHost) processor).isOverSlider(Math.round(x), Math.round(y))) {
			return false;
		}
		final TouchTarget target = target();
		if (target == null) {
			return false;
		}
		final int sx = Math.round(x);
		final int sy = Math.round(y);
		return !target.hasActiveCommand() && !target.isPlacingBuilding() && !target.isCarryingItem()
				&& (target.touchOverlaySlotAt(sx, sy) < 0) && !target.isOverInterface(sx, sy)
				&& (target.pointKindAt(sx, sy) != PointKind.INTERFACE);
	}

	@Override
	public void boxReady() {
		if (Gdx.input != null) {
			Gdx.input.vibrate(BOX_READY_VIBRATION_MS);
		}
		log("box ready");
	}

	@Override
	public void panStart(final float x, final float y) {
		final InputProcessor processor = processor();
		if (processor != null) {
			processor.touchDown(Math.round(x), Math.round(y), 0, Input.Buttons.MIDDLE);
			this.edgeScroll.setKind(EdgeScroll.Kind.PAN);
			log("pan start");
		}
	}

	@Override
	public void pan(final float x, final float y) {
		final InputProcessor processor = processor();
		if (processor != null) {
			processor.touchDragged(Math.round(x), Math.round(y), 0);
		}
	}

	@Override
	public void panEnd(final float x, final float y) {
		final InputProcessor processor = processor();
		if (processor != null) {
			processor.touchUp(Math.round(x), Math.round(y), 0, Input.Buttons.MIDDLE);
			this.edgeScroll.setKind(EdgeScroll.Kind.NONE);
			log("pan end");
		}
	}

	public void zoomStep(final int direction) {
		// A pinch moves the eye itself rather than stepping through the map's camera presets: two fingers that spread
		// apart pull the view in, two that close pull it back and show more of the map.
		if (direction != 0) {
			RtsOverlayState.get().zoomBy(direction > 0 ? 1f / ZOOM_STEP : ZOOM_STEP);
			log("zoom " + direction);
		}
	}

	/**
	 * The same pinch, but as part of a step: the gesture recognition the engine now shares reports how far the fingers
	 * have spread since the last frame, so the camera follows them and holds where they stop.
	 */
	public void zoom(final float steps) {
		if (steps != 0f) {
			RtsOverlayState.get().zoomBy((float) Math.pow(ZOOM_STEP, -steps));
			log("zoom " + steps);
		}
	}

	@Override
	public void twoFingerTap(final float x, final float y) {
		final InputProcessor processor = processor();
		final TouchTarget target = target();
		if ((processor != null) && (target != null) && target.hasActiveCommand()) {
			click(processor, x, y, Input.Buttons.RIGHT);
			log("two finger tap -> cancel command");
		}
	}

	@Override
	public void cancel() {
		final InputProcessor processor = processor();
		if ((processor != null) && this.aiming && this.aimingBuilding) {
			// A second finger turned the drag into a pan, so the ghost goes back to where it was before the drag.
			moveTo(processor, this.aimStartCursorX, this.aimStartCursorY);
		}
		final TouchTarget target = target();
		if (this.itemDrag && (target != null)) {
			target.cancelCarriedItem();
		}
		this.aiming = false;
		this.itemDrag = false;
		this.inertDrag = false;
		if ((this.groupDragSlot >= 0) && (target != null)) {
			target.dragControlGroupSlot(-1, 0, 0, false);
		}
		this.groupDragSlot = -1;
		this.edgeScroll.setKind(EdgeScroll.Kind.NONE);
		if (target != null) {
			target.cancelPointerDrag();
		}
		log("cancel");
	}

	/** A building ghost must not keep moving the cursor after this mode has closed. */
	void deactivate() {
		cancel();
		this.ghostPlaced = false;
	}

	private void log(final String message) {
		if (this.debugLog) {
			Gdx.app.log(LOG_TAG, message);
		}
	}
}
