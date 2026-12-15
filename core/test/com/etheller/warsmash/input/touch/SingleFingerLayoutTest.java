package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.ControlTips;

class SingleFingerLayoutTest {
	private static final float SLOP = 10;
	private static final long BOX_MS = 250;

	private static final class Recorder implements GestureListener {
		final List<String> calls = new ArrayList<>();
		boolean panAllowed = true;

		@Override
		public boolean panOnDrag(final float x, final float y) {
			return this.panAllowed;
		}

		@Override
		public void boxReady() {
			this.calls.add("boxReady");
		}

		@Override
		public void pointerAt(final float x, final float y) {
		}

		@Override
		public void tap(final float x, final float y, final boolean pen) {
			this.calls.add("tap");
		}

		@Override
		public void secondaryTap(final float x, final float y) {
			this.calls.add("secondaryTap");
		}

		@Override
		public void longPress(final float x, final float y) {
			this.calls.add("longPress");
		}

		@Override
		public void longPressEnd(final float x, final float y) {
			this.calls.add("longPressEnd");
		}

		@Override
		public void holdTap(final float heldX, final float heldY) {
		}

		@Override
		public void dragStart(final float x, final float y, final boolean pen) {
			this.calls.add("boxStart " + (int) x + "," + (int) y);
		}

		@Override
		public void drag(final float x, final float y) {
			this.calls.add("box " + (int) x + "," + (int) y);
		}

		@Override
		public void dragEnd(final float x, final float y) {
			this.calls.add("boxEnd");
		}

		@Override
		public void panStart(final float x, final float y) {
			this.calls.add("panStart " + (int) x + "," + (int) y);
		}

		@Override
		public void pan(final float x, final float y) {
			this.calls.add("pan " + (int) x + "," + (int) y);
		}

		@Override
		public void panEnd(final float x, final float y) {
			this.calls.add("panEnd");
		}

		@Override
		public void zoom(final float steps) {
		}

		@Override
		public void twoFingerTap(final float x, final float y) {
		}

		@Override
		public void cancel() {
			this.calls.add("cancel");
		}
	}

	private Recorder recorder;
	private GestureRecognizer recognizer;

	@BeforeEach
	void setUp() {
		this.recorder = new Recorder();
		this.recognizer = new GestureRecognizer(settings(TouchLayout.DOUBLE_TAP), this.recorder);
	}

	private static TouchSettings settings(final TouchLayout layout) {
		final TouchSettings d = TouchSettings.defaults(1f, ControlScheme.TOUCH);
		final TouchSettings settings = new TouchSettings(SLOP, d.penSlopPx, d.tapMaxMs, d.longPressMs,
				d.twoFingerWindowMs, d.twoFingerTapMs, d.pinchStartRatio, d.pinchStepRatio, d.buildAimOffsetPx,
				d.ghostTapRadiusPx, d.palmTouchMajorPx, d.penFingerPolicy, d.palmRejection, ControlScheme.TOUCH, 250,
				32, layout, BOX_MS);
		// The fork lets the player say what the pen's side button is; these tests are about the right click it gives
		// when it is set to that.
		settings.penButton = PenButton.RIGHT_CLICK;
		return settings;
	}

	private void send(final int id, final PointerEvent.Action action, final float x, final float y, final long time) {
		this.recognizer.onEvent(new PointerEvent(id, PointerEvent.Tool.FINGER, action, x, y, 0, 1, 10, 0, time));
		this.recognizer.update(time);
	}

	private void down(final float x, final float y, final long time) {
		send(0, PointerEvent.Action.DOWN, x, y, time);
	}

	private void move(final float x, final float y, final long time) {
		send(0, PointerEvent.Action.MOVE, x, y, time);
	}

	private void up(final float x, final float y, final long time) {
		send(0, PointerEvent.Action.UP, x, y, time);
	}

	@Test
	void dragBeforeTheBoxTimePansFromWherePastTheSlopTheFingerIs() {
		down(100, 100, 0);
		move(115, 100, 100);
		move(130, 100, 120);
		up(130, 100, 140);
		assertEquals(List.of("panStart 115,100", "pan 115,100", "pan 130,100", "panEnd"), this.recorder.calls);
	}

	@Test
	void dragAfterTheBoxTimeDrawsABoxFromTheDownPoint() {
		down(100, 100, 0);
		this.recognizer.update(255);
		move(115, 100, 260);
		up(115, 100, 300);
		assertEquals(List.of("boxReady", "boxStart 100,100", "box 115,100", "boxEnd"), this.recorder.calls);
	}

	@Test
	void theBoxIsDecidedAtTheMoveEvenIfNoFrameTickedBetween() {
		down(100, 100, 0);
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.FINGER, PointerEvent.Action.MOVE, 120, 100, 0, 1, 10, 0, 251));
		assertEquals(List.of("boxStart 100,100", "box 120,100"), this.recorder.calls);
	}

	@Test
	void theDecisionIsTakenOnceAndTimeNoLongerSwitchesAPan() {
		down(100, 100, 0);
		move(115, 100, 100);
		move(140, 100, 600);
		up(140, 100, 700);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.startsWith("box")), this.recorder.calls.toString());
		assertEquals("panEnd", this.recorder.calls.get(this.recorder.calls.size() - 1));
	}

	@Test
	void aBoxStaysABoxWhenTheFingerMovesBackAndForth() {
		down(100, 100, 0);
		move(115, 100, 300);
		move(101, 100, 320);
		move(90, 100, 340);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.startsWith("pan")), this.recorder.calls.toString());
	}

	@Test
	void movingWithinTheSlopDecidesNothingAndLiftingIsATap() {
		down(100, 100, 0);
		move(105, 104, 100);
		up(105, 104, 150);
		assertEquals(List.of("tap"), this.recorder.calls);
	}

	@Test
	void theSlopIsTenDpAndOnlyBeyondItTheFingerDecides() {
		down(100, 100, 0);
		move(110, 100, 50);
		assertTrue(this.recorder.calls.isEmpty());
		move(110.5f, 100, 60);
		assertEquals("panStart 110,100", this.recorder.calls.get(0));
	}

	@Test
	void theHapticTickComesOnceWhenTheBoxTimePassesWithTheFingerStillInTheSlop() {
		down(100, 100, 0);
		this.recognizer.update(249);
		assertTrue(this.recorder.calls.isEmpty());
		this.recognizer.update(250);
		this.recognizer.update(260);
		assertEquals(List.of("boxReady"), this.recorder.calls);
	}

	@Test
	void noTickWhenThePanAlreadyStarted() {
		down(100, 100, 0);
		move(120, 100, 100);
		this.recognizer.update(400);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.equals("boxReady")), this.recorder.calls.toString());
	}

	@Test
	void aBoxAfterTheLongPressTimeIsStillABox() {
		down(100, 100, 0);
		this.recognizer.update(310);
		move(120, 100, 330);
		up(120, 100, 360);
		assertEquals(List.of("boxReady", "longPress", "boxStart 100,100", "box 120,100", "boxEnd"),
				this.recorder.calls);
	}

	@Test
	void aSlowerBoxTimeThanTheLongPressStillPansWhenMovedEarlier() {
		this.recognizer.setBoxHoldMs(500);
		down(100, 100, 0);
		this.recognizer.update(310);
		move(120, 100, 400);
		assertEquals(List.of("longPress", "panStart 120,100", "pan 120,100"), this.recorder.calls);
	}

	@Test
	void theBoxTimeIsItsOwnSettingFromTheLongPress() {
		this.recognizer.setBoxHoldMs(100);
		down(100, 100, 0);
		move(120, 100, 120);
		assertEquals("boxStart 100,100", this.recorder.calls.get(0));
	}

	@Test
	void aPressWhereTheCameraMayNotMoveIsTheClassicBox() {
		this.recorder.panAllowed = false;
		down(100, 100, 0);
		move(120, 100, 50);
		assertEquals(List.of("boxStart 100,100", "box 120,100"), this.recorder.calls);
	}

	@Test
	void classicLayoutNeverPansWithOneFinger() {
		this.recognizer = new GestureRecognizer(settings(TouchLayout.CLASSIC), this.recorder);
		down(100, 100, 0);
		move(120, 100, 50);
		assertEquals(List.of("boxStart 100,100", "box 120,100"), this.recorder.calls);
	}

	@Test
	void switchingTheLayoutAppliesToTheNextPress() {
		this.recognizer = new GestureRecognizer(settings(TouchLayout.CLASSIC), this.recorder);
		this.recognizer.setTouchLayout(TouchLayout.DOUBLE_TAP);
		down(100, 100, 0);
		move(120, 100, 50);
		assertEquals("panStart 120,100", this.recorder.calls.get(0));
	}

	@Test
	void aPenDragFollowsTheLayoutLikeAFinger() {
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 100, 0, 1, 10, 0, 0));
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.MOVE, 130, 100, 0, 1, 10, 0, 50));
		assertEquals("panStart 130,100", this.recorder.calls.get(0));
	}

	@Test
	void aPenHeldLongEnoughBoxSelectsLikeAFinger() {
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 100, 0, 1, 10, 0, 0));
		this.recognizer.update(BOX_MS + 10);
		this.recognizer.onEvent(new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.MOVE, 130, 100, 0, 1,
				10, 0, BOX_MS + 20));
		assertEquals(List.of("boxReady", "boxStart 100,100", "box 130,100"), this.recorder.calls);
	}

	@Test
	void aPenTapWithTheButtonHeldIsTheSmartOrder() {
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 100, 32, 1, 10, 0, 0));
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.UP, 100, 100, 32, 1, 10, 0, 50));
		assertEquals(List.of("secondaryTap"), this.recorder.calls);
	}

	@Test
	void aPenWithTheButtonPressedLaterInTheStrokeStillGivesTheOrder() {
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 100, 0, 1, 10, 0, 0));
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.MOVE, 101, 100, 32, 1, 10, 0, 20));
		this.recognizer.onEvent(
				new PointerEvent(0, PointerEvent.Tool.STYLUS, PointerEvent.Action.UP, 101, 100, 0, 1, 10, 0, 50));
		assertEquals(List.of("secondaryTap"), this.recorder.calls);
	}

	@Test
	void aSecondFingerDuringTheOneFingerPanBecomesThePinchPan() {
		down(100, 100, 0);
		move(120, 100, 100);
		send(1, PointerEvent.Action.DOWN, 200, 100, 200);
		assertEquals("panEnd", this.recorder.calls.get(this.recorder.calls.size() - 1));
		send(1, PointerEvent.Action.MOVE, 230, 100, 250);
		send(0, PointerEvent.Action.MOVE, 150, 100, 250);
		assertTrue(this.recorder.calls.stream().filter(c -> c.startsWith("panStart")).count() == 2,
				this.recorder.calls.toString());
	}

	@Test
	void aCancelledOneFingerPanReleasesTheCamera() {
		down(100, 100, 0);
		move(120, 100, 100);
		send(0, PointerEvent.Action.CANCEL, 120, 100, 150);
		assertEquals(List.of("panStart 120,100", "pan 120,100", "panEnd", "cancel"), this.recorder.calls);
	}

	@Test
	void holdingAWorldPressAndLiftingWithoutMovingGivesNoTapAndNoDrag() {
		down(100, 100, 0);
		this.recognizer.update(400);
		up(100, 100, 500);
		assertEquals(List.of("boxReady", "longPress", "longPressEnd"), this.recorder.calls);
	}

	@Test
	void aLongPressOnAButtonKeepsTheTooltipAndFiresNoCommandOnRelease() {
		this.recorder.panAllowed = false;
		down(100, 100, 0);
		this.recognizer.update(400);
		up(100, 100, 500);
		assertEquals(List.of("longPress", "longPressEnd"), this.recorder.calls);
	}

	@Test
	void theBoxTimesAreFixedAndTheStoredValueSnapsToTheNearest() {
		assertEquals(3, ControlTips.boxHoldIndex(TouchSettings.DEFAULT_BOX_HOLD_MS));
		assertEquals(0, ControlTips.boxHoldIndex(0));
		assertEquals(ControlTips.boxHoldSteps().length - 1, ControlTips.boxHoldIndex(9000));
		assertEquals(4, ControlTips.boxHoldIndex(320));
	}
}
