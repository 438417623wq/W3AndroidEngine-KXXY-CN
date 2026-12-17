package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;

/**
 * Whole path from platform pointer events through the router to the screen that owns libGDX input, with a recording
 * screen in place of the game, so that the order and pen button settings are checked as the player meets them.
 */
class TouchRouterFlowTest {
	private static final class Screen implements InputProcessor, TouchTarget {
		final List<String> calls = new ArrayList<>();
		PointKind kind = PointKind.GROUND;
		boolean orderable = true;
		boolean mobileEnabled;
		boolean clickableUi;
		boolean autocast;
		final java.util.Set<Integer> mobileHeld = new java.util.HashSet<>();
		final List<String> mobileCalls = new ArrayList<>();
		final List<String> keyCalls = new ArrayList<>();
		final List<String> modes = new ArrayList<>();
		int dragCancellations;
		Runnable onTouchDown;
		Runnable onKeyUp;

		@Override
		public void controlSchemeChanged(final ControlScheme scheme) {
			this.modes.add(scheme == null ? "closed" : scheme.name());
		}

		@Override
		public boolean mobileControlPointer(final int pointerId, final int action, final float x, final float y) {
			if (!this.mobileEnabled || (!this.mobileHeld.contains(pointerId) && (x >= 500))) {
				return false;
			}
			this.mobileCalls.add(pointerId + ":" + action);
			if (action == TouchTarget.POINTER_DOWN) {
				this.mobileHeld.add(pointerId);
			}
			if ((action == TouchTarget.POINTER_UP) || (action == TouchTarget.POINTER_CANCEL)) {
				this.mobileHeld.remove(pointerId);
			}
			return true;
		}

		private static String name(final int button) {
			return button == Input.Buttons.LEFT ? "L" : button == Input.Buttons.RIGHT ? "R"
					: button == Input.Buttons.MIDDLE ? "M" : "?";
		}

		private String keys() {
			return (VirtualModifiers.isShiftDown() ? "+shift" : "") + (VirtualModifiers.isControlDown() ? "+ctrl" : "");
		}

		@Override
		public boolean touchDown(final int screenX, final int screenY, final int pointer, final int button) {
			this.calls.add("down" + name(button) + this.keys());
			if (this.onTouchDown != null) {
				this.onTouchDown.run();
			}
			return false;
		}

		@Override
		public boolean touchUp(final int screenX, final int screenY, final int pointer, final int button) {
			this.calls.add("up" + name(button) + this.keys());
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
			this.keyCalls.add("down:" + keycode);
			return false;
		}

		@Override
		public boolean keyUp(final int keycode) {
			this.keyCalls.add("up:" + keycode);
			if (this.onKeyUp != null) {
				this.onKeyUp.run();
			}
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

		@Override
		public PointKind pointKindAt(final int screenX, final int screenY) {
			return this.kind;
		}

		@Override
		public boolean hasOrderableSelection() {
			return this.orderable;
		}

		@Override
		public int selectionRoles() {
			return this.orderable ? TapOrders.MOVABLE | TapOrders.ARMY : 0;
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
		public boolean isOverClickableUi(final int screenX, final int screenY) {
			return this.clickableUi;
		}

		@Override
		public boolean isOverInventorySlot(final int screenX, final int screenY) {
			return false;
		}

		@Override
		public boolean isOverAutocastButton(final int screenX, final int screenY) {
			return this.autocast;
		}

		@Override
		public boolean screenToWorld(final int screenX, final int screenY, final float[] out) {
			return true;
		}

		@Override
		public void worldToScreen(final float[] world, final float[] out) {
		}

		@Override
		public int touchOverlaySlotAt(final int screenX, final int screenY) {
			return -1;
		}

		@Override
		public void selectControlGroupSlot(final int slot) {
		}

		@Override
		public void assignControlGroupSlot(final int slot, final boolean add) {
		}

		@Override
		public void cancelPointerDrag() {
			this.dragCancellations++;
		}

		@Override
		public void endTouchHover() {
		}

		@Override
		public boolean skipCinematic() {
			return false;
		}
	}

	private final AtomicLong clock = new AtomicLong();
	private final Screen screen = new Screen();
	private Input savedInput;
	private TouchInputRouter router;
	private InputProcessor activeScreen = this.screen;
	private int simulationHolds;

	/** Matches the map screen: input and the held touch target are separate objects. */
	private InputProcessor sourceScreen(final Screen target) {
		final TouchTarget held = new HeldTouchTarget(target, action -> {
			this.simulationHolds++;
			action.run();
		});
		return (InputProcessor) Proxy.newProxyInstance(InputProcessor.class.getClassLoader(),
				new Class<?>[] { InputProcessor.class, TouchTarget.Source.class }, (proxy, method, args) -> {
					if (method.getName().equals("touchTarget")) {
						return held;
					}
					return method.invoke(target, args);
				});
	}

	@Test
	void mapScreenSourceReceivesEveryModeTransition() {
		this.activeScreen = sourceScreen(this.screen);
		allModeTransitionsCloseTheOldModeBeforeOpeningTheNewOne();
	}

	@Test
	void mapScreenSourceKeepsRtsUiTapsLeftClickedInRightClickMode() {
		this.activeScreen = sourceScreen(this.screen);
		this.screen.clickableUi = true;
		final RtsOverlayState state = RtsOverlayState.get();
		final boolean previous = state.rightButton();
		if (!previous) {
			state.toggleRightButton();
		}
		try {
			start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
			finger(PointerEvent.Action.DOWN, 1000);
			finger(PointerEvent.Action.UP, 1060);
			assertEquals(List.of("downL", "upL"), this.screen.calls);
		}
		finally {
			if (!previous) {
				state.toggleRightButton();
			}
		}
	}

	@Test
	void mapScreenSourceLongPressStillTogglesAutocast() {
		this.activeScreen = sourceScreen(this.screen);
		this.screen.clickableUi = true;
		this.screen.autocast = true;
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		finger(PointerEvent.Action.DOWN, 1000);
		idle(2000);
		finger(PointerEvent.Action.UP, 2100);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
	}

	@Test
	void mapScreenSourceRoutesRpgAndCancelsTheirPointers() {
		this.activeScreen = sourceScreen(this.screen);
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		this.screen.mobileCalls.clear();
		this.simulationHolds = 0;
		mobileFinger(0, PointerEvent.Action.DOWN, 100);
		mobileFinger(1, PointerEvent.Action.DOWN, 300);
		mobileFinger(0, PointerEvent.Action.MOVE, 800);
		mobileFinger(1, PointerEvent.Action.UP, 300);
		assertEquals(java.util.Set.of(0), this.screen.mobileHeld);
		this.router.setScheme(ControlScheme.RTS);
		this.router.drain();
		assertEquals(List.of("0:" + TouchTarget.POINTER_DOWN, "1:" + TouchTarget.POINTER_DOWN,
				"0:" + TouchTarget.POINTER_MOVE, "1:" + TouchTarget.POINTER_UP,
				"0:" + TouchTarget.POINTER_CANCEL), this.screen.mobileCalls);
		assertTrue(this.screen.mobileHeld.isEmpty());
		assertTrue(this.simulationHolds >= 5, "Mobile input must pass through the simulation hold");
	}

	@Test
	void departingMapSourceReleasesItsControlsBeforeTheNextScreenOpens() {
		this.activeScreen = sourceScreen(this.screen);
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		mobileFinger(3, PointerEvent.Action.DOWN, 100);
		final Screen next = new Screen();
		this.activeScreen = sourceScreen(next);
		this.router.drain();
		assertEquals(List.of("RPG", "closed"), this.screen.modes);
		assertEquals(List.of("RPG"), next.modes);
		assertTrue(this.screen.mobileHeld.isEmpty());
		assertTrue(this.screen.mobileCalls.contains("3:" + TouchTarget.POINTER_CANCEL));
		assertTrue(next.mobileCalls.isEmpty());
		TouchInputRouter.detachProcessor(this.activeScreen);
		assertEquals(List.of("RPG", "closed"), next.modes);
	}

	@BeforeEach
	void setUp() {
		this.savedInput = Gdx.input;
		Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] { Input.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getInputProcessor")) {
						return this.activeScreen;
					}
					if (method.getName().equals("setInputProcessor")) {
						this.activeScreen = (InputProcessor) args[0];
						return null;
					}
					final Class<?> type = method.getReturnType();
					if (type == boolean.class) {
						return false;
					}
					if (type == int.class) {
						return 0;
					}
					if (type == float.class) {
						return 0f;
					}
					if (type == long.class) {
						return 0L;
					}
					return null;
				});
	}

	@AfterEach
	void tearDown() {
		Gdx.input = this.savedInput;
		TouchInputRouter.install(null);
		VirtualModifiers.setPenButtonHeld(false, PenButton.SHIFT);
	}

	private void start(final ControlScheme scheme, final TouchStyle style, final PenButton button) {
		final TouchSettings d = TouchSettings.defaults(1f, scheme);
		d.touchStyle = style;
		d.penButton = button;
		this.router = new TouchInputRouter(d, this.clock::get, false);
		TouchInputRouter.install(this.router);
	}

	private void send(final PointerEvent.Tool tool, final PointerEvent.Action action, final float x, final float y,
			final int buttons, final long time) {
		this.clock.set(time);
		this.router.post(new PointerEvent(0, tool, action, x, y, buttons, 1, 10, 0, time));
		this.router.drain();
	}

	private void idle(final long time) {
		this.clock.set(time);
		this.router.drain();
	}

	private void finger(final PointerEvent.Action action, final long time) {
		send(PointerEvent.Tool.FINGER, action, 100, 100, 0, time);
	}

	@Test
	void doubleTapOnGroundGivesTheRightClick() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		finger(PointerEvent.Action.DOWN, 1200);
		finger(PointerEvent.Action.UP, 1250);
		idle(2000);
		assertEquals(List.of("downL", "upL", "downR", "upR"), this.screen.calls);
	}

	@Test
	void doubleTapWhoseSecondTapLastsPastTheWindowStillGivesTheRightClick() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		idle(1130);
		finger(PointerEvent.Action.DOWN, 1200);
		idle(1260);
		idle(1300);
		finger(PointerEvent.Action.UP, 1340);
		idle(2000);
		assertEquals(List.of("downL", "upL", "downR", "upR"), this.screen.calls);
	}

	@Test
	void doubleTapOnAnEnemyWhoseSecondTapLastsPastTheWindowGivesTheRightClick() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		idle(1130);
		finger(PointerEvent.Action.DOWN, 1200);
		idle(1260);
		idle(1300);
		finger(PointerEvent.Action.UP, 1340);
		idle(2000);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
	}

	@Test
	void doubleTapOnAnOwnUnitStaysTwoLeftClicksWithAnOrderableSelection() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.OWN_UNIT;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		finger(PointerEvent.Action.DOWN, 1150);
		finger(PointerEvent.Action.UP, 1210);
		idle(2000);
		assertEquals(List.of("downL", "upL", "downL", "upL"), this.screen.calls);
	}

	@Test
	void doubleTapOnAnOwnUnitWhoseSecondTapLastsPastTheWindowStaysTwoLeftClicks() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.OWN_UNIT;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		idle(1130);
		finger(PointerEvent.Action.DOWN, 1200);
		idle(1300);
		finger(PointerEvent.Action.UP, 1340);
		idle(2000);
		assertEquals(List.of("downL", "upL", "downL", "upL"), this.screen.calls);
	}

	@Test
	void doubleTapOnAnEnemyGivesOnlyTheRightClick() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		finger(PointerEvent.Action.DOWN, 1200);
		finger(PointerEvent.Action.UP, 1250);
		idle(2000);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
	}

	@Test
	void doubleTapStyleChosenLaterReachesTheRunningRouter() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.setStyle(TouchStyle.DOUBLE_TAP);
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		finger(PointerEvent.Action.DOWN, 1200);
		finger(PointerEvent.Action.UP, 1250);
		idle(2000);
		assertEquals(List.of("downL", "upL", "downR", "upR"), this.screen.calls);
	}

	@Test
	void tapHoldStyleKeepsTwoLeftClicks() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		finger(PointerEvent.Action.DOWN, 1200);
		finger(PointerEvent.Action.UP, 1250);
		assertEquals(List.of("downL", "upL", "downL", "upL"), this.screen.calls);
	}

	private void pen(final PointerEvent.Action action, final int buttons, final long time) {
		send(PointerEvent.Tool.STYLUS, action, 100, 100, buttons, time);
	}

	@Test
	void penTapWithTheButtonHeldIsShiftClicked() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		pen(PointerEvent.Action.HOVER_MOVE, 32, 1000);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		assertEquals(List.of("downL+shift", "upL+shift"), this.screen.calls);
		assertFalse(VirtualModifiers.isShiftDown());
	}

	@Test
	void heldPenTapOnAnEnemyKeepsItsShiftWhenTheWindowForTheSecondTapEnds() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.ENEMY;
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		pen(PointerEvent.Action.HOVER_MOVE, 0, 1100);
		idle(2000);
		assertEquals(List.of("downL+shift", "upL+shift"), this.screen.calls);
		assertFalse(VirtualModifiers.isShiftDown());
	}

	@Test
	void penTapWithTheButtonReleasedJustBeforeLiftingIsStillShiftClicked() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 0, 1060);
		assertEquals(List.of("downL+shift", "upL+shift"), this.screen.calls);
	}

	@Test
	void penTapWithTheButtonAsCtrlIsCtrlClicked() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.CTRL);
		pen(PointerEvent.Action.DOWN, 2, 1010);
		pen(PointerEvent.Action.UP, 2, 1060);
		assertEquals(List.of("downL+ctrl", "upL+ctrl"), this.screen.calls);
	}

	@Test
	void penButtonPressedWhileHoveringStillAndNotMovingCountsAtOnce() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		pen(PointerEvent.Action.HOVER_MOVE, 0, 1000);
		pen(PointerEvent.Action.BUTTONS, 32, 1100);
		assertTrue(VirtualModifiers.isShiftDown());
		pen(PointerEvent.Action.BUTTONS, 0, 1200);
		assertFalse(VirtualModifiers.isShiftDown());
	}

	@Test
	void penButtonHeldBeforeTheStrokeIsShiftWithTheMouseSchemeToo() {
		start(ControlScheme.MOUSE_KEYBOARD, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		assertEquals(List.of("downL+shift", "upL+shift"), this.screen.calls);
	}

	@Test
	void penButtonAsRightClickTapsTheRightButton() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.RIGHT_CLICK);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
		this.screen.calls.clear();
		pen(PointerEvent.Action.DOWN, 0, 2010);
		pen(PointerEvent.Action.UP, 0, 2060);
		assertEquals(List.of("downL", "upL"), this.screen.calls);
	}

	@Test
	void penButtonAsRightClickWithTheMouseSchemeIsTheRightButton() {
		start(ControlScheme.MOUSE_KEYBOARD, TouchStyle.TAP_HOLD, PenButton.RIGHT_CLICK);
		pen(PointerEvent.Action.DOWN, 2, 1010);
		pen(PointerEvent.Action.UP, 2, 1060);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
	}

	@Test
	void penButtonAsDragWithTheMouseSchemeKeepsATapWithoutMovementALeftClick() {
		start(ControlScheme.MOUSE_KEYBOARD, TouchStyle.TAP_HOLD, PenButton.DRAG);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		assertEquals(List.of("downL", "upL"), this.screen.calls);
	}

	@Test
	void penButtonAsDragWithTheMouseSchemePressesMiddleOnlyOnceTheTipMoves() {
		start(ControlScheme.MOUSE_KEYBOARD, TouchStyle.TAP_HOLD, PenButton.DRAG);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.MOVE, 101, 100, 32, 1020);
		assertEquals(List.of(), this.screen.calls);
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.MOVE, 160, 100, 32, 1030);
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.UP, 160, 100, 32, 1060);
		assertEquals(List.of("downM", "upM"), this.screen.calls);
	}

	@Test
	void rightClickIsOneOfTheNamedPenButtonActions() {
		assertEquals(PenButton.RIGHT_CLICK, PenButton.parse("rightclick", PenButton.SHIFT));
		assertEquals(3, PenButton.RIGHT_CLICK.ordinal());
	}

	@Test
	void penButtonChosenLaterReachesTheRunningRouter() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.setPenButton(PenButton.CTRL);
		pen(PointerEvent.Action.DOWN, 32, 1010);
		pen(PointerEvent.Action.UP, 32, 1060);
		assertEquals(List.of("downL+ctrl", "upL+ctrl"), this.screen.calls);
	}

	@Test
	void anIniOfTheLongPressSchemeWithoutALayoutStartsOnTheDefaultLayout(@org.junit.jupiter.api.io.TempDir final java.io.File folder)
			throws java.io.IOException {
		final java.io.File ini = new java.io.File(folder, "warsmash.ini");
		java.nio.file.Files.write(ini.toPath(),
				"[Touch]\nTouchScheme=TapHold\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
		final com.etheller.warsmash.launcher.EngineSettings engine = new com.etheller.warsmash.launcher.EngineSettings(
				folder, "p", ini);
		assertEquals(TouchLayout.DOUBLE_TAP, engine.touchLayout());
		final com.etheller.warsmash.units.DataTable table = new com.etheller.warsmash.units.DataTable(
				com.etheller.warsmash.util.StringBundle.EMPTY);
		try (java.io.InputStream stream = new java.io.FileInputStream(ini)) {
			table.readTXT(stream, true);
		}
		final TouchLayout layout = TouchSettings.fromIni(table.get("Touch"), 1f, ControlScheme.TOUCH).touchLayout;
		assertEquals(TouchLayout.DOUBLE_TAP, layout);
		assertTrue(layout.doubleTapOrders() && !layout.longPressOrders());
	}

	@Test
	void theChoicesOfTheOptionsPageReachTheSettingsTheGameStartsWith(@org.junit.jupiter.api.io.TempDir final java.io.File folder)
			throws java.io.IOException {
		final java.io.File ini = new java.io.File(folder, "warsmash.ini");
		java.nio.file.Files.write(ini.toPath(), "[Emulator]\nEnableMusic=1\n\n[Touch]\nTapSlopDp=10\n"
				.getBytes(java.nio.charset.StandardCharsets.UTF_8));
		final com.etheller.warsmash.launcher.EngineSettings engine = new com.etheller.warsmash.launcher.EngineSettings(
				folder, "p", ini);
		engine.setControlScheme(ControlScheme.TOUCH);
		engine.setTouchStyle(TouchStyle.DOUBLE_TAP);
		engine.setPenButton(PenButton.RIGHT_CLICK);
		final com.etheller.warsmash.units.DataTable table = new com.etheller.warsmash.units.DataTable(
				com.etheller.warsmash.util.StringBundle.EMPTY);
		try (java.io.InputStream stream = new java.io.FileInputStream(ini)) {
			table.readTXT(stream, true);
		}
		final TouchSettings settings = TouchSettings.fromIni(table.get("Touch"), 2f, ControlScheme.MOUSE_KEYBOARD);
		assertEquals(ControlScheme.TOUCH, settings.controlScheme);
		assertEquals(TouchStyle.DOUBLE_TAP, settings.touchStyle);
		assertEquals(PenButton.RIGHT_CLICK, settings.penButton);
		assertEquals(20f, settings.tapSlopPx);
	}
	private void mobileFinger(final int pointer, final PointerEvent.Action action, final float x) {
		this.router.post(new PointerEvent(pointer, PointerEvent.Tool.FINGER, action, x, 100, 0, 1, 10, 0,
				this.clock.incrementAndGet()));
		this.router.drain();
	}

	@Test
	void rpgRoutesBothThumbsIndependentlyAndCancelsBothWhenChangingMode() {
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		mobileFinger(0, PointerEvent.Action.DOWN, 100);
		mobileFinger(1, PointerEvent.Action.DOWN, 300);
		mobileFinger(0, PointerEvent.Action.MOVE, 800);
		assertEquals(java.util.Set.of(0, 1), this.screen.mobileHeld);
		assertTrue(this.screen.calls.isEmpty(), this.screen.calls.toString());
		this.router.setScheme(ControlScheme.RTS);
		this.router.drain();
		assertTrue(this.screen.mobileHeld.isEmpty());
		assertTrue(this.screen.mobileCalls.contains("0:" + TouchTarget.POINTER_CANCEL));
		assertTrue(this.screen.mobileCalls.contains("1:" + TouchTarget.POINTER_CANCEL));
	}

	@Test
	void rpgLeavesWorldTapsAvailableWhileTheJoystickIsHeld() {
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		mobileFinger(0, PointerEvent.Action.DOWN, 100);
		mobileFinger(1, PointerEvent.Action.DOWN, 800);
		mobileFinger(1, PointerEvent.Action.UP, 800);
		assertTrue(this.screen.calls.contains("downL"), this.screen.calls.toString());
		assertEquals(java.util.Set.of(0), this.screen.mobileHeld);
		mobileFinger(0, PointerEvent.Action.UP, 800);
		assertTrue(this.screen.mobileHeld.isEmpty());
		assertEquals(2, this.screen.mobileCalls.size());
	}

	@Test
	void screenChangesCancelRpgPointersOnTheirOriginalScreen() {
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		mobileFinger(3, PointerEvent.Action.DOWN, 100);
		this.activeScreen = new Screen();
		this.router.drain();
		assertTrue(this.screen.mobileHeld.isEmpty());
		assertTrue(this.screen.mobileCalls.contains("3:" + TouchTarget.POINTER_CANCEL));
	}

	@Test
	void otherModesDoNotSendPointersToRpgControls() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.screen.mobileEnabled = true;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		assertTrue(this.screen.mobileCalls.isEmpty());
		assertTrue(this.screen.calls.contains("downL"), this.screen.calls.toString());
	}

	@Test
	void allModeTransitionsCloseTheOldModeBeforeOpeningTheNewOne() {
		for (final ControlScheme from : ControlScheme.values()) {
			for (final ControlScheme to : ControlScheme.values()) {
				if (from == to) {
					continue;
				}
				this.screen.modes.clear();
				start(from, TouchStyle.TAP_HOLD, PenButton.SHIFT);
				idle(1000);
				this.router.setScheme(to);
				idle(1100);
				assertEquals(List.of(from.name(), "closed", to.name()), this.screen.modes,
						from + " -> " + to);
			}
		}
	}

	@Test
	void everyNonRpgModeLeavesRpgPointersIdle() {
		for (final ControlScheme scheme : ControlScheme.values()) {
			if (scheme.usesMobileControls()) {
				continue;
			}
			this.screen.mobileCalls.clear();
			this.screen.mobileEnabled = true;
			start(scheme, TouchStyle.TAP_HOLD, PenButton.SHIFT);
			finger(PointerEvent.Action.DOWN, 1000);
			finger(PointerEvent.Action.MOVE, 1040);
			finger(PointerEvent.Action.UP, 1080);
			idle(2000);
			assertTrue(this.screen.mobileCalls.isEmpty(), scheme.name());
		}
	}

	@Test
	void rpgRoutesFingerPointersToMobileControls() {
		this.screen.mobileCalls.clear();
		this.screen.mobileEnabled = true;
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.MOVE, 1040);
		finger(PointerEvent.Action.UP, 1080);
		idle(2000);
		assertEquals(3, this.screen.mobileCalls.size());
	}

	@Test
	void pendingTouchClickIsDiscardedOnEveryModeChange() {
		for (final ControlScheme to : ControlScheme.values()) {
			if (to == ControlScheme.TOUCH) {
				continue;
			}
			this.screen.calls.clear();
			this.screen.kind = PointKind.ENEMY;
			start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
			finger(PointerEvent.Action.DOWN, 1000);
			finger(PointerEvent.Action.UP, 1060);
			assertTrue(this.screen.calls.isEmpty());
			this.router.setScheme(to);
			idle(1100);
			idle(2000);
			assertTrue(this.screen.calls.isEmpty(), to + ": " + this.screen.calls);
		}
	}

	@Test
	void queuedOldInputsAndCallbacksDoNotReviveAfterSwitchingAwayAndBack() {
		start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		idle(1000);
		final int[] oldCommands = { 0 };
		final Runnable delayed = this.router.bindToCurrentMode(() -> this.router.pressKey(Input.Keys.Q));
		this.router.pressKey(Input.Keys.W);
		this.router.postCommand(() -> oldCommands[0]++);
		this.router.post(new PointerEvent(0, PointerEvent.Tool.FINGER, PointerEvent.Action.DOWN,
				100, 100, 0, 1, 10, 0, 1010));
		this.router.post(new PointerEvent(0, PointerEvent.Tool.FINGER, PointerEvent.Action.UP,
				100, 100, 0, 1, 10, 0, 1040));
		this.router.setScheme(ControlScheme.RPG);
		this.router.setScheme(ControlScheme.RTS);
		delayed.run();
		idle(2000);
		assertTrue(this.screen.calls.isEmpty());
		assertTrue(this.screen.keyCalls.isEmpty());
		assertEquals(0, oldCommands[0]);
		this.router.pressKey(Input.Keys.E);
		idle(2100);
		assertEquals(List.of("down:" + Input.Keys.E), this.screen.keyCalls);
	}

	@Test
	void heldKeysAndModifiersAreReleasedBeforeTheNextModeStarts() {
		start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.pressKey(Input.Keys.SHIFT_LEFT);
		this.router.pressKey(Input.Keys.Q);
		idle(1000);
		assertTrue(VirtualModifiers.isShiftDown());
		this.router.setScheme(ControlScheme.RPG);
		idle(1100);
		assertFalse(VirtualModifiers.isShiftDown());
		assertTrue(this.screen.keyCalls.contains("up:" + Input.Keys.SHIFT_LEFT));
		assertTrue(this.screen.keyCalls.contains("up:" + Input.Keys.Q));
		final int released = this.screen.keyCalls.size();
		this.router.releaseKey(Input.Keys.Q);
		idle(1200);
		assertEquals(released, this.screen.keyCalls.size());
	}

	@Test
	void screenChangeReleasesKeysAndCancelsDragsOnTheOriginalScreen() {
		start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.pressKey(Input.Keys.Q);
		idle(1000);
		this.activeScreen = new Screen();
		this.router.releaseKey(Input.Keys.Q);
		idle(1100);
		assertEquals(List.of("down:" + Input.Keys.Q, "up:" + Input.Keys.Q), this.screen.keyCalls);
		assertEquals(1, this.screen.dragCancellations);
		assertEquals(List.of("RTS", "closed"), this.screen.modes);
		final Screen next = (Screen) this.activeScreen;
		assertTrue(next.keyCalls.isEmpty());
		assertEquals(0, next.dragCancellations);
		assertEquals(List.of("RTS"), next.modes);
	}

	@Test
	void newModeInputQueuedBeforeTheNextFrameIsKept() {
		start(ControlScheme.RPG, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		idle(1000);
		this.router.setScheme(ControlScheme.RTS);
		finger(PointerEvent.Action.DOWN, 1100);
		finger(PointerEvent.Action.UP, 1160);
		assertEquals(List.of("downL", "upL"), this.screen.calls);
	}

	@Test
	void heldPenCannotSendALongPressInTheNextMode() {
		start(ControlScheme.MOUSE_KEYBOARD, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 100, 0, 1000);
		assertEquals(List.of("downL"), this.screen.calls);
		this.router.setScheme(ControlScheme.RTS);
		idle(1100);
		idle(3000);
		assertEquals(List.of("downL"), this.screen.calls);
		assertTrue(this.screen.dragCancellations > 0);
	}

	@Test
	void closingTheScreenInAQueuedCommandStopsTheRemainingCommands() {
		start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		idle(1000);
		this.router.postCommand(() -> TouchInputRouter.detachProcessor(this.screen));
		this.router.pressKey(Input.Keys.Q);
		assertDoesNotThrow(() -> idle(1100));
		assertNull(this.activeScreen);
		assertTrue(this.screen.keyCalls.isEmpty());
		assertEquals(List.of("RTS", "closed"), this.screen.modes);
		idle(1200);
		assertEquals(List.of("RTS", "closed"), this.screen.modes);
	}

	@Test
	void closingTheScreenDuringADelayedClickStopsTheFrameHelpers() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		assertTrue(this.screen.calls.isEmpty());
		this.screen.onTouchDown = () -> TouchInputRouter.detachProcessor(this.screen);
		assertDoesNotThrow(() -> idle(2000));
		assertNull(this.activeScreen);
		assertEquals(List.of("TOUCH", "closed"), this.screen.modes);
		final Screen next = new Screen();
		this.activeScreen = next;
		idle(2100);
		assertTrue(next.calls.isEmpty());
		assertEquals(List.of("TOUCH"), next.modes);
	}

	@Test
	void closingTheScreenDuringKeyReleaseDoesNotReopenTheClosingScreen() {
		start(ControlScheme.RTS, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.pressKey(Input.Keys.Q);
		idle(1000);
		this.screen.onKeyUp = () -> TouchInputRouter.detachProcessor(this.screen);
		this.router.setScheme(ControlScheme.RPG);
		assertDoesNotThrow(() -> idle(1100));
		assertNull(this.activeScreen);
		assertEquals(List.of("down:" + Input.Keys.Q, "up:" + Input.Keys.Q), this.screen.keyCalls);
		assertEquals(List.of("RTS", "closed"), this.screen.modes);
		final Screen next = new Screen();
		this.activeScreen = next;
		idle(1200);
		assertEquals(List.of("RPG"), next.modes);
	}

	@Test
	void changingTouchLayoutDropsPendingClicksCommandsAndCallbacks() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		final Runnable delayed = this.router.bindToCurrentMode(() -> this.router.pressKey(Input.Keys.W));
		this.router.pressKey(Input.Keys.Q);
		this.router.setTouchLayout(TouchLayout.SMART);
		this.router.setTouchLayout(TouchLayout.CLASSIC);
		delayed.run();
		idle(2000);
		assertTrue(this.screen.calls.isEmpty(), this.screen.calls.toString());
		assertTrue(this.screen.keyCalls.isEmpty());
	}

	@Test
	void liveLayoutAndHoldTimeSurviveRecreatingTheTouchSession() {
		start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
		idle(500);
		this.router.setTouchLayout(TouchLayout.SMART);
		this.router.setBoxHoldMs(500);
		this.router.setScheme(ControlScheme.RTS);
		idle(600);
		this.router.setScheme(ControlScheme.TOUCH);
		idle(700);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1300);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
	}

	@Test
	void nativeLayoutSettingsDoNotCancelHeldCustomControls() {
		for (final ControlScheme scheme : List.of(ControlScheme.RTS, ControlScheme.RPG)) {
			start(scheme, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
			this.screen.mobileEnabled = true;
			this.screen.modes.clear();
			this.screen.keyCalls.clear();
			this.router.pressKey(Input.Keys.Q);
			mobileFinger(0, PointerEvent.Action.DOWN, 100);
			this.router.setTouchLayout(TouchLayout.HERO_ARENA);
			this.router.setBoxHoldMs(600);
			idle(1500);
			assertEquals(List.of(scheme.name()), this.screen.modes);
			assertEquals(List.of("down:" + Input.Keys.Q), this.screen.keyCalls);
			if (scheme.usesMobileControls()) {
				assertTrue(this.screen.mobileHeld.contains(0));
			}
			this.router.setScheme(ControlScheme.MOUSE_KEYBOARD);
			idle(1600);
		}
	}

	@Test
	void legacyTapHoldStillGivesWorldOrdersInTouchAndRpg() {
		for (final ControlScheme scheme : List.of(ControlScheme.TOUCH, ControlScheme.RPG)) {
			start(scheme, TouchStyle.TAP_HOLD, PenButton.SHIFT);
			this.screen.calls.clear();
			finger(PointerEvent.Action.DOWN, 1000);
			idle(1400);
			finger(PointerEvent.Action.UP, 1500);
			assertEquals(List.of("downR", "upR"), this.screen.calls, scheme.name());
		}
	}

	@Test
	void nativeSmartLayoutWorksEvenWithALegacyTapHoldPreference() {
		start(ControlScheme.TOUCH, TouchStyle.TAP_HOLD, PenButton.SHIFT);
		this.router.setTouchLayout(TouchLayout.SMART);
		this.screen.kind = PointKind.ENEMY;
		finger(PointerEvent.Action.DOWN, 1000);
		finger(PointerEvent.Action.UP, 1060);
		assertEquals(List.of("downR", "upR"), this.screen.calls);
		this.screen.calls.clear();
		finger(PointerEvent.Action.DOWN, 2000);
		idle(2400);
		finger(PointerEvent.Action.UP, 2500);
		assertFalse(this.screen.calls.contains("downR"), "Holding selects; it must not issue a legacy order");
	}

	@Test
	void customWorldTapsIgnoreEverySavedNativeLayout() {
		for (final ControlScheme scheme : List.of(ControlScheme.RTS, ControlScheme.RPG)) {
			for (final TouchLayout layout : TouchLayout.values()) {
				start(ControlScheme.TOUCH, TouchStyle.DOUBLE_TAP, PenButton.SHIFT);
				this.router.setTouchLayout(layout);
				this.router.setScheme(scheme);
				this.screen.calls.clear();
				this.screen.kind = PointKind.ENEMY;
				finger(PointerEvent.Action.DOWN, 1000);
				finger(PointerEvent.Action.UP, 1060);
				idle(2000);
				assertEquals(List.of("downL", "upL"), this.screen.calls, scheme + " / " + layout);
				assertEquals(0f, TouchInputRouter.magnetTapPx(), "Native tap magnet must not change custom selection");
			}
		}
	}

}
