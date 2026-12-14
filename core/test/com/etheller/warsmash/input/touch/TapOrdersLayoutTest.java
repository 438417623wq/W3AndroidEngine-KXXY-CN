package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.ControlTips;

class TapOrdersLayoutTest {
	private static final float SLOP = 10;
	private static final long BOX_MS = 250;
	private static final int ARMY = TapOrders.MOVABLE | TapOrders.ARMY;
	private static final int WORKERS = TapOrders.MOVABLE | TapOrders.WORKER;

	private static final class FakeTarget implements TouchTarget {
		final Map<Integer, PointKind> kinds = new HashMap<>();
		final Map<Integer, Boolean> ownOrderTargets = new HashMap<>();
		int roles = ARMY;
		boolean activeCommand;
		boolean placing;
		boolean carrying;
		boolean hero = true;
		boolean selection = true;
		List<String> calls = new ArrayList<>();

		void at(final int x, final PointKind kind) {
			this.kinds.put(x, kind);
		}

		@Override
		public PointKind pointKindAt(final int screenX, final int screenY) {
			return this.kinds.getOrDefault(screenX, PointKind.GROUND);
		}

		@Override
		public int selectionRoles() {
			return this.roles;
		}

		@Override
		public boolean hasOrderableSelection() {
			return this.roles != 0;
		}

		@Override
		public boolean isOwnOrderTargetAt(final int screenX, final int screenY) {
			return this.ownOrderTargets.getOrDefault(screenX, false);
		}

		@Override
		public boolean hasActiveCommand() {
			return this.activeCommand;
		}

		@Override
		public boolean isPlacingBuilding() {
			return this.placing;
		}

		@Override
		public boolean isCarryingItem() {
			return this.carrying;
		}

		@Override
		public boolean touchSelectArenaHero() {
			if (!this.hero) {
				return false;
			}
			this.calls.add("selectHero");
			this.roles = ARMY;
			return true;
		}

		@Override
		public boolean touchClearSelection() {
			if (!this.selection) {
				return false;
			}
			this.calls.add("clearSelection");
			this.selection = false;
			return true;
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
	}

	/** What reaches the adapter: "select", "smart" (right click), camera and box calls. */
	private static final class Recorder implements GestureListener {
		final List<String> calls = new ArrayList<>();
		boolean world = true;

		private static String at(final float x, final float y) {
			return (int) x + "," + (int) y;
		}

		@Override
		public boolean panOnDrag(final float x, final float y) {
			return this.world;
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
			this.calls.add("select " + at(x, y));
		}

		@Override
		public void secondaryTap(final float x, final float y) {
			this.calls.add("smart " + at(x, y));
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
			this.calls.add("boxStart " + at(x, y));
		}

		@Override
		public void drag(final float x, final float y) {
			this.calls.add("box " + at(x, y));
		}

		@Override
		public void dragEnd(final float x, final float y) {
			this.calls.add("boxEnd");
		}

		@Override
		public void panStart(final float x, final float y) {
			this.calls.add("panStart " + at(x, y));
		}

		@Override
		public void pan(final float x, final float y) {
			this.calls.add("pan " + at(x, y));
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

	private final AtomicLong clock = new AtomicLong();
	private FakeTarget target;
	private Recorder recorder;
	private GestureRecognizer recognizer;
	private DoubleTapMapper mapper;

	@BeforeEach
	void setUp() {
		this.target = new FakeTarget();
		this.recorder = new Recorder();
		this.target.calls = this.recorder.calls;
		build(TouchLayout.SMART);
	}

	private void build(final TouchLayout layout) {
		final TouchSettings d = TouchSettings.defaults(1f, ControlScheme.TOUCH);
		final TouchSettings settings = new TouchSettings(SLOP, d.penSlopPx, d.tapMaxMs, d.longPressMs,
				d.twoFingerWindowMs, d.twoFingerTapMs, d.pinchStartRatio, d.pinchStepRatio, d.buildAimOffsetPx,
				d.ghostTapRadiusPx, d.palmTouchMajorPx, d.penFingerPolicy, d.palmRejection, ControlScheme.TOUCH, 250, 32,
				layout, BOX_MS);
		this.mapper = new DoubleTapMapper(this.recorder, settings, () -> this.target, this.clock::get, false);
		this.recognizer = new GestureRecognizer(settings, this.mapper);
	}

	private void send(final PointerEvent.Tool tool, final PointerEvent.Action action, final float x, final float y,
			final long time) {
		this.clock.set(time);
		this.recognizer.onEvent(new PointerEvent(0, tool, action, x, y, 0, 1, 10, 0, time));
		this.recognizer.update(time);
		this.mapper.update(time);
	}

	private void down(final float x, final float y, final long time) {
		send(PointerEvent.Tool.FINGER, PointerEvent.Action.DOWN, x, y, time);
	}

	private void move(final float x, final float y, final long time) {
		send(PointerEvent.Tool.FINGER, PointerEvent.Action.MOVE, x, y, time);
	}

	private void up(final float x, final float y, final long time) {
		send(PointerEvent.Tool.FINGER, PointerEvent.Action.UP, x, y, time);
	}

	/** A frame without events: the recognizer notices a hold by itself. */
	private void tick(final long time) {
		this.clock.set(time);
		this.recognizer.update(time);
		this.mapper.update(time);
	}

	private void tapAt(final int x, final long time) {
		down(x, 50, time);
		up(x, 50, time + 60);
	}

	@Test
	void aTapOnGroundWithAnArmyIsAPlainMoveThatCanLeaveAFight() {
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aGroundOrderIsGivenAtOnceAndASecondTapIsJustAnotherOne() {
		tapAt(100, 0);
		tapAt(100, 100);
		assertEquals(List.of("smart 100,50", "smart 100,50"), this.recorder.calls);
	}

	@Test
	void aTapOnGroundWithOnlyWorkersIsTheSmartOrder() {
		this.target.roles = WORKERS;
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aMixedSelectionTakesTheSmartOrderOnGround() {
		this.target.roles = ARMY | TapOrders.WORKER;
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aMovableUnitThatCannotAttackJustMoves() {
		this.target.roles = TapOrders.MOVABLE;
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aTapOnAnEnemyAttacksWithTheSmartOrder() {
		this.target.at(100, PointKind.ENEMY);
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aTapOnAnItemIsTheSmartOrder() {
		this.target.at(100, PointKind.ITEM);
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aTapOnAnOwnUnitSelectsIt() {
		this.target.at(100, PointKind.OWN_UNIT);
		tapAt(100, 0);
		assertEquals(List.of("select 100,50"), this.recorder.calls);
	}

	@Test
	void aMineOrATreeIsOrderedOnlyForWorkers() {
		this.target.at(100, PointKind.RESOURCE);
		tapAt(100, 0);
		assertEquals(List.of("select 100,50"), this.recorder.calls);
		this.recorder.calls.clear();
		this.target.roles = ARMY | TapOrders.WORKER;
		tapAt(100, 400);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void anOwnUnitTheSelectionCanActOnIsOrderedButAnAllyOrAShopIsSelected() {
		this.target.at(100, PointKind.OTHER);
		this.target.at(200, PointKind.OTHER);
		this.target.ownOrderTargets.put(100, true);
		tapAt(100, 0);
		tapAt(200, 400);
		assertEquals(List.of("smart 100,50", "select 200,50"), this.recorder.calls);
	}

	@Test
	void withNothingMovableSelectedEveryTapSelects() {
		this.target.roles = 0;
		this.target.at(200, PointKind.ENEMY);
		this.target.at(300, PointKind.INTERFACE);
		tapAt(100, 0);
		tapAt(200, 400);
		tapAt(300, 800);
		assertEquals(List.of("select 100,50", "select 200,50", "select 300,50"), this.recorder.calls);
	}

	@Test
	void theInterfaceIsAlwaysAPlainTap() {
		this.target.at(100, PointKind.INTERFACE);
		tapAt(100, 0);
		assertEquals(List.of("select 100,50"), this.recorder.calls);
	}

	@Test
	void anActiveCommandAPlacedBuildingOrACarriedItemKeepTheirTaps() {
		this.target.activeCommand = true;
		tapAt(100, 0);
		this.target.activeCommand = false;
		this.target.placing = true;
		tapAt(100, 400);
		this.target.placing = false;
		this.target.carrying = true;
		tapAt(100, 800);
		assertEquals(List.of("select 100,50", "select 100,50", "select 100,50"), this.recorder.calls);
	}

	@Test
	void holdingWithoutMovingSelectsAndGivesNoOrder() {
		down(100, 50, 0);
		tick(260);
		move(102, 51, 280);
		tick(320);
		up(102, 51, 500);
		assertEquals(List.of("boxReady", "longPress", "longPressEnd", "clearSelection", "select 102,51"),
				this.recorder.calls);
	}

	@Test
	void aReleaseAfterTheBoxHoldButBeforeALongPressIsAHoldToo() {
		down(100, 50, 0);
		tick(255);
		up(100, 50, 270);
		assertEquals(List.of("boxReady", "select 100,50"), this.recorder.calls);
	}

	@Test
	void aReleaseJustBeforeTheBoxHoldIsStillATap() {
		down(100, 50, 0);
		up(100, 50, 240);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void aHoldOnTheInterfaceSelectsNothing() {
		this.recorder.world = false;
		down(100, 50, 0);
		tick(320);
		up(100, 50, 500);
		assertEquals(List.of("longPress", "longPressEnd"), this.recorder.calls);
	}

	@Test
	void dragMovesTheCameraAndGivesNoOrder() {
		down(100, 50, 0);
		move(115, 50, 100);
		move(140, 50, 140);
		up(140, 50, 160);
		assertEquals(List.of("panStart 115,50", "pan 115,50", "pan 140,50", "panEnd"), this.recorder.calls);
	}

	@Test
	void holdingOnOpenGroundDropsTheSelectionOnlyThere() {
		this.target.at(200, PointKind.OWN_UNIT);
		this.target.at(300, PointKind.RESOURCE);
		this.target.at(400, PointKind.ENEMY);
		for (final int x : new int[] { 200, 300, 400 }) {
			down(x, 50, x * 10);
			tick((x * 10) + 320);
			up(x, 50, (x * 10) + 500);
		}
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.equals("clearSelection")),
				this.recorder.calls.toString());
		this.recorder.calls.clear();
		down(100, 50, 9000);
		tick(9320);
		up(100, 50, 9500);
		assertEquals(List.of("boxReady", "longPress", "longPressEnd", "clearSelection", "select 100,50"),
				this.recorder.calls);
	}

	@Test
	void aHoldThatMovesOrAimsOrTapsKeepsTheSelection() {
		down(100, 50, 0);
		tick(260);
		tick(320);
		move(130, 50, 335);
		up(130, 50, 340);
		down(100, 50, 1000);
		up(100, 50, 1100);
		this.target.activeCommand = true;
		down(100, 50, 2000);
		tick(2320);
		up(100, 50, 2500);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.equals("clearSelection")),
				this.recorder.calls.toString());
	}

	@Test
	void inHeroArenaAHoldOnOpenGroundKeepsTheSelection() {
		build(TouchLayout.HERO_ARENA);
		down(100, 50, 0);
		tick(320);
		up(100, 50, 500);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.equals("clearSelection")),
				this.recorder.calls.toString());
	}

	@Test
	void holdThenDragDrawsASelectionBox() {
		down(100, 50, 0);
		tick(260);
		tick(320);
		move(115, 50, 330);
		move(130, 50, 335);
		up(130, 50, 340);
		assertEquals(List.of("boxReady", "longPress", "boxStart 100,50", "box 115,50", "box 130,50", "boxEnd"),
				this.recorder.calls);
		assertTrue(this.recorder.calls.stream().noneMatch(c -> c.startsWith("smart")),
				this.recorder.calls.toString());
	}

	@Test
	void aPenTapGivesTheOrderLikeAFinger() {
		this.target.roles = ARMY;
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.DOWN, 100, 50, 0);
		send(PointerEvent.Tool.STYLUS, PointerEvent.Action.UP, 100, 50, 60);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void theLayoutCanBeSwitchedInTheMiddleOfAGame() {
		this.mapper.setTouchLayout(TouchLayout.DOUBLE_TAP);
		this.target.at(100, PointKind.ENEMY);
		tapAt(100, 0);
		assertTrue(this.recorder.calls.isEmpty(), "an enemy tap waits for a second tap again: " + this.recorder.calls);
		this.mapper.setTouchLayout(TouchLayout.SMART);
		this.mapper.update(1000);
		this.recorder.calls.clear();
		tapAt(100, 2000);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void theBoxHoldTimeIsAlsoTheTimeAfterWhichATapSelects() {
		this.mapper.setBoxHoldMs(100);
		this.recognizer.setBoxHoldMs(100);
		down(100, 50, 0);
		tick(110);
		up(100, 50, 120);
		assertEquals(List.of("boxReady", "select 100,50"), this.recorder.calls);
	}

	@Test
	void everyKindIsDecidedByTheTableOfTapOrders() {
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.GROUND, false, 0));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.GROUND, false, ARMY));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.GROUND, false, WORKERS));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.ENEMY, false, ARMY));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.OWN_UNIT, true, ARMY));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.INTERFACE, false, ARMY));
	}

	@Test
	void theTouchLayoutIsReadFromTheIniAndTheTipsDescribeIt() {
		assertEquals(TouchLayout.SMART, TouchLayout.parse("smart", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.SMART, TouchLayout.parse("tapOrders", TouchLayout.CLASSIC));
		assertEquals("Smart", TouchLayout.SMART.iniValue);
		final String tip = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.SMART, name -> name);
		assertTrue(tip.contains("options_tip_tap – options_tip_tap_orders_line"), tip);
		assertTrue(tip.contains("options_tip_hold – options_tip_hold_select_line"), tip);
		assertTrue(tip.contains("options_tip_drag_camera_line"), tip);
		assertTrue(!tip.contains("options_tip_order_line"), tip);
		final String classic = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.CLASSIC, name -> name);
		assertTrue(classic.contains("options_tip_order_line") && classic.contains("options_tip_tap_line"), classic);
		assertTrue(classic.contains("options_tip_hold – options_tip_order_line"), classic);
		assertTrue(!classic.contains("options_style_double"), classic);
		final String doubleTap = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.DOUBLE_TAP, name -> name);
		assertTrue(doubleTap.contains("options_style_double – options_tip_order_line"), doubleTap);
	}

	@Test
	void buildingsAloneTakeTheRightClickThatSetsTheirRallyPoint() {
		final int rally = TapOrders.RALLY;
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.GROUND, false, rally));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.ENEMY, false, rally));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.RESOURCE, false, rally));
		assertEquals(TapOrders.Action.SMART, TapOrders.choose(PointKind.ITEM, false, rally));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.OWN_UNIT, false, rally));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.OTHER, false, rally));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.INTERFACE, false, rally));
		assertEquals(TapOrders.Action.SELECT, TapOrders.choose(PointKind.GROUND, false, 0));
	}

	@Test
	void aSelectionWithUnitsAndBuildingsKeepsTheUnitOrders() {
		final int army = TapOrders.MOVABLE | TapOrders.ARMY;
		final int worker = TapOrders.MOVABLE | TapOrders.WORKER;
		for (final PointKind kind : PointKind.values()) {
			assertEquals(TapOrders.choose(kind, false, army), TapOrders.choose(kind, false, army | TapOrders.RALLY));
			assertEquals(TapOrders.choose(kind, true, worker),
					TapOrders.choose(kind, true, worker | TapOrders.RALLY));
		}
		assertEquals(TapOrders.Action.SELECT,
				TapOrders.choose(PointKind.RESOURCE, false, army | TapOrders.RALLY));
	}

	@Test
	void heroArenaIgnoresTheRallyOfSelectedBuildings() {
		for (final PointKind kind : PointKind.values()) {
			assertEquals(TapOrders.chooseArena(kind, false, 0), TapOrders.chooseArena(kind, false, TapOrders.RALLY),
					kind.toString());
		}
	}

	@Test
	void aTapOnGroundWithABuildingSelectedSetsTheRallyPoint() {
		this.target.roles = TapOrders.RALLY;
		tapAt(100, 0);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void inHeroArenaATapOnTheGroundGivesNoOrderAndSelectsNothing() {
		build(TouchLayout.HERO_ARENA);
		tapAt(100, 0);
		this.target.roles = WORKERS;
		tapAt(100, 400);
		this.target.roles = 0;
		tapAt(100, 800);
		assertTrue(this.recorder.calls.isEmpty(), this.recorder.calls.toString());
	}

	@Test
	void inHeroArenaATapOnAnEnemyOrAnItemIsTheSmartOrder() {
		build(TouchLayout.HERO_ARENA);
		this.target.at(100, PointKind.ENEMY);
		this.target.at(200, PointKind.ITEM);
		tapAt(100, 0);
		tapAt(200, 400);
		assertEquals(List.of("smart 100,50", "smart 200,50"), this.recorder.calls);
	}

	@Test
	void inHeroArenaATargetTapWithNothingOfThePlayersSelectedSelectsTheHeroFirst() {
		build(TouchLayout.HERO_ARENA);
		this.target.roles = 0;
		this.target.at(100, PointKind.ENEMY);
		tapAt(100, 0);
		assertEquals(List.of("selectHero", "smart 100,50"), this.recorder.calls);
	}

	@Test
	void inHeroArenaWithoutALivingHeroATargetTapOnlySelects() {
		build(TouchLayout.HERO_ARENA);
		this.target.roles = 0;
		this.target.hero = false;
		this.target.at(100, PointKind.ENEMY);
		tapAt(100, 0);
		assertEquals(List.of("select 100,50"), this.recorder.calls);
	}

	@Test
	void inHeroArenaOwnUnitsAlliesShopsAndTreesAreSelected() {
		build(TouchLayout.HERO_ARENA);
		this.target.at(100, PointKind.OWN_UNIT);
		this.target.at(200, PointKind.OTHER);
		this.target.at(300, PointKind.RESOURCE);
		this.target.at(400, PointKind.INTERFACE);
		tapAt(100, 0);
		tapAt(200, 400);
		tapAt(300, 800);
		tapAt(400, 1200);
		assertEquals(List.of("select 100,50", "select 200,50", "select 300,50", "select 400,50"),
				this.recorder.calls);
	}

	@Test
	void inHeroArenaAnAimedAbilityOrAnItemInUseStillTakesATapOnTheGround() {
		build(TouchLayout.HERO_ARENA);
		this.target.activeCommand = true;
		tapAt(100, 0);
		this.target.activeCommand = false;
		this.target.carrying = true;
		tapAt(100, 400);
		assertEquals(List.of("select 100,50", "select 100,50"), this.recorder.calls);
	}

	@Test
	void inHeroArenaADragStillMovesTheCamera() {
		build(TouchLayout.HERO_ARENA);
		down(100, 50, 0);
		move(115, 50, 100);
		up(115, 50, 160);
		assertEquals(List.of("panStart 115,50", "pan 115,50", "panEnd"), this.recorder.calls);
	}

	@Test
	void switchingFromHeroArenaToSmartBringsBackTheGroundOrder() {
		build(TouchLayout.HERO_ARENA);
		tapAt(100, 0);
		this.mapper.setTouchLayout(TouchLayout.SMART);
		tapAt(100, 400);
		assertEquals(List.of("smart 100,50"), this.recorder.calls);
	}

	@Test
	void theHeroArenaTableLeavesOnlyTheGroundAndTheHerosTargetsChanged() {
		for (final PointKind kind : PointKind.values()) {
			for (final int roles : new int[] { 0, ARMY, WORKERS, TapOrders.MOVABLE }) {
				final TapOrders.Action arena = TapOrders.chooseArena(kind, false, roles);
				if (kind == PointKind.GROUND) {
					assertEquals(TapOrders.Action.NONE, arena);
				}
				else if ((kind == PointKind.ENEMY) || (kind == PointKind.ITEM)) {
					assertEquals(roles == 0 ? TapOrders.Action.HERO_SMART : TapOrders.Action.SMART, arena);
				}
				else {
					assertEquals(TapOrders.choose(kind, false, roles), arena, kind + " " + roles);
				}
			}
		}
	}

	@Test
	void theHeroArenaTipSaysTheGroundTakesNoOrder() {
		final String tip = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.HERO_ARENA, name -> name);
		assertTrue(tip.contains("options_tip_tap – options_tip_tap_arena_line"), tip);
	}
}
