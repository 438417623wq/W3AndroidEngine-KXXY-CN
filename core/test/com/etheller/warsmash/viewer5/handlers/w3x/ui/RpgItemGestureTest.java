package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.GameDataConstants;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;

class RpgItemGestureTest {
	private static final long DOWN_AT = 1_000_000_000L;
	private static final long HOLD_NANOS = 350_000_000L;
	private static final int POINTER = 7;
	private static final float SLOT_X = 130f;
	private static final float SLOT_Y = 130f;
	private static final float NEXT_SLOT_X = 230f;

	@Test
	void carryDecisionIncludesExactHoldBoundaryAndImmediateDragOutside() {
		assertFalse(MeleeUIRpg.shouldCarryItem(0L, false));
		assertFalse(MeleeUIRpg.shouldCarryItem(HOLD_NANOS - 1L, false));
		assertTrue(MeleeUIRpg.shouldCarryItem(HOLD_NANOS, false));
		assertTrue(MeleeUIRpg.shouldCarryItem(HOLD_NANOS + 1L, false));
		assertTrue(MeleeUIRpg.shouldCarryItem(0L, true));
		assertTrue(MeleeUIRpg.shouldCarryItem(100_000_000L, true));
	}

	@Test
	void shortPressInsideSlotRemainsItemUse() {
		final Fixture fixture = new Fixture();
		fixture.updateCarry(100_000_000L, SLOT_X + 15f, SLOT_Y);
		assertFalse(fixture.carrying(), "Movement inside the original slot must not start carrying");
		assertTrue((Boolean) TestObjects.get(fixture.rpg, "aimWorldValid"));
		assertSame(fixture.aimTarget, TestObjects.get(fixture.rpg, "aimLockedEnemy"));
	}

	@Test
	void stationaryHoldEntersCarryAt350MillisecondsWithoutIntermediateFrames() {
		final Fixture beforeBoundary = new Fixture();
		beforeBoundary.updateCarry(HOLD_NANOS - 1L, SLOT_X, SLOT_Y);
		assertFalse(beforeBoundary.carrying());

		final Fixture atBoundary = new Fixture();
		atBoundary.updateCarry(HOLD_NANOS, SLOT_X, SLOT_Y);
		assertTrue(atBoundary.carrying());
		atBoundary.assertAimCleared();
	}

	@Test
	void fastDragOutsideSlotEntersCarryAndDoesNotRevertWhenReturningInside() {
		final Fixture fixture = new Fixture();
		fixture.updateCarry(100_000_000L, NEXT_SLOT_X, SLOT_Y);
		assertTrue(fixture.carrying(), "Dragging out before 350 ms must already carry the item");
		fixture.assertAimCleared();
		fixture.updateCarry(150_000_000L, SLOT_X, SLOT_Y);
		assertTrue(fixture.carrying(), "Returning to the original slot must not turn a carry into item use");
	}

	@Test
	void smallJitterAcrossSlotEdgeDoesNotStartCarry() {
		final Fixture fixture = new Fixture();
		TestObjects.set(fixture.rpg, "actionDownX", 159f);
		fixture.updateCarry(100_000_000L, 164f, SLOT_Y);
		assertFalse(fixture.carrying(), "Five pixels outside the edge remain within the 720-unit drag slop");
		fixture.updateCarry(110_000_000L, 171f, SLOT_Y);
		assertTrue(fixture.carrying(), "A deliberate drag beyond the edge starts carrying");
	}

	@Test
	void pointerUpMovesItemToAnotherSlotWithoutAnyUpdateOrMoveEvent() throws ReflectiveOperationException {
		final Fixture fixture = new Fixture();
		withActiveRpgInput(() -> {
			assertTrue(fixture.rpg.isActive());
			// Exact sub-350 ms behavior is covered above with a fixed clock. Here the regression is
			// that pointerUp itself recognizes the changed coordinates, with no intermediate callback.
			TestObjects.set(fixture.rpg, "actionDownAt", System.nanoTime());
			assertTrue(fixture.release(NEXT_SLOT_X, SLOT_Y, false));
		});
		assertEquals(Collections.singletonList("issueTargetOrder"), fixture.orderMethods);
		assertArrayEquals(new Object[] { 101, 102, OrderIds.itemDragFirst(false) + 1, 103, false },
				fixture.orderArguments.get(0));
		assertEquals(0, fixture.itemButton.clicks, "A fast drag must not use the item");
		fixture.assertGestureCleared();
	}

	@Test
	void pointerUpRecognizesStationaryLongHoldWithoutAnyUpdateOrMoveEvent() throws ReflectiveOperationException {
		final Fixture fixture = new Fixture();
		withActiveRpgInput(() -> {
			assertTrue(fixture.rpg.isActive());
			TestObjects.set(fixture.rpg, "actionDownAt", System.nanoTime() - HOLD_NANOS);
			assertTrue(fixture.release(SLOT_X, SLOT_Y, false));
		});
		assertEquals(0, fixture.itemButton.clicks, "Releasing a long hold in its own slot must not use the item");
		assertTrue(fixture.orderMethods.isEmpty(), "Carrying back to its own slot needs no move or drop order");
		fixture.assertGestureCleared();
	}

	@Test
	void cancelledPointerDiscardsCarryWithoutIssuingAnOrderOrUsingItem() throws ReflectiveOperationException {
		final Fixture fixture = new Fixture();
		withActiveRpgInput(() -> {
			assertTrue(fixture.rpg.isActive());
			TestObjects.set(fixture.rpg, "actionDownAt", System.nanoTime() - HOLD_NANOS);
			assertTrue(fixture.release(NEXT_SLOT_X, SLOT_Y, true));
			fixture.assertGestureCleared();
			assertFalse(fixture.release(NEXT_SLOT_X, SLOT_Y, false), "A late UP cannot revive the cancelled drag");
		});
		assertTrue(fixture.orderMethods.isEmpty(), "CANCEL must not move, give or drop the item");
		assertEquals(0, fixture.itemButton.clicks);
		assertSame(fixture.item, fixture.inventory.getItemInSlot(0));
	}

	@Test
	void releaseOverCancelCircleDoesNotMoveItemEvenWithoutADragFrame() throws ReflectiveOperationException {
		final Fixture fixture = new Fixture();
		final Object cancelCircle = TestObjects.get(fixture.rpg, "cancelCircle");
		TestObjects.call(cancelCircle, "set", new Class<?>[] { float.class, float.class, float.class },
				NEXT_SLOT_X, SLOT_Y, 20f);
		withActiveRpgInput(() -> {
			assertTrue(fixture.rpg.isActive());
			TestObjects.set(fixture.rpg, "actionDownAt", System.nanoTime());
			assertFalse((Boolean) TestObjects.get(fixture.rpg, "actionDragged"));
			assertTrue(fixture.release(NEXT_SLOT_X, SLOT_Y, false));
		});
		assertTrue(fixture.orderMethods.isEmpty(), "The cancel circle must win over the otherwise valid move target");
		assertEquals(0, fixture.itemButton.clicks);
		assertSame(fixture.item, fixture.inventory.getItemInSlot(0));
		fixture.assertGestureCleared();
	}

	@Test
	void yieldedJoystickCannotOverwriteItemOrderUntilPointersAreCancelled() throws ReflectiveOperationException {
		final Fixture fixture = new Fixture();
		final CUnit hero = fixture.rpg.localHero();
		final List<CAbility> abilities = new ArrayList<>(hero.getAbilities());
		abilities.add(new CAbilityMove(104));
		TestObjects.set(hero, "abilities", abilities);
		TestObjects.set(hero, "orders", TestObjects.allocate(CUnit.class.getDeclaredField("orders").getType()));
		final int joystickPointer = POINTER + 1;
		TestObjects.set(fixture.rpg, "joystickPointer", joystickPointer);
		TestObjects.set(fixture.rpg, "joyNormX", 1f);
		TestObjects.set(fixture.rpg, "joyNormY", 0f);

		TestObjects.call(fixture.rpg, "yieldJoystickToItemOrder", new Class<?>[] { CUnit.class }, hero);
		assertTrue((Boolean) TestObjects.get(fixture.rpg, "joystickYieldedToItemOrder"));
		TestObjects.call(fixture.rpg, "updateJoystickMovement", new Class<?>[] { CUnit.class, long.class },
				hero, DOWN_AT);
		assertTrue(fixture.orderMethods.isEmpty(), "A held joystick must not replace the item order with move");
		assertTrue(fixture.rpg.pointerUp(joystickPointer, 0f, 0f, false));
		assertTrue(fixture.orderMethods.isEmpty(), "Releasing that joystick must not replace the item order with stop");
		assertTrue((Boolean) TestObjects.get(fixture.rpg, "joystickYieldedToItemOrder"));

		TestObjects.call(fixture.rpg, "cancelAllPointers", new Class<?>[0]);
		assertFalse((Boolean) TestObjects.get(fixture.rpg, "joystickYieldedToItemOrder"));
		assertEquals(Integer.MIN_VALUE, TestObjects.get(fixture.rpg, "joystickPointer"));

		// Positive control: the same hero can issue both move and stop after the protection is reset.
		TestObjects.set(fixture.rpg, "joystickPointer", joystickPointer);
		TestObjects.set(fixture.rpg, "joyNormX", 1f);
		TestObjects.call(fixture.rpg, "updateJoystickMovement", new Class<?>[] { CUnit.class, long.class },
				hero, DOWN_AT);
		assertEquals(Collections.singletonList("issuePointOrder"), fixture.orderMethods);
		assertArrayEquals(new Object[] { 101, 104, OrderIds.move, 520f, 0f, false },
				fixture.orderArguments.get(0));
		assertTrue(fixture.rpg.pointerUp(joystickPointer, 0f, 0f, false));
		assertEquals(2, fixture.orderMethods.size());
		assertEquals("issueImmediateOrder", fixture.orderMethods.get(1));
		assertArrayEquals(new Object[] { 101, 0, OrderIds.stop, false }, fixture.orderArguments.get(1));
	}

	private static void withActiveRpgInput(final Runnable action) throws ReflectiveOperationException {
		// Only the installed scheme is needed; avoid changing VirtualCursor globals via install().
		final Field installed = TouchInputRouter.class.getDeclaredField("installed");
		installed.setAccessible(true);
		final Object previous = installed.get(null);
		try {
			installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.RPG), () -> 0L, false));
			action.run();
		}
		finally {
			installed.set(null, previous);
		}
	}

	private static final class RecordingItemButton extends CommandCardIcon {
		int clicks;

		RecordingItemButton() {
			super("item", null, null);
		}

		@Override
		public void onClick(final int button) {
			this.clicks++;
		}
	}

	private static final class Fixture {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		final MeleeUIRpg rpg = new MeleeUIRpg(this.ui);
		final CItem item = TestObjects.allocate(CItem.class);
		final CUnit aimTarget = TestObjects.allocate(CUnit.class);
		final CAbilityInventory inventory = new CAbilityInventory(102, War3ID.fromString("AInv"),
				War3ID.fromString("AInv"), true, true, true, false, 6, Collections.emptyList());
		final RecordingItemButton itemButton = new RecordingItemButton();
		final List<String> orderMethods = new ArrayList<>();
		final List<Object[]> orderArguments = new ArrayList<>();

		Fixture() {
			final CUnit hero = TestObjects.allocate(CUnit.class);
			TestObjects.set(hero, "handleId", 101);
			TestObjects.set(hero, "life", 100f);
			TestObjects.set(hero, "abilities", Collections.<CAbility>singletonList(this.inventory));
			TestObjects.set(this.item, "handleId", 103);
			((CItem[]) TestObjects.get(this.inventory, "itemsHeld"))[0] = this.item;
			final CPlayer player = TestObjects.allocate(CPlayer.class);
			TestObjects.set(player, "heroes", Collections.singletonList(hero));
			TestObjects.set(this.ui, "localPlayer", player);
			TestObjects.set(this.ui, "scriptDialogs", Collections.emptyList());
			this.ui.userControlEnabled = true;
			this.ui.userUIEnabled = true;
			TestObjects.set(this.ui, "commands", new MeleeUICommands(this.ui));

			final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
			TestObjects.set(viewer, "gameData", TestObjects.allocate(GameDataConstants.class));
			TestObjects.set(viewer, "unitToRenderPeer", new HashMap<>());
			TestObjects.set(this.ui, "war3MapViewer", viewer);
			TestObjects.set(this.itemButton, "orderId", 900001);
			TestObjects.set(this.ui, "inventoryWidth", 2);
			final CommandCardIcon[][] icons = new CommandCardIcon[MeleeUI.INVENTORY_HEIGHT][2];
			icons[0][0] = this.itemButton;
			TestObjects.set(this.ui, "inventoryIcons", icons);
			TestObjects.set(this.ui, "unitOrderListener", Proxy.newProxyInstance(
					CPlayerUnitOrderListener.class.getClassLoader(), new Class<?>[] { CPlayerUnitOrderListener.class },
					(proxy, method, args) -> {
						this.orderMethods.add(method.getName());
						this.orderArguments.add(args);
						return null;
					}));

			TestObjects.set(this.rpg, "unit", 720f);
			TestObjects.set(this.rpg, "layoutHeight", 720);
			final Object[] slots = (Object[]) TestObjects.get(this.rpg, "itemSlotRects");
			for (int i = 0; i < slots.length; i++) {
				TestObjects.call(slots[i], "set", new Class<?>[] { float.class, float.class, float.class, float.class },
						100f + ((i % 2) * 100f), 100f + ((i / 2) * 100f), 60f, 60f);
			}
			final Enum<?> currentKind = (Enum<?>) TestObjects.get(this.rpg, "actionKind");
			Object itemKind = null;
			for (final Object kind : currentKind.getDeclaringClass().getEnumConstants()) {
				if (((Enum<?>) kind).name().equals("ITEM")) {
					itemKind = kind;
					break;
				}
			}
			TestObjects.call(this.rpg, "beginAction",
					new Class<?>[] { int.class, currentKind.getDeclaringClass(), int.class, float.class, float.class },
					POINTER, itemKind, 0, SLOT_X, SLOT_Y);
			TestObjects.set(this.rpg, "actionDownAt", DOWN_AT);
			TestObjects.set(this.rpg, "aimWorldValid", true);
			TestObjects.set(this.rpg, "aimLockedEnemy", this.aimTarget);
		}

		void updateCarry(final long heldNanos, final float x, final float y) {
			TestObjects.call(this.rpg, "updateItemCarryMode", new Class<?>[] { long.class, float.class, float.class },
					DOWN_AT + heldNanos, x, y);
		}

		boolean carrying() {
			return (Boolean) TestObjects.get(this.rpg, "actionCarryingItem");
		}

		boolean release(final float x, final float y, final boolean cancel) {
			return this.rpg.pointerUp(POINTER, x, 720f - y, cancel);
		}

		void assertAimCleared() {
			assertFalse((Boolean) TestObjects.get(this.rpg, "aimWorldValid"));
			assertNull(TestObjects.get(this.rpg, "aimLockedEnemy"));
		}

		void assertGestureCleared() {
			assertEquals(Integer.MIN_VALUE, TestObjects.get(this.rpg, "actionPointer"));
			assertEquals("NONE", ((Enum<?>) TestObjects.get(this.rpg, "actionKind")).name());
			assertEquals(-1, TestObjects.get(this.rpg, "actionIndex"));
			assertFalse((Boolean) TestObjects.get(this.rpg, "actionDragged"));
			assertFalse(carrying());
			assertAimCleared();
		}
	}
}
