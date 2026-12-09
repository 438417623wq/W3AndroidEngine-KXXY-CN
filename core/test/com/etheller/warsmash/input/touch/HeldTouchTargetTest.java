package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimThreadGuard;

/**
 * The touch adapter runs on the render thread while the simulation may make its steps on its own. Every question it
 * asks that reads the game's units must reach the game while the simulation is held; these tests fail when one does
 * not.
 */
class HeldTouchTargetTest {
	/** What reads or changes the game's units: only while the simulation is held. */
	private static final Set<String> GAME_READS = new HashSet<>(Arrays.asList("pointKindAt", "selectionRoles",
			"isOwnOrderTargetAt", "autoSelectionCapabilities", "autoTargetKindAt", "attackMoveAt",
			"selectControlGroupSlot", "assignControlGroupSlot", "dragControlGroupSlot", "touchCenterOnHero",
			"touchStick", "touchArenaTap", "touchSelectArenaHero", "mobileControlPointer"));
	/** What only reads the interface, the camera or the frame on screen, some of it on every pointer move. */
	private static final Set<String> INTERFACE_ONLY = new HashSet<>(Arrays.asList("isOverClickableUi",
			"isOverInventorySlot", "inventorySlotAt", "isCarryingItem", "cancelCarriedItem", "isOverInterface",
			"isOverAutocastButton", "isOverMinimap", "hasActiveCommand", "isPlacingBuilding", "screenToWorld",
			"worldToScreen", "touchOverlaySlotAt", "cancelPointerDrag", "endTouchHover", "skipCinematic",
			"hasOrderableSelection", "touchScrollBounds", "touchScroll", "touchRing", "touchCameraAwayFromHero",
			"touchArenaSlotAt", "touchArenaHold", "controlSchemeChanged"));
	private static final int SLOT_X = 900;
	private static final int OWN_TARGET_X = 300;

	private boolean held;

	private void hold(final Runnable action) {
		final boolean was = this.held;
		this.held = true;
		SimThreadGuard.renderHoldsSimulation(true);
		try {
			action.run();
		}
		finally {
			this.held = was;
			SimThreadGuard.renderHoldsSimulation(was);
		}
	}

	private static Object[] defaultArguments(final Method method) {
		final Class<?>[] types = method.getParameterTypes();
		final Object[] args = new Object[types.length];
		for (int i = 0; i < types.length; i++) {
			args[i] = types[i] == int.class ? 0
					: types[i] == float.class ? 0f
							: types[i] == boolean.class ? false : types[i] == float[].class ? new float[4] : null;
		}
		return args;
	}

	private static Object defaultResult(final Class<?> type) {
		if (type == boolean.class) {
			return false;
		}
		if (type == int.class) {
			return 0;
		}
		if (type == PointKind.class) {
			return PointKind.GROUND;
		}
		return null;
	}

	@Test
	void everyQuestionReachesTheGameAndOnlyItsReadsOfTheGameAreHeld() throws Exception {
		final List<String> reached = new ArrayList<>();
		final List<Boolean> reachedHeld = new ArrayList<>();
		final TouchTarget game = (TouchTarget) Proxy.newProxyInstance(TouchTarget.class.getClassLoader(),
				new Class<?>[] { TouchTarget.class }, (proxy, method, args) -> {
					reached.add(method.getName());
					reachedHeld.add(this.held);
					return defaultResult(method.getReturnType());
				});
		final TouchTarget target = new HeldTouchTarget(game, this::hold);
		final Set<String> unsorted = new TreeSet<>();
		for (final Method method : TouchTarget.class.getMethods()) {
			if (Modifier.isStatic(method.getModifiers()) || (method.getDeclaringClass() != TouchTarget.class)) {
				continue;
			}
			final String name = method.getName();
			if (!GAME_READS.contains(name) && !INTERFACE_ONLY.contains(name)) {
				// a new question must be sorted here: does the game's answer read its units?
				unsorted.add(name);
				continue;
			}
			reached.clear();
			reachedHeld.clear();
			method.invoke(target, defaultArguments(method));
			assertEquals(List.of(name), reached, name + " does not reach the game");
			assertEquals(GAME_READS.contains(name), reachedHeld.get(0),
					name + (GAME_READS.contains(name) ? " reads the game without holding it" : " holds for nothing"));
		}
		assertTrue(unsorted.isEmpty(), "touch target questions in neither list: " + unsorted);
	}

	/** A game whose answers read its units the way the interface's do, and fail the guard when not held. */
	private static final class Game implements TouchTarget {
		final List<String> reads = new ArrayList<>();
		int roles = TapOrders.MOVABLE | TapOrders.ARMY;

		private void read(final String what) {
			SimThreadGuard.assertSim();
			this.reads.add(what);
		}

		@Override
		public PointKind pointKindAt(final int screenX, final int screenY) {
			read("pointKindAt");
			return screenX >= SLOT_X ? PointKind.INTERFACE
					: screenX == OWN_TARGET_X ? PointKind.OTHER : PointKind.GROUND;
		}

		@Override
		public int selectionRoles() {
			read("selectionRoles");
			return this.roles;
		}

		@Override
		public boolean isOwnOrderTargetAt(final int screenX, final int screenY) {
			read("isOwnOrderTargetAt");
			return true;
		}

		@Override
		public void attackMoveAt(final int screenX, final int screenY) {
			read("attackMoveAt");
		}

		@Override
		public void selectControlGroupSlot(final int slot) {
			read("selectControlGroupSlot");
		}

		@Override
		public void assignControlGroupSlot(final int slot, final boolean add) {
			read("assignControlGroupSlot");
		}

		@Override
		public boolean hasOrderableSelection() {
			return this.roles != 0;
		}

		@Override
		public int touchOverlaySlotAt(final int screenX, final int screenY) {
			return screenX >= SLOT_X ? 3 : -1;
		}

		@Override
		public boolean isOverClickableUi(final int screenX, final int screenY) {
			return false;
		}

		@Override
		public boolean isOverInventorySlot(final int screenX, final int screenY) {
			return false;
		}

		@Override
		public boolean isOverAutocastButton(final int screenX, final int screenY) {
			return false;
		}

		@Override
		public boolean hasActiveCommand() {
			return false;
		}

		@Override
		public boolean isPlacingBuilding() {
			return false;
		}

		@Override
		public void screenToWorld(final int screenX, final int screenY, final float[] out) {
		}

		@Override
		public void worldToScreen(final float[] world, final float[] out) {
		}

		@Override
		public void cancelPointerDrag() {
		}

		@Override
		public void endTouchHover() {
		}

		@Override
		public boolean skipCinematic() {
			return false;
		}
	}

	/** The screen that owns input, answering the adapter through its touch target as the game's screen does. */
	private static final class Screen implements InputProcessor, TouchTarget.Source {
		TouchTarget target;

		@Override
		public TouchTarget touchTarget() {
			return this.target;
		}

		@Override
		public boolean touchDown(final int screenX, final int screenY, final int pointer, final int button) {
			return false;
		}

		@Override
		public boolean touchUp(final int screenX, final int screenY, final int pointer, final int button) {
			return false;
		}

		@Override
		public boolean touchDragged(final int screenX, final int screenY, final int pointer) {
			return false;
		}

		@Override
		public boolean mouseMoved(final int screenX, final int screenY) {
			return false;
		}

		@Override
		public boolean keyDown(final int keycode) {
			return false;
		}

		@Override
		public boolean keyUp(final int keycode) {
			return false;
		}

		@Override
		public boolean keyTyped(final char character) {
			return false;
		}

		@Override
		public boolean scrolled(final float amountX, final float amountY) {
			return false;
		}

		@Override
		public boolean touchCancelled(final int screenX, final int screenY, final int pointer, final int button) {
			return false;
		}
	}

	private final AtomicLong clock = new AtomicLong();
	private final Game game = new Game();
	private final Screen screen = new Screen();
	private Input savedInput;
	private TouchInputRouter router;
	private TouchSettings settings;

	@BeforeEach
	void setUp() {
		this.savedInput = Gdx.input;
		Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] { Input.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getInputProcessor")) {
						return this.screen;
					}
					final Class<?> type = method.getReturnType();
					return type == float.class ? 0f : type == long.class ? 0L : defaultResult(type);
				});
		// the simulation makes its steps on a thread of its own; this test's thread is the render thread
		SimThreadGuard.registerGl(Thread.currentThread());
		SimThreadGuard.registerSim(new Thread(() -> {
		}, "simulation"));
	}

	@AfterEach
	void tearDown() {
		Gdx.input = this.savedInput;
		TouchInputRouter.install(null);
		SimThreadGuard.renderHoldsSimulation(false);
		SimThreadGuard.reset();
	}

	private void start(final TouchLayout layout) {
		final TouchSettings d = TouchSettings.defaults(1f, ControlScheme.TOUCH);
		this.settings = new TouchSettings(d.tapSlopPx, d.penSlopPx, d.tapMaxMs, d.longPressMs, d.twoFingerWindowMs,
				d.twoFingerTapMs, d.pinchStartRatio, d.pinchStepRatio, d.buildAimOffsetPx, d.ghostTapRadiusPx,
				d.palmTouchMajorPx, d.penFingerPolicy, d.palmRejection, ControlScheme.TOUCH, 250, 32, layout, 250);
		this.router = new TouchInputRouter(this.settings, this.clock::get, false);
		TouchInputRouter.install(this.router);
	}

	private void finger(final PointerEvent.Action action, final float x, final long time) {
		this.clock.set(time);
		this.router.post(new PointerEvent(0, PointerEvent.Tool.FINGER, action, x, 100, 0, 1, 10, 0, time));
		this.router.drain();
	}

	private void idle(final long time) {
		this.clock.set(time);
		this.router.drain();
	}

	private void tap(final float x, final long time) {
		finger(PointerEvent.Action.DOWN, x, time);
		finger(PointerEvent.Action.UP, x, time + 60);
		idle(time + 600);
	}

	private void longPress(final float x, final long time) {
		finger(PointerEvent.Action.DOWN, x, time);
		idle(time + this.settings.longPressMs + 50);
		finger(PointerEvent.Action.UP, x, time + this.settings.longPressMs + 100);
		idle(time + this.settings.longPressMs + 700);
	}

	private void touchEverything() {
		start(TouchLayout.SMART);
		tap(100, 1000);
		tap(OWN_TARGET_X, 2000);
		tap(SLOT_X + 50, 3000);
		longPress(SLOT_X + 50, 4000);
		start(TouchLayout.DOUBLE_TAP);
		tap(100, 6000);
	}

	@Test
	void theRouterReadsTheGameOnlyWhileTheSimulationIsHeld() {
		assumeTrue(SimThreadGuard.ENABLED, "the guard is off without assertions");
		this.screen.target = new HeldTouchTarget(this.game, this::hold);
		touchEverything();
		for (final String read : GAME_READS) {
			if (!this.game.reads.contains(read)) {
				fail(read + " was never asked, so its hold is not tested: " + this.game.reads);
			}
		}
	}

	@Test
	void aReadOfTheGameWithoutTheHoldIsCaught() {
		assumeTrue(SimThreadGuard.ENABLED, "the guard is off without assertions");
		this.screen.target = this.game;
		assertThrows(IllegalStateException.class, this::touchEverything);
	}
}
