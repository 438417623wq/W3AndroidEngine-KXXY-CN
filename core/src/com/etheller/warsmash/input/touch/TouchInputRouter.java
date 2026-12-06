package com.etheller.warsmash.input.touch;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongSupplier;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;

/**
 * Takes pointer events from a platform source on its own thread and replays them on the render thread, as the chosen
 * control scheme asks. Under the touch scheme touches go through the gesture recognizer to the RTS adapter, and pen
 * hover and wheel go straight to whichever screen currently owns libGDX input. Under the mouse and keyboard scheme
 * the platform leaves fingers to libGDX as mouse clicks, and only the pen arrives here, as a mouse with hover. The
 * pen's side button is Shift under both.
 */
public final class TouchInputRouter {
	private static final String LOG_TAG = "WarsmashTouch";
	private static final int SHIFT_SLOT = 10;
	private static volatile TouchInputRouter installed;
	private int shiftPointerId = -1;

	private final java.util.Map<Integer, PointerEvent> mobilePointers = new java.util.HashMap<>();
	private final java.util.Set<Integer> recognizerPointers = new java.util.HashSet<>();
	private InputProcessor mobileProcessor;
	// Identity is intentional: switching away and back must never revive old events or callbacks.
	private record Session(ControlScheme scheme, TouchStyle style, PenButton penButton) { }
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

	/**
	 * @param clock the time base of the events, for example Android uptime
	 */
	public TouchInputRouter(final TouchSettings settings, final LongSupplier clock, final boolean debugLog) {
		this.settings = settings;
		this.requested = new Session(settings.controlScheme, settings.touchStyle, settings.penButton);
		this.palmFilter = new PalmFilter(settings.palmTouchMajorPx, settings.penFingerPolicy, settings.palmRejection);
		this.clock = clock;
		this.debugLog = debugLog;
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
			this.requested = new Session(scheme, this.requested.style, this.requested.penButton);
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
			this.requested = new Session(this.requested.scheme, style, this.requested.penButton);
		}
	}

	public synchronized void setPenButton(final PenButton penButton) {
		if (this.requested.penButton != penButton) {
			this.requested = new Session(this.requested.scheme, this.requested.style, penButton);
		}
	}

	/** A mouse or touchpad moved: the cursor is the system's again, not where the pen or finger last was. */
	public static void mouseUsed() {
		VirtualCursor.useSystemCursor();
	}

	private static TouchTarget currentTarget() {
		final InputProcessor processor = Gdx.input.getInputProcessor();
		return processor instanceof TouchTarget ? (TouchTarget) processor : null;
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
				router.requested = new Session(router.requested.scheme, router.requested.style,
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
				this.requested = new Session(this.requested.scheme, this.requested.style, this.requested.penButton);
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
		final boolean rts = session.scheme == ControlScheme.RTS;
		if (rts) {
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
		this.adapter.update();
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
		this.adapter.setLongPressOrders(session.style == TouchStyle.TAP_HOLD);
		if (session.scheme == ControlScheme.RTS) {
			this.recognizer = new GestureRecognizer(this.settings,
					new RtsGestureListener(this.settings, this.adapter, RtsOverlayState.get()));
		}
		else if ((session.scheme == ControlScheme.MOUSE_KEYBOARD) && (session.style == TouchStyle.TAP_HOLD)) {
			this.penMouse = new PenMouse(this.settings);
			this.penMouse.setPenButton(session.penButton);
		}
		else {
			this.doubleTap = new DoubleTapMapper(this.adapter, this.settings, TouchInputRouter::currentTarget,
					this.clock, this.debugLog);
			this.doubleTap.setStyle(session.style);
			this.recognizer = new GestureRecognizer(this.settings, this.doubleTap);
		}
		if (this.recognizer != null) {
			this.recognizer.setPenButton(session.penButton);
		}
		if (this.mobileProcessor instanceof TouchTarget) {
			((TouchTarget) this.mobileProcessor).controlSchemeChanged(session.scheme);
		}
	}

	private void deactivate() {
		if (this.activeSession == null) {
			return;
		}
		this.activeSession = null;
		final InputProcessor owner = this.mobileProcessor;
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
		if (owner instanceof TouchTarget) {
			((TouchTarget) owner).controlSchemeChanged(null);
		}
		this.recognizer = null;
		this.doubleTap = null;
		this.penMouse = null;
		this.adapter = null;
		this.activeSession = null;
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
		if ((event.action == PointerEvent.Action.DOWN) && (this.shiftPointerId == -1)
				&& (processor instanceof TouchTarget) && (((TouchTarget) processor)
						.touchOverlaySlotAt(Math.round(event.x), Math.round(event.y)) == SHIFT_SLOT)) {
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
		if (!(processor instanceof TouchTarget)) {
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
		return ((TouchTarget) processor).mobileControlPointer(event.pointerId, action, event.x, event.y);
	}

	private static boolean isPen(final PointerEvent event) {
		return (event.tool == PointerEvent.Tool.STYLUS) || (event.tool == PointerEvent.Tool.ERASER);
	}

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
			if ((session.scheme == ControlScheme.MOBA) && !isPen(event)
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
			if (handleShiftPointer(event, processor)) {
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
