package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;

/** The ring and the bar of the Hero Arena scheme through the router: their fingers never reach the gestures. */
class HeroArenaRouterTest {
	private final AtomicLong clock = new AtomicLong();
	private final List<String> calls = new ArrayList<>();
	private final List<float[]> scrolls = new ArrayList<>();
	private int barSlot = -1;
	private boolean ringShown = true;
	private Object screen;
	private Input savedInput;
	private TouchInputRouter router;

	@BeforeEach
	void setUp() {
		this.screen = Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { InputProcessor.class, TouchTarget.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "touchRing":
						if (!this.ringShown) {
							return false;
						}
						final float[] out = (float[]) args[0];
						out[0] = 200;
						out[1] = 500;
						out[2] = 100;
						return true;
					case "touchArenaSlotAt":
						return this.barSlot;
					case "touchArenaHold":
						this.calls.add("hold" + args[0]);
						return null;
					case "touchArenaTap":
						this.calls.add("tap" + args[0]);
						return null;
					case "touchCenterOnHero":
						this.calls.add("center");
						return null;
					case "touchStick":
						this.scrolls.add(new float[] { (Float) args[0], (Float) args[1], (Boolean) args[2] ? 1 : 0 });
						return null;
					case "pointKindAt":
						return PointKind.ENEMY;
					case "hasOrderableSelection":
						return true;
					case "selectionRoles":
						return TapOrders.MOVABLE | TapOrders.ARMY;
					case "touchDown":
					case "touchUp":
						this.calls.add(method.getName());
						return false;
					default:
						final Class<?> type = method.getReturnType();
						if (type == boolean.class) {
							return false;
						}
						if (type == int.class) {
							return -1;
						}
						return null;
					}
				});
		this.savedInput = Gdx.input;
		Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] { Input.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getInputProcessor")) {
						return this.screen;
					}
					final Class<?> type = method.getReturnType();
					return type == boolean.class ? (Object) false
							: type == int.class ? (Object) 0 : type == float.class ? (Object) 0f
									: type == long.class ? (Object) 0L : null;
				});
	}

	@AfterEach
	void tearDown() {
		Gdx.input = this.savedInput;
		TouchInputRouter.install(null);
	}

	private void start(final TouchLayout layout) {
		final TouchSettings d = TouchSettings.defaults(1f, ControlScheme.TOUCH);
		this.router = new TouchInputRouter(new TouchSettings(d.tapSlopPx, d.penSlopPx, d.tapMaxMs, d.longPressMs,
				d.twoFingerWindowMs, d.twoFingerTapMs, d.pinchStartRatio, d.pinchStepRatio, d.buildAimOffsetPx,
				d.ghostTapRadiusPx, d.palmTouchMajorPx, d.penFingerPolicy, d.palmRejection, ControlScheme.TOUCH, 250,
				32), this.clock::get, false);
		TouchInputRouter.install(this.router);
		this.router.setTouchLayout(layout);
	}

	private void send(final int pointer, final PointerEvent.Action action, final float x, final float y,
			final long time) {
		this.clock.set(time);
		this.router.post(new PointerEvent(pointer, PointerEvent.Tool.FINGER, action, x, y, 0, 1, 10, 0, time));
		this.router.drain();
	}

	@Test
	void aFingerOnTheRingPushesTheCameraAndGivesNoOrder() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		assertTrue(TouchInputRouter.ringHeld());
		// the lean is measured from where the finger landed, a whole radius to the right is the full push
		send(0, PointerEvent.Action.MOVE, 330, 500, 1050);
		send(0, PointerEvent.Action.MOVE, 330, 500, 1100);
		assertFalse(this.scrolls.isEmpty());
		final float[] last = this.scrolls.get(this.scrolls.size() - 1);
		assertEquals(1f, last[0], 0.01f);
		assertEquals(0f, last[1], 0.01f);
		send(0, PointerEvent.Action.UP, 330, 500, 1200);
		assertFalse(TouchInputRouter.ringHeld());
		final float[] release = this.scrolls.get(this.scrolls.size() - 1);
		assertEquals(0f, release[2], 0f, "the game is told the stick let go");
		assertEquals(List.of(), this.calls);
	}

	@Test
	void aTapOnTheRingBringsTheCameraBackToTheHeroAndPushesNothing() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 205, 505, 1000);
		send(0, PointerEvent.Action.UP, 205, 505, 1100);
		assertEquals(List.of("center"), this.calls);
		assertTrue(this.scrolls.isEmpty());
	}

	@Test
	void theRingKeepsTheFingerButTheOtherFingerGivesItsOrder() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		send(1, PointerEvent.Action.DOWN, 900, 300, 1010);
		send(1, PointerEvent.Action.UP, 900, 300, 1060);
		send(0, PointerEvent.Action.UP, 230, 500, 1300);
		send(0, PointerEvent.Action.HOVER_EXIT, 0, 0, 2000);
		assertTrue(this.calls.contains("touchDown"), "the other finger tapped the world: " + this.calls);
		assertFalse(this.calls.contains("center"));
	}

	@Test
	void aFingerThatRestsOnAHeroOfTheBarOnlyHoldsItsTip() {
		start(TouchLayout.HERO_ARENA);
		this.barSlot = 3;
		send(0, PointerEvent.Action.DOWN, 900, 40, 1000);
		send(0, PointerEvent.Action.UP, 900, 40, 1600);
		assertEquals(List.of("hold3", "hold-1"), this.calls);
	}

	@Test
	void aShortTapOnAHeroOfTheBarTapsThatHeroAndPushesNothing() {
		start(TouchLayout.HERO_ARENA);
		this.barSlot = 3;
		send(0, PointerEvent.Action.DOWN, 900, 40, 1000);
		send(0, PointerEvent.Action.UP, 900, 40, 1060);
		assertEquals(List.of("hold3", "hold-1", "tap3"), this.calls);
	}

	@Test
	void aFingerThatLeavesTheHeroBeforeLiftingTapsNothing() {
		assertFalse(TouchInputRouter.isArenaTap(true, 3, 4, 50, 350));
		assertFalse(TouchInputRouter.isArenaTap(true, 3, -1, 50, 350));
		assertFalse(TouchInputRouter.isArenaTap(false, 3, 3, 50, 350));
		assertTrue(TouchInputRouter.isArenaTap(true, 3, 3, 50, 350));
	}

	@Test
	void otherSchemesLeaveTheRingAndTheBarAlone() {
		start(TouchLayout.SMART);
		this.barSlot = 3;
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		assertFalse(TouchInputRouter.ringHeld());
		send(0, PointerEvent.Action.UP, 230, 500, 1060);
		assertFalse(this.calls.contains("center"));
		assertFalse(this.calls.contains("hold3"));
		assertTrue(this.scrolls.isEmpty());
	}

	@Test
	void theRingLetsGoWhenTheGameTakesTheControlAway() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		assertTrue(TouchInputRouter.ringHeld());
		this.ringShown = false;
		send(0, PointerEvent.Action.MOVE, 300, 500, 1400);
		assertFalse(TouchInputRouter.ringHeld());
	}

	@Test
	void changingTheSchemeLetsGoOfTheRing() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		this.router.setTouchLayout(TouchLayout.SMART);
		this.router.drain(); // Platform settings are applied on the input owner's render thread.
		assertFalse(TouchInputRouter.ringHeld());
	}

	@ParameterizedTest
	@EnumSource(value = ControlScheme.class, names = { "MOUSE_KEYBOARD", "RTS", "AUTO_LR", "RPG" })
	void savedArenaLayoutCannotCaptureOtherModes(final ControlScheme scheme) {
		start(TouchLayout.HERO_ARENA);
		this.router.setScheme(scheme);
		this.barSlot = 3;
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		assertFalse(TouchInputRouter.ringHeld(), scheme.name());
		send(0, PointerEvent.Action.UP, 230, 500, 1060);
		send(1, PointerEvent.Action.DOWN, 900, 40, 1200);
		send(1, PointerEvent.Action.UP, 900, 40, 1260);
		assertFalse(this.calls.contains("center"), scheme.name());
		assertFalse(this.calls.contains("hold3"), scheme.name());
		assertTrue(this.scrolls.isEmpty(), scheme.name());
	}

	@ParameterizedTest
	@EnumSource(value = ControlScheme.class, names = { "MOUSE_KEYBOARD", "RTS", "AUTO_LR", "RPG" })
	void modeSwitchReleasesBothArenaPointersBeforeAnyNewInput(final ControlScheme next) {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		send(0, PointerEvent.Action.MOVE, 330, 500, 1100);
		this.barSlot = 3;
		send(1, PointerEvent.Action.DOWN, 900, 40, 1110);
		assertTrue(TouchInputRouter.ringHeld());
		this.router.setScheme(next);
		this.router.drain();
		assertFalse(TouchInputRouter.ringHeld());
		assertTrue(this.calls.contains("hold-1"));
		assertEquals(0f, this.scrolls.get(this.scrolls.size() - 1)[2]);
		this.router.setScheme(ControlScheme.TOUCH);
		this.router.drain();
		assertFalse(TouchInputRouter.ringHeld());
	}

	@Test
	void changingScreensReleasesTheArenaOnItsOriginalOwner() {
		start(TouchLayout.HERO_ARENA);
		send(0, PointerEvent.Action.DOWN, 230, 500, 1000);
		send(0, PointerEvent.Action.MOVE, 330, 500, 1100);
		this.barSlot = 3;
		send(1, PointerEvent.Action.DOWN, 900, 40, 1110);
		this.screen = new com.badlogic.gdx.InputAdapter();
		this.router.drain();
		assertFalse(TouchInputRouter.ringHeld());
		assertTrue(this.calls.contains("hold-1"), "Release belongs to the old screen");
		assertEquals(0f, this.scrolls.get(this.scrolls.size() - 1)[2]);
	}
}
