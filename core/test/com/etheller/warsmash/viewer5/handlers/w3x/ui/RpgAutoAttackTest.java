package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.input.touch.*;
import com.etheller.warsmash.testing.*;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.ReplayPlayback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.*;

class RpgAutoAttackTest {
	private Field installed;
	private Object previousRouter;
	private boolean previousAuto;
	private boolean previousChase;

	@BeforeEach void enterRpg() throws Exception {
		this.installed = TouchInputRouter.class.getDeclaredField("installed");
		this.installed.setAccessible(true);
		this.previousRouter = this.installed.get(null);
		this.installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.RPG), () -> 0L, false));
		this.previousAuto = RtsOverlayState.get().rpgAutoAttack();
		RtsOverlayState.get().setRpgAutoAttack(true);
		this.previousChase = RtsOverlayState.get().rpgAutoChase();
		RtsOverlayState.get().setRpgAutoChase(true);
	}

	@AfterEach void restoreSettings() throws Exception {
		this.installed.set(null, this.previousRouter);
		RtsOverlayState.get().setRpgAutoAttack(this.previousAuto);
		RtsOverlayState.get().setRpgAutoChase(this.previousChase);
	}

	@Test void idleHeroLandsThreeHitsWithoutHoldingTheButton() {
		for (int range : new int[] {128, 600}) {
			final var f = new Fixture();
			f.sim.weapon.setRange(range);
			f.sim.enemy.px = range - 10;
			for (int i = 0; i < 3; i++) {
				f.auto();
				assertEquals(i + 1, f.orders.size());
				assertEquals(OrderIds.rpgautoattack, f.orders.get(i)[2]);
				f.executeLastSwing();
				f.sim.seconds(1.1f);
				f.track();
			}
			assertEquals(3, f.sim.weapon.launches);
			assertEquals(0, f.sim.swingSounds);
			assertEquals(0, f.sim.unit.autoAcquires);
		}
	}

	@Test void noTargetOrOutOfRangeNeverConsumesASwingOrChases() {
		final var f = new Fixture();
		f.sim.enemy.px = 1000;
		f.auto();
		f.sim.seconds(1f);
		f.auto();
		assertTrue(f.orders.isEmpty());
		assertEquals(0, f.sim.animations);
		assertEquals(0, f.sim.unit.getCooldownEndTime());
	}

	@Test void currentTargetStaysUntilInvalidThenReacquires() {
		final var f = new Fixture();
		f.auto();
		f.executeLastSwing();
		f.sim.seconds(1.1f);
		f.track();
		final var nearer = RpgAttackFixture.makeUnit(111, 1);
		nearer.px = 20;
		f.sim.units.add(nearer);
		f.auto();
		assertEquals(102, f.orders.get(1)[3]);
		f.executeLastSwing();
		f.sim.seconds(1.1f);
		f.track();
		f.sim.enemy.hidden = true;
		f.auto();
		assertEquals(111, f.orders.get(2)[3]);
	}

	@Test void joystickCancelsAutomaticWindupAndDoesNotRestartWhileHeld() {
		final var f = new Fixture();
		f.auto();
		f.executeLastSwing();
		f.sim.step();
		assertTrue(f.sim.attack.isBeforeDamagePoint());
		f.move();
		assertEquals(OrderIds.move, f.orders.get(1)[2]);
		f.sim.attack.end(f.sim.game, true);
		f.sim.unit.current = f.sim.unit.idle;
		f.auto();
		assertEquals(2, f.orders.size());
		f.sim.seconds(0.3f);
		assertEquals(0, f.sim.weapon.launches);
	}

	@Test void manualSwingProtectsWindupButMoveResumesImmediatelyAfterDamage() {
		final var f = new Fixture();
		f.swing(0, false, 0, 0);
		f.executeLastSwing();
		f.sim.step();
		f.move();
		assertEquals(1, f.orders.size());
		f.sim.seconds(0.25f);
		f.track();
		f.move();
		assertEquals(1, f.sim.weapon.launches);
		assertEquals(OrderIds.move, f.orders.get(1)[2]);
	}

	@Test void releasingStickRestoresOnlyRpgAutomaticAttacks() {
		final var f = new Fixture();
		f.move();
		f.sim.unit.current = new CBehaviorMove(f.sim.unit);
		f.rpg.pointerUp(9, 0, 0, false);
		assertEquals(OrderIds.rpgstop, f.orders.get(1)[2]);
		f.sim.unit.current = f.sim.ability.beginNoTarget(f.sim.game, f.sim.unit, 0, OrderIds.rpgstop, false);
		f.auto();
		assertEquals(OrderIds.rpgautoattack, f.orders.get(2)[2]);
	}

	@Test void switchOffKeepsManualTapAndLongPressAvailable() {
		final var f = new Fixture();
		RtsOverlayState.get().setRpgAutoAttack(false);
		f.auto();
		assertTrue(f.orders.isEmpty());
		f.begin();
		f.held(200_000_000L);
		assertEquals(OrderIds.rpgattack, f.orders.get(0)[2]);
		f.executeLastSwing();
		f.sim.seconds(1.1f);
		f.track();
		f.held(1_400_000_000L);
		assertEquals(2, f.orders.size());
	}

	@Test void specialButtonFilterPersistsForAutomaticFollowup() {
		final var f = new Fixture();
		f.sim.enemy.hero = true;
		TestObjects.set(f.rpg, "autoAttackKind", 1);
		f.auto();
		assertTrue(f.orders.isEmpty());
		f.sim.enemy.hero = false;
		f.sim.seconds(0.2f);
		f.auto();
		assertEquals(OrderIds.rpgautoattack, f.orders.get(0)[2]);
	}

	@Test void shopAimingSpellQueuedOrdersAndDisabledControlPauseAutomaticCombat() {
		for (int blocked = 0; blocked < 10; blocked++) {
			final var f = new Fixture();
			switch (blocked) {
			case 0: TestObjects.set(TestObjects.get(f.rpg, "shop"), "open", true); break;
			case 1: f.action("SKILL"); break;
			case 2: f.action("ITEM"); break;
			case 3: f.sim.unit.current = new CBehaviorStop(f.sim.unit) {
				@Override public CBehaviorCategory getBehaviorCategory() { return CBehaviorCategory.SPELL; }
			}; break;
			case 4: f.sim.unit.queue.add(new COrderNoTarget(0, 0, OrderIds.stop, false)); break;
			case 5: f.ui.userControlEnabled = false; break;
			case 6: f.sim.unit.current = new CBehaviorMove(f.sim.unit); break;
			case 7: f.sim.unit.stunned = true; break;
			case 8: TestObjects.set(f.ui.war3MapViewer, "pauseSources", EnumSet.of(War3MapViewer.PauseSource.MENU)); break;
			case 9: TestObjects.set(f.ui.war3MapViewer, "replaySession", TestObjects.allocate(ReplayPlayback.class)); break;
			}
			f.auto();
			assertTrue(f.orders.isEmpty(), "Blocked state " + blocked);
		}
	}

	@Test void stopPausesUntilNewAttackOrMovementInput() {
		final var f = new Fixture();
		TestObjects.call(f.rpg, "issueImmediateUnitOrder", new Class<?>[] {int.class}, OrderIds.stop);
		assertEquals(OrderIds.rpgstop, f.orders.get(0)[2]);
		f.auto();
		assertEquals(1, f.orders.size());
		f.move();
		f.rpg.pointerUp(9, 0, 0, false);
		f.auto();
		assertEquals(OrderIds.rpgautoattack, f.orders.get(f.orders.size() - 1)[2]);
	}

	@Test void dragLockCanApproachButMovementAndNewGesturesCancelIt() {
		final var f = new Fixture();
		f.sim.unit.movable = true;
		f.sim.enemy.px = 240;
		TestObjects.call(f.rpg, "finishAttackAction", new Class<?>[] {float.class, float.class, boolean.class,
				boolean.class, float.class, float.class, CUnit.class}, 100f, 100f, true, true, 240f, 0f, f.sim.enemy);
		assertEquals(OrderIds.rpgapproach, f.orders.get(0)[2]);
		f.move();
		assertEquals(OrderIds.rpgstand, f.orders.get(1)[2]);
		assertEquals(OrderIds.move, f.orders.get(2)[2]);
		assertNull(TestObjects.get(f.rpg, "approachOwner"));
	}

	@Test void nativeAutoChaseIsStoppedEvenWhileWeaponIsCoolingDown() {
		final var f = new Fixture();
		f.sim.unit.current = new CBehaviorAttack(f.sim.unit);
		f.sim.unit.setCooldownEndTime(100);
		f.auto();
		assertEquals(OrderIds.rpgstand, f.orders.get(0)[2]);
		assertEquals(1, f.orders.size());
	}

	@Test void learningGestureAndOtherModesNeverIssuePassiveAttacks() throws Exception {
		final var f = new Fixture();
		TestObjects.set(f.rpg, "learningPointer", 5);
		f.auto();
		assertTrue(f.orders.isEmpty());
		TestObjects.set(f.rpg, "learningPointer", Integer.MIN_VALUE);
		this.installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.AUTO_LR), () -> 0L, false));
		f.auto();
		assertTrue(f.orders.isEmpty());
	}

	@Test void targetIsReplacedDuringCooldownAndManualLockCanReturn() {
		for (int range : new int[] {128, 600}) {
			final var f = new Fixture();
			f.sim.weapon.setRange(range);
			final var other = RpgAttackFixture.makeUnit(111, 1);
			other.px = 60;
			f.sim.units.add(other);
			TestObjects.set(f.sim.game, "handleIdToUnit", Map.of(101, f.sim.unit, 102, f.sim.enemy, 111, other));
			TestObjects.set(f.rpg, "manualLockedEnemy", f.sim.enemy);
			f.auto(); f.executeLastSwing(); f.sim.seconds(0.25f); f.track();
			assertEquals(1, f.sim.weapon.launches);
			final int cooldown = f.sim.unit.getCooldownEndTime();
			f.sim.enemy.px = range + 100;
			f.auto();
			assertSame(other, TestObjects.get(f.rpg, "autoAttackTarget"));
			assertEquals(1, f.orders.size(), "Retargeting must not bypass cooldown");
			f.sim.unit.current = f.sim.attack.update(f.sim.game);
			assertInstanceOf(CBehaviorRpgIdle.class, f.sim.unit.current);
			assertEquals(cooldown, f.sim.unit.getCooldownEndTime());
			f.sim.seconds(1f); f.track(); f.auto();
			assertEquals(111, f.orders.get(1)[3]);
			f.executeLastSwing(); f.sim.seconds(1.1f); f.track();
			f.sim.enemy.px = 80; f.auto();
			assertEquals(102, f.orders.get(2)[3]);
			assertSame(f.sim.enemy, TestObjects.get(f.rpg, "manualLockedEnemy"));
		}
	}

	@Test void lostTargetDuringWindupImmediatelyReacquiresWithoutWallClockTimeout() {
		final var f = new Fixture();
		f.auto(); f.executeLastSwing(); f.sim.step();
		f.sim.enemy.px = 1000;
		f.sim.unit.current = f.sim.attack.update(f.sim.game);
		assertInstanceOf(CBehaviorRpgIdle.class, f.sim.unit.current);
		f.trackNow(); f.auto();
		assertFalse((Boolean) TestObjects.get(f.rpg, "attackPending"));
		assertEquals(0, f.sim.weapon.launches);
		assertEquals(1, f.orders.size());
		f.sim.enemy.px = 80;
		f.sim.seconds(0.15f); f.auto();
		assertEquals(2, f.orders.size());
		f.executeLastSwing(); f.sim.seconds(0.3f);
		assertEquals(1, f.sim.weapon.launches);
	}

	@Test void rejectedDelayedOrderAcknowledgesAndRestartsAgainstNewEnemy() {
		final var f = new Fixture();
		f.auto();
		f.sim.enemy.px = 1000;
		TestObjects.set(f.sim.game, "commandEvents", new com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CCommandEvents());
		final var delayed = new com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListenerDelaying(
				new com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderExecutor(f.sim.game, 0));
		delayed.issueTargetOrder(101, 103, OrderIds.rpgautoattack, 102, false);
		delayed.publishDelayedActions();
		f.trackNow();
		assertFalse((Boolean) TestObjects.get(f.rpg, "attackPending"));
		final var other = RpgAttackFixture.makeUnit(111, 1); other.px = 50; f.sim.units.add(other);
		f.sim.seconds(0.15f); f.auto();
		assertEquals(111, f.orders.get(1)[3]);
	}

	@Test void repeatedExitAndReentryUsesRealSimulationUpdatesWithoutTimeSkipping() {
		for (int range : new int[] {128, 600}) {
			final var f = new Fixture();
			f.sim.weapon.setRange(range);
			for (int cycle = 0; cycle < 4; cycle++) {
				f.sim.enemy.px = 80;
				final int before = f.sim.weapon.launches;
				for (int tick = 0; tick < 40; tick++) f.frame();
				assertTrue(f.sim.weapon.launches > before, "Must resume on cycle " + cycle);
				f.sim.enemy.px = range + 200;
				final int departed = f.sim.weapon.launches;
				for (int tick = 0; tick < 40; tick++) f.frame();
				assertEquals(departed, f.sim.weapon.launches);
				assertNull(TestObjects.get(f.rpg, "autoAttackTarget"));
				assertFalse((Boolean) TestObjects.get(f.rpg, "attackPending"));
			}
			assertEquals(0, f.sim.unit.autoAcquires);
			assertEquals(0, f.sim.swingSounds);
			assertEquals(0f, f.sim.unit.getX());
		}
	}

	@Test void pendingOrdersAndCooldownPreventDuplicateAutoSwings() {
		final var f = new Fixture();
		f.auto();
		f.auto();
		assertEquals(1, f.orders.size());
		f.executeLastSwing();
		f.sim.seconds(0.4f);
		f.track();
		f.auto();
		assertEquals(1, f.orders.size());
	}

	@Test void enemyOutsideReachIsWalkedIntoInsteadOfIgnored() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 300;
		f.auto();
		assertEquals(1, f.orders.size());
		assertEquals(OrderIds.rpgchase, f.orders.get(0)[2]);
		assertEquals(102, f.orders.get(0)[3]);
		assertEquals(0, f.sim.animations);
	}

	@Test void chaseOrderStartsTheWalkInsteadOfIdling() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 800;
		f.auto();
		assertEquals(OrderIds.rpgchase, f.orders.get(0)[2]);
		f.executeLastOrder();
		final var walk = assertInstanceOf(CBehaviorMove.class, f.sim.unit.current);
		assertInstanceOf(CBehaviorRpgApproach.class, walk.getRangedBehavior());
	}

	@Test void walkingTowardsTheEnemyIsNotOrderedTwice() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 300;
		f.auto();
		f.sim.unit.current = CBehaviorRpgApproach.startPursuit(f.sim.game, f.sim.unit, f.sim.enemy);
		f.auto();
		assertEquals(1, f.orders.size());
	}

	@Test void chaseStopsOnceTheLeashIsSpent() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 300;
		f.auto();
		assertEquals(1, f.orders.size());
		f.sim.unit.current = f.sim.unit.idle;
		TestObjects.set(f.rpg, "approachPending", false);
		f.sim.unit.px = 900;
		f.auto();
		assertEquals(1, f.orders.size());
		f.sim.seconds(1f);
		f.auto();
		assertEquals(1, f.orders.size());
		assertEquals(OrderIds.rpgchase, f.orders.get(0)[2], "Only the first walk was ordered");
	}

	@Test void enemiesBeyondTheChaseRadiusAreLeftAlone() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 1400;
		f.auto();
		assertTrue(f.orders.isEmpty());
	}

	@Test void switchingChaseOffKeepsAnOutOfRangeEnemyIgnored() {
		final var f = new Fixture();
		f.walkable();
		RtsOverlayState.get().setRpgAutoChase(false);
		f.sim.enemy.px = 300;
		f.auto();
		assertTrue(f.orders.isEmpty());
	}

	@Test void inReachEnemyStillSwingsWithoutWalking() {
		final var f = new Fixture();
		f.walkable();
		f.sim.enemy.px = 60;
		f.auto();
		assertEquals(OrderIds.rpgautoattack, f.orders.get(0)[2]);
	}

	static final class Fixture extends RpgAttackInputTest.Fixture {
		Fixture() {
			this.sim.unit.hero = true;
			this.sim.units.add(this.sim.enemy);
			this.sim.unit.abilitiesForTest = List.of(this.sim.ability, new CAbilityMove(104));
			TestObjects.set(this.ui.war3MapViewer, "pauseSources", EnumSet.noneOf(War3MapViewer.PauseSource.class));
			TestObjects.set(this.ui.war3MapViewer, "scriptDialogPause", (BooleanSupplier) () -> false);
			TestObjects.set(this.ui.war3MapViewer, "unitToRenderPeer", new HashMap<>());
			TestObjects.set(this.sim.game, "handleIdToUnit", Map.of(101, this.sim.unit, 102, this.sim.enemy));
			TestObjects.set(this.sim.game, "handleIdToAbility", Map.of(103, this.sim.ability));
		}
		void frame() {
			trackNow();
			final int before = this.orders.size();
			auto();
			if (this.orders.size() > before && this.orders.get(this.orders.size() - 1)[2].equals(OrderIds.rpgautoattack)) executeLastSwing();
			if (this.sim.unit.current instanceof CBehaviorAttack) {
				this.sim.unit.current = this.sim.attack.update(this.sim.game);
			}
			this.sim.step();
		}
		void auto() { TestObjects.call(this.rpg, "updateAutoAttack", new Class<?>[] {CUnit.class}, this.sim.unit); }
		/** Gives the hero legs and a move behavior, which the chase needs and a standing fixture does not. */
		void walkable() {
			this.sim.unit.movable = true;
			this.sim.unit.setMoveBehavior(new CBehaviorMove(this.sim.unit));
		}
		void trackNow() { TestObjects.call(this.rpg, "trackPendingOrders", new Class<?>[] {CUnit.class, long.class}, this.sim.unit, System.nanoTime()); }
		void track() { TestObjects.call(this.rpg, "trackPendingOrders", new Class<?>[] {CUnit.class, long.class}, this.sim.unit, System.nanoTime() + 1_000_000_000L); }
		void executeLastSwing() {
			executeLastOrder();
		}
		void executeLastOrder() {
			final Object[] sent = this.orders.get(this.orders.size() - 1);
			final var order = new COrderTargetWidget(0, 103, (Integer) sent[2], (Integer) sent[3], false);
			assertTrue(order.isValid(this.sim.game, this.sim.unit));
			this.sim.unit.currentOrder = order;
			this.sim.unit.current = order.begin(this.sim.game, this.sim.unit);
		}
		void move() {
			TestObjects.set(this.rpg, "joystickPointer", 9);
			TestObjects.set(this.rpg, "joyNormX", -1f);
			TestObjects.call(this.rpg, "updateJoystickMovement", new Class<?>[] {CUnit.class, long.class}, this.sim.unit, System.nanoTime());
		}
		void action(final String name) {
			final Enum<?> current = (Enum<?>) TestObjects.get(this.rpg, "actionKind");
			for (final Object value : current.getDeclaringClass().getEnumConstants()) {
				if (((Enum<?>) value).name().equals(name)) TestObjects.set(this.rpg, "actionKind", value);
			}
		}
	}
}
