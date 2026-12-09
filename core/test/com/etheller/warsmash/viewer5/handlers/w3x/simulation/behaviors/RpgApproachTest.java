package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;

class RpgApproachTest {
	private RpgAttackFixture fixture() {
		final var f = new RpgAttackFixture();
		final var player = TestObjects.allocate(CPlayer.class);
		TestObjects.set(player, "alliances", new EnumSet[] {
				EnumSet.allOf(CAllianceType.class), EnumSet.noneOf(CAllianceType.class)});
		TestObjects.set(f.game, "players", List.of(player));
		f.unit.movable = true;
		f.unit.setMoveBehavior(new CBehaviorMove(f.unit));
		f.enemy.px = 240;
		return f;
	}

	@Test void lockStartsBoundedWalkAndArrivalUsesSingleSwing() {
		final var f = fixture();
		final var walk = assertInstanceOf(CBehaviorMove.class, CBehaviorRpgApproach.start(f.game, f.unit, f.enemy));
		final var approach = assertInstanceOf(CBehaviorRpgApproach.class, walk.getRangedBehavior());
		assertFalse(approach.isWithinRange(f.game));
		f.unit.px = 120;
		assertTrue(approach.isWithinRange(f.game));
		final var attack = assertInstanceOf(CBehaviorAttack.class, approach.update(f.game, true));
		assertTrue(attack.isRpgSingleSwing());
		assertSame(f.enemy, attack.getTarget());
	}

	@Test void lostVisionTimeoutTravelLimitAndDisabledAttackEndApproach() {
		for (int invalid = 0; invalid < 5; invalid++) {
			final var f = fixture();
			final var walk = (CBehaviorMove) CBehaviorRpgApproach.start(f.game, f.unit, f.enemy);
			final var approach = (CBehaviorRpgApproach) walk.getRangedBehavior();
			switch (invalid) {
			case 0: f.enemy.hidden = true; break;
			case 1: TestObjects.set(f.game, "gameTurnTick", 100); break;
			case 2: f.unit.px = -193; break;
			case 3: f.enemy.px = 2000; break;
			case 4: f.unit.stunned = true; break;
			}
			assertTrue(approach.isWithinRange(f.game), "Walk must yield on invalid state " + invalid);
			assertInstanceOf(CBehaviorRpgIdle.class, approach.update(f.game));
			assertEquals(0, f.weapon.launches);
		}
	}

	@Test void distantAlliedAndRemovedTargetsNeverStartChase() {
		for (int invalid = 0; invalid < 3; invalid++) {
			final var f = fixture();
			if (invalid == 0) f.enemy.px = 321;
			if (invalid == 1) TestObjects.set(f.enemy, "playerIndex", 0);
			if (invalid == 2) TestObjects.set(f.enemy, "removedFromGame", true);
			assertInstanceOf(CBehaviorRpgIdle.class, CBehaviorRpgApproach.start(f.game, f.unit, f.enemy));
		}
	}
}
