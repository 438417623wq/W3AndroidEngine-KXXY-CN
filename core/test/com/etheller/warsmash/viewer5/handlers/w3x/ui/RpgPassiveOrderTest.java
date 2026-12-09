package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.*;

class RpgPassiveOrderTest {
	@Test void delayedAutoOrderCannotReplaceMovementCastOrQueuedCommand() {
		for (int state = 0; state < 4; state++) {
			final var f = new RpgAttackInputTest.Fixture();
			TestObjects.set(f.sim.game, "handleIdToUnit", Map.of(102, f.sim.enemy));
			final var order = new COrderTargetWidget(0, 103, OrderIds.rpgautoattack, 102, false);
			assertTrue(order.isValid(f.sim.game, f.sim.unit));
			if (state == 0) f.sim.unit.current = new CBehaviorMove(f.sim.unit);
			if (state == 1) f.sim.unit.current = new CBehaviorStop(f.sim.unit) {
				@Override public CBehaviorCategory getBehaviorCategory() { return CBehaviorCategory.SPELL; }
			};
			if (state == 2) f.sim.unit.queue.add(new COrderNoTarget(0, 0, OrderIds.stop, false));
			if (state == 3) f.sim.enemy.hidden = true;
			assertFalse(order.isValid(f.sim.game, f.sim.unit));
			assertSame(f.sim.unit.current, order.begin(f.sim.game, f.sim.unit));
		}
	}

	@Test void orderEventCanInvalidateTargetWithoutInterruptingNewSpell() {
		final var f = new RpgAttackInputTest.Fixture();
		TestObjects.set(f.sim.game, "handleIdToUnit", Map.of(102, f.sim.enemy));
		TestObjects.set(f.sim.game, "handleIdToAbility", Map.of(103, f.sim.ability));
		final var spell = new CBehaviorStop(f.sim.unit) {
			@Override public CBehaviorCategory getBehaviorCategory() { return CBehaviorCategory.SPELL; }
		};
		f.sim.unit.orderEvent = () -> f.sim.unit.current = spell;
		final var order = new COrderTargetWidget(0, 103, OrderIds.rpgautoattack, 102, false);
		assertSame(spell, order.begin(f.sim.game, f.sim.unit));
		assertEquals(0, f.sim.weapon.launches);
	}

	@Test void guardedStandDoesNotCancelAnInterveningPlayerMove() {
		final var f = new RpgAttackInputTest.Fixture();
		f.sim.unit.current = new CBehaviorMove(f.sim.unit);
		final var stand = new COrderNoTarget(0, 103, OrderIds.rpgstand, false);
		assertFalse(stand.isValid(f.sim.game, f.sim.unit));
		assertSame(f.sim.unit.current, stand.begin(f.sim.game, f.sim.unit));
	}
}
