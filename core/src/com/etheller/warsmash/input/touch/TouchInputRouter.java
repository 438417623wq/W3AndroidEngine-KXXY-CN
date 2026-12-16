package com.etheller.warsmash.input.touch;

import com.etheller.warsmash.util.InputLatencyProbe;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongSupplier;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;

/**
 * Takes pointer events from a platform source on its own thread and replays them on the render thread, as the chosen
 * control scheme asks. Under the touch scheme touches go through the gesture recognizer to the RTS adapter, and pen
 * hover and wheel go straight to whichever screen currently owns libGDX input, and the pen follows the touch layout
 * like a finger. Under the mouse and keyboard scheme the platform leaves fingers to libGDX as mouse clicks, and only
 * the pen arrives here, as a mouse with hover. The pen's side button is a right click under both.
 */
public final class TouchInputRouter {
	private static final String LOG_TAG = "WarsmashTouch";
	private static final int SHIFT_SLOT = 10;
	private static volatile TouchInputRouter installed;
	private static volatile Interceptor interceptor;
	private int shiftPointerId = -1;
	private int arenaBarPointerId = -1;
	/** The finger the console of the Hero Arena scheme took, -1 for none. */
	private int arenaHudPointerId = -1;
	private int itemPickupPointerId = -1;
	private int arenaBarSlot = -1;
	private long arenaBarDownMillis;
	private boolean stickGiven;
	private final ThumbRing ring;
	private final float[] ringBox = new float[3];

	private final Queue<PointerEvent> events = new ConcurrentLinkedQueue<>();
	private final GestureRecognizer recognizer;
	private final PalmFilter palmFilter;
	private final LongSupplier clock;
	private final boolean debugLog;
	private final RtsTouchAdapter adapter;
	private final DoubleTapMapper doubleTap;
	private final PenMouse penMouse;
	private volatile ControlScheme scheme;
	private volatile boolean resetRequested;
	private volatile float magnetTapPx;
	private volatile float hudScale;
	private volatile TouchLayout touchLayout;
	private volatile ArenaSettings arena;

	/**
	 * @param clock the time base of the events, for example Android uptime
	 */
	public TouchInputRouter(final TouchSettings settings, final LongSupplier clock, final boolean debugLog) {
		this.adapter = new RtsTouchAdapter(settings, debugLog);
		this.doubleTap = new DoubleTapMapper(this.adapter, settings, TouchInputRouter::currentTarget, clock,
				debugLog);
		this.recognizer = new GestureRecognizer(settings, this.doubleTap);
		this.ring = new ThumbRing(settings.tapSlopPx);
		this.penMouse = new PenMouse(settings);
		this.scheme = settings.controlScheme;
		this.magnetTapPx = settings.magnetTapPx;
		this.hudScale = settings.hudScale;
		this.touchLayout = settings.touchLayout;
		this.arena = settings.arena;
		this.ring.setDeadZone(settings.arena.stickDeadZone());
		this.ring.setTapMaxMs(settings.arena.stickTapMs());
		TouchHudLayout.install(settings.hudLayout);
		this.palmFilter = new PalmFilter(settings.palmTouchMajorPx, settings.penFingerPolicy, settings.palmRejection);
		this.clock = clock;
		this.debugLog = debugLog;
	}

	/** Takes every pointer event before the gesture recognizer does, while a screen of its own (an editor) is up. */
	public interface Interceptor {
		/** @return whether the event is taken; the pen's hover and button news come through too */
		boolean pointer(PointerEvent event);
	}

	/** @param taker the screen that takes pointer events, or null to give them back to the game */
	public static void intercept(final Interceptor taker) {
		interceptor = taker;
	}

	public void setPenCapable(final boolean penCapable) {
		this.palmFilter.setPenCapable(penCapable);
	}

	public static void install(final TouchInputRouter router) {
		installed = router;
		VirtualCursor.setTouchDevice((router != null) && (router.scheme == ControlScheme.TOUCH));
	}

	/**
	 * @return whether the touch scheme is in force, which is what the interface asks to hide keyboard hints and to
	 *         draw no cursor
	 */
	public static boolean isActive() {
		final TouchInputRouter router = installed;
		return (router != null) && (router.scheme == ControlScheme.TOUCH);
	}

	/** Whether the on-screen Shift button is drawn and takes touches: under the touch scheme, but not in Hero Arena. */
	public static boolean shiftShown() {
		final TouchInputRouter router = installed;
		return (router != null) && (router.scheme == ControlScheme.TOUCH) && shiftShownFor(router.touchLayout);
	}

	/** The Hero Arena scheme gives the left thumb to the stick and leaves no Shift. */
	public static boolean shiftShownFor(final TouchLayout layout) {
		return layout != TouchLayout.HERO_ARENA;
	}

	/** Whether the touch debug log is on, which also writes the orders the player gives. */
	public static boolean debugLogging() {
		final TouchInputRouter router = installed;
		return (router != null) && router.debugLog;
	}

	public static TouchInputRouter installedRouter() {
		return installed;
	}

	public ControlScheme scheme() {
		return this.scheme;
	}

	/** Switches the scheme at once, also in the middle of a game; whatever gesture is in progress is dropped. */
	public void setScheme(final ControlScheme scheme) {
		if (this.scheme != scheme) {
			this.scheme = scheme;
			this.resetRequested = true;
			if (installed == this) {
				VirtualCursor.setTouchDevice(scheme == ControlScheme.TOUCH);
			}
		}
	}

	/** @param layout how a finger or the pen works on the world under the touch scheme */
	public TouchLayout touchLayout() {
		return this.touchLayout;
	}

	public void setTouchLayout(final TouchLayout layout) {
		this.touchLayout = layout;
		releaseArenaPointers();
		if (!shiftShownFor(layout) && (this.shiftPointerId != -1)) {
			this.shiftPointerId = -1;
			VirtualModifiers.setShiftHeld(false);
		}
		this.recognizer.setTouchLayout(layout);
		this.doubleTap.setTouchLayout(layout);
		this.adapter.setTouchLayout(layout);
	}

	/** Whether a finger rests on the Hero Arena ring now, which the ring's picture shows. */
	public static boolean ringHeld() {
		final TouchInputRouter router = installed;
		return (router != null) && router.ring.isHeld();
	}

	/**
	 * @param out where the finger on the ring is, in screen pixels
	 * @return whether a finger rests on the ring
	 */
	public static boolean ringFinger(final float[] out) {
		final TouchInputRouter router = installed;
		if ((router == null) || !router.ring.isHeld()) {
			return false;
		}
		out[0] = router.ring.knobX();
		out[1] = router.ring.knobY();
		return true;
	}

	/** A line in the touch debug log, when the touch settings ask for one. */
	public static void debug(final String message) {
		final TouchInputRouter router = installed;
		if ((router != null) && router.debugLog) {
			Gdx.app.log(LOG_TAG, message);
		}
	}

	/** A finger on the bar's hero that lifts soon, on the same hero, is a tap; a long rest only showed the tip. */
	static boolean isArenaTap(final boolean lifted, final int downSlot, final int upSlot, final long heldMillis,
			final long tapMillis) {
		return lifted && (downSlot >= 0) && (downSlot == upSlot) && (heldMillis < tapMillis);
	}

	/** Lets go of a finger that the ring or the bar of the Hero Arena scheme holds. */
	private void releaseArenaPointers() {
		this.ring.cancel();
		endStick(currentTarget());
		if (this.arenaBarPointerId != -1) {
			this.arenaBarPointerId = -1;
			final TouchTarget target = currentTarget();
			if (target != null) {
				target.touchArenaHold(-1);
			}
		}
		if (this.arenaHudPointerId != -1) {
			final int pointer = this.arenaHudPointerId;
			this.arenaHudPointerId = -1;
			final TouchTarget target = currentTarget();
			if (target != null) {
				target.touchArenaHud(PointerEvent.Action.CANCEL, pointer, 0, 0, 0);
			}
		}
		if (this.itemPickupPointerId != -1) {
			final int pointer = this.itemPickupPointerId;
			this.itemPickupPointerId = -1;
			final TouchTarget target = currentTarget();
			if (target != null) {
				target.touchItemPickup(PointerEvent.Action.CANCEL, pointer, 0, 0);
			}
		}
	}

	/** @param pixels how far from a unit a finger tap still takes it, 0 for only the unit under the finger */
	public void setMagnetTapPx(final float pixels) {
		this.magnetTapPx = pixels;
	}

	/** How far from a unit a tap still takes it, in pixels; 0 where the finger is not the pointer. */
	public static float magnetTapPx() {
		final TouchInputRouter router = installed;
		return router == null ? 0 : router.magnetTapPx;
	}

	/** Takes effect with the next game screen. */
	public void setHudScale(final float scale) {
		this.hudScale = Math.max(1, Math.min(TouchSettings.MAX_HUD_SCALE, scale));
	}

	/** How much larger than usual the game interface is drawn, 1 for the usual size. */
	public static float hudScale() {
		final TouchInputRouter router = installed;
		return router == null ? 1 : router.hudScale;
	}

	/** The Hero Arena settings; the game screens read them where they act, so a change is live. */
	public ArenaSettings arenaSettings() {
		return this.arena;
	}

	public void setArenaSettings(final ArenaSettings settings) {
		this.arena = settings;
		this.ring.setDeadZone(settings.stickDeadZone());
		this.ring.setTapMaxMs(settings.stickTapMs());
	}

	/** The installed router's Hero Arena settings, the scheme's own behaviour when there is none. */
	public static ArenaSettings installedArenaSettings() {
		final TouchInputRouter router = installed;
		return router == null ? ArenaSettings.DEFAULTS : router.arena;
	}

	public void setBoxHoldMs(final long boxHoldMs) {
		this.recognizer.setBoxHoldMs(boxHoldMs);
		this.doubleTap.setBoxHoldMs(boxHoldMs);
	}

	/** A mouse or touchpad moved: the cursor is the system's again, not where the pen or finger last was. */
	public static void mouseUsed() {
		VirtualCursor.useSystemCursor();
		VirtualCursor.setFingerInput(false);
	}

	/**
	 * A mouse button held on the on-screen Shift holds it like a finger would; a finger already holding it keeps it.
	 */
	public static void mouseShift(final boolean held) {
		final TouchInputRouter router = installed;
		if ((router != null) && (router.shiftPointerId == -1)) {
			VirtualModifiers.setShiftHeld(held);
		}
	}

	private static TouchTarget currentTarget() {
		return TouchTarget.of(Gdx.input.getInputProcessor());
	}

	public static void drainInstalled() {
		final TouchInputRouter router = installed;
		if (router != null) {
			router.drain();
		}
		CapturedMouse.drain();
	}

	public void post(final PointerEvent event) {
		if (InputLatencyProbe.ENABLED) {
			InputLatencyProbe.input();
		}
		this.events.add(event);
	}

	public void drain() {
		if (this.resetRequested) {
			this.resetRequested = false;
			this.events.clear();
			releaseArenaPointers();
			this.recognizer.onEvent(new PointerEvent(0, PointerEvent.Tool.UNKNOWN, PointerEvent.Action.CANCEL, 0, 0, 0,
					0, 0, 0, this.clock.getAsLong()));
		}
		PointerEvent event;
		while ((event = this.events.poll()) != null) {
			dispatch(event);
		}
		final long now = this.clock.getAsLong();
		updateRing(now);
		this.recognizer.update(now);
		this.doubleTap.update(now);
		this.adapter.update(now);
		this.penMouse.update(now);
	}

	/** A held ring pushes the camera on every frame, and lets go when the game gives up the control. */
	private void updateRing(final long now) {
		if (!this.ring.isHeld()) {
			return;
		}
		final TouchTarget target = currentTarget();
		if ((target == null) || !target.touchRing(this.ringBox)) {
			this.ring.cancel();
			endStick(target);
			return;
		}
		this.ring.place(this.ringBox[0], this.ringBox[1], this.ringBox[2]);
		if (this.ring.pushes(now)) {
			final float right = this.ring.right();
			final float up = this.ring.up();
			if ((right != 0) || (up != 0)) {
				this.stickGiven = true;
				target.touchStick(right, up, true);
			}
			else {
				endStick(target);
			}
		}
	}

	/** Tells the game the stick has no lean any more, once. */
	private void endStick(final TouchTarget target) {
		if (this.stickGiven) {
			this.stickGiven = false;
			if (target != null) {
				target.touchStick(0, 0, false);
			}
		}
	}

	/**
	 * Of the Hero Arena scheme: a finger on the ring moves the camera or, as a tap, brings it back to the hero, and a
	 * finger on a hero of the bar only shows its tip. Neither reaches gesture recognition, so no order or selection
	 * comes of them and the other fingers go on as usual.
	 */
	private boolean handleArenaPointer(final PointerEvent event, final InputProcessor processor) {
		if (this.touchLayout != TouchLayout.HERO_ARENA) {
			return false;
		}
		final boolean ended = (event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL);
		if (this.ring.isHeld() && (event.pointerId == this.ring.pointerId())) {
			if (event.action == PointerEvent.Action.MOVE) {
				this.ring.move(event.x, event.y);
			}
			else if (ended) {
				final boolean tap = (event.action == PointerEvent.Action.UP)
						&& this.ring.up(event.x, event.y, event.timeMillis);
				this.ring.cancel();
				final TouchTarget target = TouchTarget.of(processor);
				endStick(target);
				if (tap && (target != null)) {
					target.touchCenterOnHero();
				}
			}
			return true;
		}
		if (event.pointerId == this.arenaHudPointerId) {
			final TouchTarget target = TouchTarget.of(processor);
			if (ended) {
				this.arenaHudPointerId = -1;
			}
			if (target != null) {
				target.touchArenaHud(event.action, event.pointerId, event.x, event.y, event.timeMillis);
			}
			return true;
		}
		if (event.pointerId == this.arenaBarPointerId) {
			if (ended) {
				this.arenaBarPointerId = -1;
				final TouchTarget target = TouchTarget.of(processor);
				if (target != null) {
					target.touchArenaHold(-1);
					if (isArenaTap(event.action == PointerEvent.Action.UP, this.arenaBarSlot,
							target.touchArenaSlotAt(Math.round(event.x), Math.round(event.y)),
							event.timeMillis - this.arenaBarDownMillis, this.arena.buttonTapMs())) {
						target.touchArenaTap(this.arenaBarSlot);
					}
				}
				this.arenaBarSlot = -1;
			}
			return true;
		}
		if (event.action != PointerEvent.Action.DOWN) {
			return false;
		}
		final TouchTarget target = TouchTarget.of(processor);
		if (target == null) {
			return false;
		}
		if (!this.ring.isHeld() && target.touchRing(this.ringBox)) {
			this.ring.place(this.ringBox[0], this.ringBox[1], this.ringBox[2]);
			if (this.ring.contains(event.x, event.y)) {
				this.ring.down(event.pointerId, event.x, event.y, event.timeMillis);
				if (this.debugLog) {
					Gdx.app.log(LOG_TAG, "ring held");
				}
				return true;
			}
		}
		if ((this.arenaHudPointerId == -1)
				&& target.touchArenaHud(PointerEvent.Action.DOWN, event.pointerId, event.x, event.y, event.timeMillis)) {
			this.arenaHudPointerId = event.pointerId;
			return true;
		}
		final int slot = target.touchArenaSlotAt(Math.round(event.x), Math.round(event.y));
		if ((slot >= 0) && (this.arenaBarPointerId == -1)) {
			this.arenaBarPointerId = event.pointerId;
			this.arenaBarSlot = slot;
			this.arenaBarDownMillis = event.timeMillis;
			target.touchArenaHold(slot);
			return true;
		}
		return false;
	}

	/**
	 * A finger on the round button above an item on the ground: the press, and the moves and the lift of that finger, are
	 * the button's. They never reach gesture recognition, so no selection or order comes of them but the pick-up.
	 */
	private boolean handleItemPickupPointer(final PointerEvent event, final InputProcessor processor) {
		final TouchTarget target = TouchTarget.of(processor);
		if (target == null) {
			return false;
		}
		if (event.pointerId == this.itemPickupPointerId) {
			if ((event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL)) {
				this.itemPickupPointerId = -1;
			}
			target.touchItemPickup(event.action, event.pointerId, event.x, event.y);
			return true;
		}
		if ((event.action == PointerEvent.Action.DOWN) && (this.itemPickupPointerId == -1)
				&& target.touchItemPickup(PointerEvent.Action.DOWN, event.pointerId, event.x, event.y)) {
			this.itemPickupPointerId = event.pointerId;
			return true;
		}
		return false;
	}

	/**
	 * A finger that lands on the on-screen Shift holds it until it lifts and never reaches gesture recognition, so the
	 * other fingers keep giving ordinary taps and drags meanwhile.
	 */
	private boolean handleShiftPointer(final PointerEvent event, final InputProcessor processor) {
		if (event.pointerId == this.shiftPointerId) {
			if ((event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL)) {
				this.shiftPointerId = -1;
				VirtualModifiers.setShiftHeld(false);
				if (this.debugLog) {
					Gdx.app.log(LOG_TAG, "shift released");
				}
			}
			return true;
		}
		final TouchTarget target = TouchTarget.of(processor);
		if ((event.action == PointerEvent.Action.DOWN) && (this.shiftPointerId == -1) && (target != null)
				&& (target.touchOverlaySlotAt(Math.round(event.x), Math.round(event.y)) == SHIFT_SLOT)) {
			this.shiftPointerId = event.pointerId;
			VirtualModifiers.setShiftHeld(true);
			if (this.debugLog) {
				Gdx.app.log(LOG_TAG, "shift held");
			}
			return true;
		}
		return false;
	}

	private static boolean isPen(final PointerEvent event) {
		return (event.tool == PointerEvent.Tool.STYLUS) || (event.tool == PointerEvent.Tool.ERASER);
	}

	private void dispatchPenMouse(final PointerEvent event) {
		final InputProcessor processor = Gdx.input.getInputProcessor();
		VirtualCursor.setFingerInput(false);
		switch (event.action) {
		case HOVER_MOVE:
			if (processor != null) {
				this.penMouse.hover(processor, event.x, event.y);
			}
			break;
		case HOVER_EXIT:
			if (processor != null) {
				processor.mouseMoved(-100000, -100000);
			}
			break;
		default:
			this.penMouse.handle(event, processor);
			break;
		}
	}

	private void dispatch(final PointerEvent event) {
		if (event.action != PointerEvent.Action.BUTTONS) {
			route(event);
		}
	}

	private void route(final PointerEvent event) {
		if (this.scheme == ControlScheme.MOUSE_KEYBOARD) {
			if (!isPen(event)) {
				return;
			}
			dispatchPenMouse(event);
			return;
		}
		else if (!this.palmFilter.accept(event)) {
			if (this.debugLog && (event.action == PointerEvent.Action.DOWN)) {
				Gdx.app.log(LOG_TAG, "dropped as palm or finger near pen (limit " + this.palmFilter.effectiveLimitPx() + "): " + event);
			}
			return;
		}
		final Interceptor taker = interceptor;
		if ((taker != null) && taker.pointer(event)) {
			return;
		}
		if ((event.action == PointerEvent.Action.DOWN) || (event.action == PointerEvent.Action.HOVER_MOVE)) {
			VirtualCursor.setFingerInput(event.tool == PointerEvent.Tool.FINGER);
		}
		final InputProcessor processor = Gdx.input.getInputProcessor();
		switch (event.action) {
		case HOVER_MOVE:
			if (processor != null) {
				VirtualCursor.moveTo(Math.round(event.x), Math.round(event.y));
				processor.mouseMoved(Math.round(event.x), Math.round(event.y));
			}
			break;
		case HOVER_EXIT:
			if (processor != null) {
				// Far outside the screen, so unit highlights and tooltips under the pen go away.
				processor.mouseMoved(-100000, -100000);
			}
			break;
		case SCROLL:
			if (processor != null) {
				processor.scrolled(0, event.scroll);
			}
			break;
		default:
			if (handleArenaPointer(event, processor) || handleShiftPointer(event, processor)
					|| handleItemPickupPointer(event, processor)) {
				break;
			}
			if (this.debugLog && (event.action != PointerEvent.Action.MOVE)) {
				Gdx.app.log(LOG_TAG, event.toString());
			}
			this.recognizer.onEvent(event);
			break;
		}
	}
}
