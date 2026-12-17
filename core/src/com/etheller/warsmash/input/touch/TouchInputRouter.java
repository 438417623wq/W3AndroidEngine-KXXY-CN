package com.etheller.warsmash.input.touch;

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
	private int arenaHudPointerId = -1;
	private int itemPickupPointerId = -1;
	private int arenaBarSlot = -1;
	private long arenaBarDownMillis;
	private boolean stickGiven;
	private final ThumbRing ring;
	private final float[] ringBox = new float[3];

	private final java.util.Map<Integer, PointerEvent> mobilePointers = new java.util.HashMap<>();
	private final java.util.Set<Integer> recognizerPointers = new java.util.HashSet<>();
	private InputProcessor mobileProcessor;
	// Identity is intentional: switching away and back must never revive old events or callbacks.
	private record Session(ControlScheme scheme, TouchStyle style, PenButton penButton,
			TouchLayout layout, long boxHoldMs) { }
	private record QueuedEvent(Session session, PointerEvent event) { }
	private record QueuedCommand(Session session, Runnable action) { }
	private final Queue<QueuedEvent> events = new ConcurrentLinkedQueue<>();
	private final Queue<QueuedCommand> commands = new ConcurrentLinkedQueue<>();
	private final java.util.Map<Integer, InputProcessor> heldKeys = new java.util.HashMap<>();
	private final TouchSettings settings;
	private GestureRecognizer recognizer;
	private final PalmFilter palmFilter;
	private final LongSupplier clock;
	private final boolean debugLog;
	private RtsTouchAdapter adapter;
	private DoubleTapMapper doubleTap;
	private PenMouse penMouse;
	private volatile Session requested;
	private Session activeSession;
	// Saved native-touch preferences survive other modes; only a TOUCH session applies them.
	private volatile float magnetTapPx;
	private volatile float hudScale;
	private volatile TouchLayout touchLayout;
	private volatile long boxHoldMs;
	private volatile ArenaSettings arena;

	/**
	 * @param clock the time base of the events, for example Android uptime
	 */
	public TouchInputRouter(final TouchSettings settings, final LongSupplier clock, final boolean debugLog) {
		this.settings = settings;
		this.ring = new ThumbRing(settings.tapSlopPx);
		this.magnetTapPx = settings.magnetTapPx;
		this.hudScale = settings.hudScale;
		this.touchLayout = settings.touchLayout;
		this.boxHoldMs = settings.boxHoldMs;
		this.requested = newSession(settings.controlScheme, settings.touchStyle, settings.penButton);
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
		VirtualCursor.setTouchDevice((router != null) && router.scheme().usesFingers());
		VirtualCursor.setFingerInput(false);
	}

	/**
	 * @return whether a finger-driven scheme is in force, which is what the interface asks to hide keyboard hints, to
	 *         draw no cursor and to show the on-screen Shift
	 */
	public static boolean isActive() {
		final TouchInputRouter router = installed;
		return (router != null) && router.scheme().usesFingers();
	}

	/** Whether native-touch settings are offered, independently of the saved sublayout. */
	public static boolean isNativeTouch() {
		final TouchInputRouter router = installed;
		return (router != null) && router.scheme().usesNativeTouchLayout();
	}

	/** A pending mode change cannot keep the old arena HUD or its camera/order hooks alive. */
	public static boolean isHeroArenaActive() {
		final TouchInputRouter router = installed;
		return router != null && router.arenaActive();
	}

	private boolean arenaActive() {
		final Session session = this.activeSession;
		return (session != null) && session.scheme.usesNativeTouchLayout()
				&& (session.layout == TouchLayout.HERO_ARENA) && isCurrent(session, this.mobileProcessor);
	}

	private Session newSession(final ControlScheme scheme, final TouchStyle style, final PenButton button) {
		return new Session(scheme, style, button,
				scheme.usesNativeTouchLayout() ? this.touchLayout : TouchLayout.CLASSIC,
				scheme.usesNativeTouchLayout() ? this.boxHoldMs : this.settings.boxHoldMs);
	}

	/** Whether the on-screen Shift button is drawn and takes touches: under native touch (except Hero Arena) and Auto-LR. */
	public static boolean shiftShown() {
		final TouchInputRouter router = installed;
		if (router == null) {
			return false;
		}
		final ControlScheme scheme = router.scheme();
		return ((scheme == ControlScheme.AUTO_LR) && RtsOverlayState.get().shiftVisible(ControlScheme.AUTO_LR))
				|| ((scheme == ControlScheme.TOUCH) && shiftShownFor(router.touchLayout));
	}

	/** Hero Arena has its own controls in the space used by Shift. */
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
		return this.requested.scheme;
	}

	/** Switches the scheme at once, also in the middle of a game; whatever gesture is in progress is dropped. */
	public synchronized void setScheme(final ControlScheme scheme) {
		java.util.Objects.requireNonNull(scheme);
		if (this.requested.scheme != scheme) {
			this.requested = newSession(scheme, this.requested.style, this.requested.penButton);
			if (installed == this) {
				VirtualCursor.setTouchDevice(scheme.usesFingers());
			}
		}
	}

	/**
	 * A custom RTS key was pressed or released. The command runs on the render thread, where the engine's input
	 * processor lives, so a key from the overlay acts exactly like one from a keyboard.
	 */
	public void pressKey(final int keycode) {
		if (keycode != 0) {
			postCommand(() -> {
				final InputProcessor processor = this.mobileProcessor;
				if (processor != null) {
					this.heldKeys.put(keycode, processor);
					VirtualModifiers.setHeld(keycode, true);
					processor.keyDown(keycode);
				}
			});
		}
	}

	public void releaseKey(final int keycode) {
		if (keycode != 0) {
			postCommand(() -> {
				final InputProcessor processor = this.heldKeys.remove(keycode);
				VirtualModifiers.setHeld(keycode, false);
				if (processor != null) {
					processor.keyUp(keycode);
				}
			});
		}
	}

	/** A custom key that stands for a mouse button, clicked where the cursor rests. */
	public void clickMouse(final int button) {
		postCommand(() -> this.adapter.clickAtCursor(button));
	}

	/** Runs an arbitrary action on the render thread, for the overlay's own controls. */
	public void postCommand(final Runnable command) {
		this.commands.add(new QueuedCommand(this.requested, command));
	}

	/** Binds a platform delay to this activation; returning to the same mode does not revive it. */
	public Runnable bindToCurrentMode(final Runnable action) {
		final Session session = this.requested;
		return () -> {
			synchronized (this) {
				if (session == this.requested) {
					action.run();
				}
			}
		};
	}

	/** @param style how orders are given: by holding, or by a double tap that also takes over the pen */
	public synchronized void setStyle(final TouchStyle style) {
		if (this.requested.style != style) {
			this.requested = newSession(this.requested.scheme, style, this.requested.penButton);
		}
	}

	public synchronized void setPenButton(final PenButton penButton) {
		if (this.requested.penButton != penButton) {
			this.requested = newSession(this.requested.scheme, this.requested.style, penButton);
		}
	}

	/** @param layout how a finger or the pen works on the world under the touch scheme */
	public TouchLayout touchLayout() {
		return this.touchLayout;
	}

	public synchronized void setTouchLayout(final TouchLayout layout) {
		java.util.Objects.requireNonNull(layout);
		if (this.touchLayout != layout) {
			this.touchLayout = layout;
			if (this.requested.scheme.usesNativeTouchLayout()) {
				// Invalidate old inputs now; cancellation runs on the owner's render thread in drain().
				this.requested = newSession(this.requested.scheme, this.requested.style, this.requested.penButton);
			}
		}
	}

	/** Whether a finger rests on the Hero Arena ring now, which the ring's picture shows. */
	public static boolean ringHeld() {
		final TouchInputRouter router = installed;
		return (router != null) && router.arenaActive() && router.ring.isHeld();
	}

	/**
	 * @param out where the finger on the ring is, in screen pixels
	 * @return whether a finger rests on the ring
	 */
	public static boolean ringFinger(final float[] out) {
		final TouchInputRouter router = installed;
		if ((router == null) || !router.arenaActive() || !router.ring.isHeld()) {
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
	private void releaseArenaPointers(final InputProcessor owner) {
		final TouchTarget target = TouchTarget.of(owner);
		this.ring.cancel();
		endStick(target);
		if (this.arenaBarPointerId != -1) {
			this.arenaBarPointerId = -1;
			if (target != null) {
				target.touchArenaHold(-1);
			}
		}
		this.arenaBarSlot = -1;
		if (this.arenaHudPointerId != -1) {
			final int pointer = this.arenaHudPointerId;
			this.arenaHudPointerId = -1;
			if (target != null) {
				target.touchArenaHud(PointerEvent.Action.CANCEL, pointer, 0, 0, 0);
			}
		}
		if (this.itemPickupPointerId != -1) {
			final int pointer = this.itemPickupPointerId;
			this.itemPickupPointerId = -1;
			if (target != null) {
				target.touchItemPickup(PointerEvent.Action.CANCEL, pointer, 0, 0);
			}
		}
		this.arenaBarDownMillis = 0;
	}

	/** @param pixels how far from a unit a finger tap still takes it, 0 for only the unit under the finger */
	public void setMagnetTapPx(final float pixels) {
		this.magnetTapPx = pixels;
	}

	/** How far from a unit a tap still takes it, in pixels; 0 where the finger is not the pointer. */
	public static float magnetTapPx() {
		final TouchInputRouter router = installed;
		return (router == null) || !router.scheme().usesNativeTouchLayout() ? 0 : router.magnetTapPx;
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

	public synchronized void setBoxHoldMs(final long boxHoldMs) {
		final long next = Math.max(1, boxHoldMs);
		if (this.boxHoldMs != next) {
			this.boxHoldMs = next;
			if (this.requested.scheme.usesNativeTouchLayout()) {
				this.requested = newSession(this.requested.scheme, this.requested.style, this.requested.penButton);
			}
		}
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

	/** Called on the render thread before a screen disposes resources its controls may still hold. */
	public static void detachProcessor(final InputProcessor processor) {
		final TouchInputRouter router = installed;
		if ((router != null) && (router.mobileProcessor == processor)) {
			router.deactivate();
			router.mobileProcessor = null;
			synchronized (router) {
				router.requested = router.newSession(router.requested.scheme, router.requested.style,
						router.requested.penButton);
			}
		}
		if (Gdx.input.getInputProcessor() == processor) {
			Gdx.input.setInputProcessor(null);
		}
	}

	public void post(final PointerEvent event) {
		this.events.add(new QueuedEvent(this.requested, event));
	}

	public void drain() {
		final InputProcessor processor = Gdx.input.getInputProcessor();
		if ((this.activeSession != null) && (this.mobileProcessor != processor)) {
			// Events queued for the old screen, including a delayed key release, cannot reach the new one.
			synchronized (this) {
				this.requested = newSession(this.requested.scheme, this.requested.style, this.requested.penButton);
			}
		}
		final Session session = this.requested;
		if ((this.activeSession != session) || (this.mobileProcessor != processor)) {
			deactivate();
			if ((session != this.requested) || (processor != Gdx.input.getInputProcessor())) {
				return;
			}
			this.mobileProcessor = processor;
			activate(session);
		}
		QueuedCommand command;
		while (isCurrent(session, processor) && ((command = this.commands.poll()) != null)) {
			if ((command.session == session) && (session == this.requested)) {
				command.action.run();
			}
		}
		if (!isCurrent(session, processor)) {
			return;
		}
		final boolean usesOverlayBoxHold = (session.scheme == ControlScheme.RTS)
				|| (session.scheme == ControlScheme.AUTO_LR);
		if (usesOverlayBoxHold) {
			this.recognizer.setLongPressMs(RtsOverlayState.get().boxHoldMs());
		}
		QueuedEvent event;
		while (isCurrent(session, processor) && ((event = this.events.poll()) != null)) {
			if ((event.session == session) && (session == this.requested)) {
				dispatch(event.event);
			}
		}
		if (!isCurrent(session, processor)) {
			return;
		}
		final long now = this.clock.getAsLong();
		updateRing(now);
		if (!isCurrent(session, processor)) {
			return;
		}
		if (this.recognizer != null) {
			this.recognizer.update(now);
		}
		if (!isCurrent(session, processor)) {
			return;
		}
		if (this.doubleTap != null) {
			this.doubleTap.update(now);
		}
		if (!isCurrent(session, processor)) {
			return;
		}
		this.adapter.update(now);
		if (isCurrent(session, processor) && (this.penMouse != null)) {
			this.penMouse.update(now);
		}
	}

	private boolean isCurrent(final Session session, final InputProcessor processor) {
		return (session == this.activeSession) && (session == this.requested)
				&& (processor == Gdx.input.getInputProcessor());
	}

	private void activate(final Session session) {
		this.activeSession = session;
		final InputProcessor owner = this.mobileProcessor;
		this.adapter = new RtsTouchAdapter(this.settings, this.debugLog, () -> owner);
		this.adapter.setLongPressOrders((session.style == TouchStyle.TAP_HOLD)
				&& (session.layout == TouchLayout.CLASSIC));
		if (session.scheme == ControlScheme.RTS) {
			this.recognizer = new GestureRecognizer(this.settings,
					new RtsGestureListener(this.settings, this.adapter, RtsOverlayState.get()));
		}
		else if (session.scheme == ControlScheme.AUTO_LR) {
			this.recognizer = new GestureRecognizer(this.settings,
					new AutoMouseGestureListener(this.adapter, RtsOverlayState.get(), this.debugLog));
			this.recognizer.setLongPressMs(RtsOverlayState.get().boxHoldMs());
		}
		else if ((session.scheme == ControlScheme.MOUSE_KEYBOARD) && (session.style == TouchStyle.TAP_HOLD)) {
			this.penMouse = new PenMouse(this.settings);
			this.penMouse.setPenButton(session.penButton);
		}
		else {
			this.doubleTap = new DoubleTapMapper(this.adapter, this.settings, TouchInputRouter::currentTarget,
					this.clock, this.debugLog);
			this.doubleTap.setStyle(session.layout == TouchLayout.CLASSIC ? session.style : TouchStyle.DOUBLE_TAP);
			this.recognizer = new GestureRecognizer(this.settings, this.doubleTap);
		}
		if (this.recognizer != null) {
			this.recognizer.setTouchLayout(session.layout);
			this.recognizer.setBoxHoldMs(session.boxHoldMs);
			this.recognizer.setPenButton(session.penButton);
		}
		if (this.doubleTap != null) {
			this.doubleTap.setTouchLayout(session.layout);
			this.doubleTap.setBoxHoldMs(session.boxHoldMs);
		}
		final TouchTarget target = TouchTarget.of(this.mobileProcessor);
		if (target != null) {
			target.controlSchemeChanged(session.scheme);
		}
	}

	private void deactivate() {
		if (this.activeSession == null) {
			return;
		}
		this.activeSession = null;
		final InputProcessor owner = this.mobileProcessor;
		releaseArenaPointers(owner);
		cancelMobilePointers(owner);
		if (this.doubleTap != null) {
			this.doubleTap.discardPending();
		}
		if (this.penMouse != null) {
			this.penMouse.deactivate(owner);
		}
		// The adapter is bound to the old screen even if libGDX has already selected another screen.
		this.adapter.deactivate();
		final java.util.Map<Integer, InputProcessor> keys = new java.util.HashMap<>(this.heldKeys);
		this.heldKeys.clear();
		for (final java.util.Map.Entry<Integer, InputProcessor> held : keys.entrySet()) {
			held.getValue().keyUp(held.getKey());
		}
		this.recognizerPointers.clear();
		this.shiftPointerId = -1;
		this.palmFilter.reset();
		VirtualModifiers.restore(0);
		VirtualCursor.setFingerInput(false);
		final TouchTarget target = TouchTarget.of(owner);
		if (target != null) {
			target.controlSchemeChanged(null);
		}
		this.recognizer = null;
		this.doubleTap = null;
		this.penMouse = null;
		this.adapter = null;
		this.activeSession = null;
	}

	/** A held ring pushes the camera on every frame, and lets go when the game gives up the control. */
	private void updateRing(final long now) {
		if (!arenaActive()) {
			return;
		}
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

	private boolean handleArenaPointer(final PointerEvent event, final InputProcessor processor) {
		if (!arenaActive()) {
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
	 * A finger that lands on the on-screen Shift holds it until it lifts and never reaches gesture recognition, so the
	 * other fingers keep giving ordinary taps and drags meanwhile.
	 */
	private boolean handleShiftPointer(final PointerEvent event, final InputProcessor processor) {
		final boolean shiftAllowed = ((this.activeSession.scheme == ControlScheme.AUTO_LR)
				&& RtsOverlayState.get().shiftVisible(ControlScheme.AUTO_LR))
				|| (this.activeSession.scheme.usesNativeTouchLayout() && shiftShownFor(this.activeSession.layout));
		if (!shiftAllowed) {
			return false;
		}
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

	/**
	 * A finger that lands on the mobile controls (a joystick, a skill button) is theirs until it lifts and never reaches
	 * gesture recognition, so other fingers keep giving taps and drags meanwhile.
	 */
	private void cancelMobilePointers(final InputProcessor owner) {
		final java.util.List<PointerEvent> pointers = new java.util.ArrayList<>(this.mobilePointers.values());
		this.mobilePointers.clear();
		for (final PointerEvent event : pointers) {
			handleMobileControlPointer(new PointerEvent(event.pointerId, event.tool, PointerEvent.Action.CANCEL,
					event.x, event.y, 0, 0, 0, 0, this.clock.getAsLong()), owner);
		}
	}

	private static boolean handleMobileControlPointer(final PointerEvent event, final InputProcessor processor) {
		final TouchTarget target = TouchTarget.of(processor);
		if (target == null) {
			return false;
		}
		final int action;
		switch (event.action) {
		case DOWN:
			action = TouchTarget.POINTER_DOWN;
			break;
		case MOVE:
			action = TouchTarget.POINTER_MOVE;
			break;
		case UP:
			action = TouchTarget.POINTER_UP;
			break;
		case CANCEL:
			action = TouchTarget.POINTER_CANCEL;
			break;
		default:
			return false;
		}
		return target.mobileControlPointer(event.pointerId, action, event.x, event.y);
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
		final Session session = this.activeSession;
		final boolean pen = isPen(event);
		final boolean lifting = (event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL)
				|| (event.action == PointerEvent.Action.HOVER_EXIT);
		if (pen && !lifting) {
			followPenButton(event, session.penButton);
		}
		if (event.action != PointerEvent.Action.BUTTONS) {
			route(event);
		}
		// A tap is carried out when the tip lifts, so the button still counts then and stops only after it.
		if (pen && lifting && (this.activeSession == session)) {
			followPenButton(event, session.penButton);
		}
	}

	/** Keeps the virtual Shift / Ctrl that a pen's side button stands for in step with the button, before routing. */
	static void followPenButton(final PointerEvent event, final PenButton mode) {
		switch (event.action) {
		case DOWN:
		case MOVE:
		case HOVER_MOVE:
		case BUTTONS:
			VirtualModifiers.setPenButtonHeld((event.buttons & PointerEvent.PEN_BUTTON_MASK) != 0, mode);
			break;
		default:
			VirtualModifiers.setPenButtonHeld(false, mode);
			break;
		}
	}

	private void route(final PointerEvent event) {
		final Session session = this.activeSession;
		if (session.scheme == ControlScheme.MOUSE_KEYBOARD) {
			if (!isPen(event)) {
				return;
			}
			// With double tap orders the pen needs the gesture path, whose tap delay a plain mouse click lacks.
			if (session.style == TouchStyle.TAP_HOLD) {
				dispatchPenMouse(event);
				return;
			}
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
			if (session.scheme.usesMobileControls() && !isPen(event)
					&& handleMobileControlPointer(event, processor)) {
				if (!isCurrent(session, processor)) {
					return;
				}
				if (this.recognizerPointers.remove(event.pointerId)) {
					this.recognizer.onEvent(new PointerEvent(event.pointerId, event.tool, PointerEvent.Action.CANCEL,
							event.x, event.y, 0, 0, 0, 0, event.timeMillis));
				}
				if ((event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL)) {
					this.mobilePointers.remove(event.pointerId);
				}
				else {
					this.mobilePointers.put(event.pointerId, event);
				}
				break;
			}
			if (event.action == PointerEvent.Action.DOWN) {
				this.recognizerPointers.add(event.pointerId);
			}
			else if ((event.action == PointerEvent.Action.UP) || (event.action == PointerEvent.Action.CANCEL)) {
				this.recognizerPointers.remove(event.pointerId);
			}
			if (handleArenaPointer(event, processor) || handleShiftPointer(event, processor) || handleItemPickupPointer(event, processor)) {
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
