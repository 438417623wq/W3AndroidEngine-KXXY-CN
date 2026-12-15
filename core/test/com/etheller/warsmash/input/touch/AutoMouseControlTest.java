package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.AutoMouseResolver.MouseAction;
import com.etheller.warsmash.input.touch.AutoMouseResolver.TargetKind;

class AutoMouseControlTest {
	@AfterEach
	void resetState() {
		TouchInputRouter.install(null);
		RtsOverlayState.get().setPanSpeed(1f);
		RtsOverlayState.get().setBoxHoldMs(260);
	}

	@Test
	void schemeParsesAndFlagsAreIsolated() {
		assertEquals(ControlScheme.AUTO_LR, ControlScheme.parse("AutoLR", ControlScheme.TOUCH));
		assertEquals(ControlScheme.AUTO_LR, ControlScheme.parse(" autolr ", ControlScheme.TOUCH));
		assertTrue(ControlScheme.AUTO_LR.usesFingers());
		assertFalse(ControlScheme.AUTO_LR.usesMobileControls());
		assertFalse(ControlScheme.AUTO_LR.usesNativeTouchLayout());
	}

	@Test
	void p0StatesAlwaysForceLeftClick() {
		final int army = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_ATTACKER;
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(true, false, false, TargetKind.ENEMY, army));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, true, false, TargetKind.GROUND, army));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, true, TargetKind.GROUND, army));
	}

	@Test
	void resolverTruthTableCoversAllWarcraftTargets() {
		final int army = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_ATTACKER;
		final int worker = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_WORKER;
		final int tower = AutoMouseResolver.CAP_ATTACKER;
		final int barracks = AutoMouseResolver.CAP_RALLYABLE;
		final int hero = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_ATTACKER
				| AutoMouseResolver.CAP_INVENTORY;

		// Ground: pure right-click move for movable, rally for production building, left click if nothing controllable.
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.GROUND, army));
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.GROUND, barracks));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.GROUND, 0));

		// Enemy: right click for army and static tower, left click to inspect when nothing controllable or barracks only.
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ENEMY, army));
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ENEMY, tower));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ENEMY, barracks));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ENEMY, 0));

		// Own unit vs smart interact (repair, board, heal, return gold).
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.OWN_UNIT, army));
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.SMART_INTERACT, worker));

		// Resource (tree / gold mine): workers gather, barracks sets rally, army does not waste move.
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.RESOURCE, worker));
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.RESOURCE, barracks));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.RESOURCE, army));

		// Item on ground: hero with inventory picks up; army without inventory inspects.
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ITEM, hero));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ITEM, army));

		// Shop / Tavern always left-clicks to open purchase UI.
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.SHOP, hero));

		// Attackable destructable (barrel/gate) & UI/minimap/other.
		assertEquals(MouseAction.RIGHT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.ATTACKABLE_DESTRUCTABLE, army));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.INTERFACE, army));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.MINIMAP, army));
		assertEquals(MouseAction.LEFT_CLICK,
				AutoMouseResolver.resolve(false, false, false, TargetKind.OTHER, army));
	}

	@Test
	void tapGroundMovesWithPureRightClickAndNeverAttackMoves() {
		final StubTarget target = new StubTarget();
		target.kind = TargetKind.GROUND;
		target.caps = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_ATTACKER;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 300, 300, 0));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 302, 301, 50));

		assertEquals(List.of("secondaryTap"), delegate.events);
	}

	@Test
	void oneFingerDragPansImmediatelyWithoutPause() {
		final StubTarget target = new StubTarget();
		target.kind = TargetKind.GROUND;
		target.caps = AutoMouseResolver.CAP_MOVABLE;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 300, 300, 0));
		recognizer.onEvent(finger(1, PointerEvent.Action.MOVE, 360, 300, 30));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 380, 300, 60));

		assertTrue(delegate.events.contains("panStart"));
		assertTrue(delegate.events.contains("pan"));
		assertTrue(delegate.events.contains("panEnd"));
		assertFalse(delegate.events.contains("dragStart"));
	}

	@Test
	void pauseThenDragDrawsSelectionBox() {
		final StubTarget target = new StubTarget();
		target.kind = TargetKind.GROUND;
		target.caps = AutoMouseResolver.CAP_MOVABLE;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 300, 300, 0));
		recognizer.update(210);
		recognizer.onEvent(finger(1, PointerEvent.Action.MOVE, 380, 360, 230));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 400, 380, 260));

		assertTrue(delegate.events.contains("dragStart"));
		assertTrue(delegate.events.contains("drag"));
		assertTrue(delegate.events.contains("dragEnd"));
		assertFalse(delegate.events.contains("panStart"));
		assertFalse(delegate.events.contains("tap"));
	}

	@Test
	void pauseThenReleaseTriggersForcedLeftClickEvenOnEnemy() {
		final StubTarget target = new StubTarget();
		target.kind = TargetKind.ENEMY;
		target.caps = AutoMouseResolver.CAP_MOVABLE | AutoMouseResolver.CAP_ATTACKER;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 300, 300, 0));
		recognizer.update(210);
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 301, 300, 220));

		assertEquals(List.of("tap"), delegate.events);
	}

	@Test
	void minimapTapIsLeftClickAndMinimapHoldIsRightClickWithoutExtraLeftClick() {
		final StubTarget target = new StubTarget();
		target.minimap = true;
		target.kind = TargetKind.MINIMAP;
		target.caps = AutoMouseResolver.CAP_MOVABLE;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		// Short tap on minimap -> left click (jump camera).
		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 40, 400, 0));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 40, 400, 40));
		assertEquals(List.of("tap"), delegate.events);

		// Hold on minimap -> right click (map-wide move/rally), release emits no extra left click.
		delegate.events.clear();
		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 40, 400, 100));
		recognizer.update(320);
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 40, 400, 350));
		assertEquals(List.of("secondaryTap"), delegate.events);
	}

	@Test
	void twoFingerTapCancelsActiveCommandOrSendsFallbackRightClick() {
		final StubTarget target = new StubTarget();
		target.kind = TargetKind.SHOP;
		target.caps = AutoMouseResolver.CAP_MOVABLE;
		final RecordingDelegate delegate = new RecordingDelegate();
		final GestureRecognizer recognizer = recognizerFor(target, delegate, 200);

		// No active command -> fallback right click (e.g. walk near shop).
		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 200, 200, 0));
		recognizer.onEvent(finger(2, PointerEvent.Action.DOWN, 260, 200, 20));
		recognizer.onEvent(finger(2, PointerEvent.Action.UP, 260, 200, 60));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 200, 200, 70));
		assertEquals(List.of("secondaryTap"), delegate.events);

		// Active command -> cancel via twoFingerTap.
		delegate.events.clear();
		target.activeCommand = true;
		recognizer.onEvent(finger(1, PointerEvent.Action.DOWN, 200, 200, 200));
		recognizer.onEvent(finger(2, PointerEvent.Action.DOWN, 260, 200, 220));
		recognizer.onEvent(finger(2, PointerEvent.Action.UP, 260, 200, 260));
		recognizer.onEvent(finger(1, PointerEvent.Action.UP, 200, 200, 270));
		assertEquals(List.of("twoFingerTap"), delegate.events);
	}

	private static GestureRecognizer recognizerFor(final StubTarget target, final RecordingDelegate delegate,
			final long boxHoldMs) {
		final TouchSettings settings = TouchSettings.defaults(1f, ControlScheme.AUTO_LR);
		final RtsOverlayState state = RtsOverlayState.get();
		state.setBoxHoldMs((int) boxHoldMs);
		state.setPanSpeed(1f);
		final AutoMouseGestureListener listener = new AutoMouseGestureListener(delegate, null, () -> target, state,
				false);
		final GestureRecognizer recognizer = new GestureRecognizer(settings, listener);
		recognizer.setLongPressMs(boxHoldMs);
		return recognizer;
	}

	private static PointerEvent finger(final int id, final PointerEvent.Action action, final float x, final float y,
			final long timeMillis) {
		return new PointerEvent(id, PointerEvent.Tool.FINGER, action, x, y, 0, 0, 0, 0, timeMillis);
	}

	private static final class RecordingDelegate implements GestureListener {
		final List<String> events = new ArrayList<>();

		@Override
		public void pointerAt(final float x, final float y) {
		}

		@Override
		public void tap(final float x, final float y, final boolean pen) {
			this.events.add("tap");
		}

		@Override
		public void secondaryTap(final float x, final float y) {
			this.events.add("secondaryTap");
		}

		@Override
		public void attackMoveTap(final float x, final float y) {
			this.events.add("attackMoveTap");
		}

		@Override
		public void longPress(final float x, final float y) {
			this.events.add("longPress");
		}

		@Override
		public void longPressEnd(final float x, final float y) {
			this.events.add("longPressEnd");
		}

		@Override
		public void holdTap(final float heldX, final float heldY) {
			this.events.add("holdTap");
		}

		@Override
		public void dragStart(final float x, final float y, final boolean pen) {
			this.events.add("dragStart");
		}

		@Override
		public void drag(final float x, final float y) {
			this.events.add("drag");
		}

		@Override
		public void dragEnd(final float x, final float y) {
			this.events.add("dragEnd");
		}

		@Override
		public void panStart(final float x, final float y) {
			this.events.add("panStart");
		}

		@Override
		public void pan(final float x, final float y) {
			this.events.add("pan");
		}

		@Override
		public void panEnd(final float x, final float y) {
			this.events.add("panEnd");
		}

		@Override
		public void zoom(final float steps) {
			this.events.add("zoom");
		}

		@Override
		public void twoFingerTap(final float x, final float y) {
			this.events.add("twoFingerTap");
		}

		@Override
		public void cancel() {
			this.events.add("cancel");
		}
	}

	private static final class StubTarget implements TouchTarget {
		TargetKind kind = TargetKind.GROUND;
		int caps;
		boolean activeCommand;
		boolean placingBuilding;
		boolean carryingItem;
		boolean minimap;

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
			return this.activeCommand;
		}

		@Override
		public boolean isPlacingBuilding() {
			return this.placingBuilding;
		}

		@Override
		public boolean isCarryingItem() {
			return this.carryingItem;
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
		}

		@Override
		public void endTouchHover() {
		}

		@Override
		public boolean skipCinematic() {
			return false;
		}

		@Override
		public boolean isOverMinimap(final int screenX, final int screenY) {
			return this.minimap;
		}

		@Override
		public int autoSelectionCapabilities() {
			return this.caps;
		}

		@Override
		public TargetKind autoTargetKindAt(final int screenX, final int screenY) {
			return this.kind;
		}
	}
}
