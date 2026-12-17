package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaMinionRules.Act;

class ArenaMinionRulesTest {
	private static final float RADIUS = ArenaMinionRules.radius(100);
	private static final float BACK = ArenaMinionRules.back(300, RADIUS);

	private static ArenaMinionRules.Seen near() {
		final ArenaMinionRules.Seen seen = new ArenaMinionRules.Seen();
		seen.hero = true;
		seen.heroDistance = 200;
		seen.radius = RADIUS;
		seen.back = BACK;
		return seen;
	}

	@Test
	void withNothingToFightItFollowsTheHero() {
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(near(), new ArenaMinionRules.State(), 0));
	}

	@Test
	void withoutAHeroItIsLeftAlone() {
		final ArenaMinionRules.Seen seen = near();
		seen.hero = false;
		assertEquals(Act.KEEP, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
	}

	@Test
	void itAttacksTheLockedTargetBeforeTheHerosAttacker() {
		final ArenaMinionRules.Seen seen = near();
		seen.lock = 7;
		seen.lockDistance = 120;
		seen.attacker = 9;
		seen.attackerDistance = 90;
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
		assertEquals(7, seen.chosen);
	}

	@Test
	void withoutALockItAttacksWhoeverAttacksTheHero() {
		final ArenaMinionRules.Seen seen = near();
		seen.attacker = 9;
		seen.attackerDistance = 90;
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
		assertEquals(9, seen.chosen);
	}

	@Test
	void theHeroWalkingAwayBringsItBackAllTheWay() {
		final ArenaMinionRules.State state = new ArenaMinionRules.State();
		final ArenaMinionRules.Seen seen = near();
		seen.lock = 7;
		seen.lockDistance = RADIUS + 50;
		seen.heroDistance = BACK + 100;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, 0));
		// The hero turns back to the fight while the minion is still on its way: it keeps coming.
		seen.lockDistance = 100;
		seen.heroDistance = BACK + 10;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, 7));
		seen.heroDistance = BACK - 10;
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, state, 14));
	}

	@Test
	void aMinionThatNeverGetsBackStopsComingBack() {
		final ArenaMinionRules.State state = new ArenaMinionRules.State();
		final ArenaMinionRules.Seen seen = near();
		seen.heroDistance = 5000;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, 0));
		seen.attacker = 9;
		seen.attackerDistance = 50;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, 50));
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, state, ArenaMinionRules.RETURN_STEPS));
	}

	@Test
	void aTowerFiringAtItSendsItBackForAWhile() {
		final ArenaMinionRules.State state = new ArenaMinionRules.State();
		final ArenaMinionRules.Seen seen = near();
		seen.lock = 7;
		seen.lockDistance = 100;
		seen.towerOnMinion = true;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, 0));
		seen.towerOnMinion = false;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, state, ArenaMinionRules.RETREAT_STEPS - 1));
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, state, ArenaMinionRules.RETREAT_STEPS));
	}

	@Test
	void itDoesNotGoUnderATowerWithoutSoldiersButDoesWithThem() {
		final ArenaMinionRules.Seen seen = near();
		seen.lock = 7;
		seen.lockDistance = 100;
		seen.lockUncovered = true;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
		seen.lockUncovered = false;
		assertEquals(Act.ATTACK, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
	}

	@Test
	void aTargetOutsideTheHerosRadiusIsLeftAlone() {
		final ArenaMinionRules.Seen seen = near();
		seen.attacker = 9;
		seen.attackerDistance = RADIUS + 1;
		assertEquals(Act.FOLLOW, ArenaMinionRules.decide(seen, new ArenaMinionRules.State(), 0));
	}

	@Test
	void aUnitTakenByASpellIsTaken() {
		assertTrue(ArenaMinionRules.takenOver(true, 5, false, false));
		assertTrue(ArenaMinionRules.takenOver(true, 0, false, false));
	}

	@Test
	void aUnitGivenByAScriptWithoutASpellIsNotTaken() {
		assertFalse(ArenaMinionRules.takenOver(true, -1, false, false));
	}

	@Test
	void aSpellOnOneUnitDoesNotTakeAnotherUnitGiven() {
		// A cast took unit A 5 steps ago; unit B was handed over by a script at about the same time.
		assertTrue(ArenaMinionRules.takenOver(true, 5, false, false));
		assertFalse(ArenaMinionRules.takenOver(true, -1, false, false));
	}

	@Test
	void anOldSpellDoesNotTakeAUnitThatComesToThePlayerLater() {
		assertFalse(ArenaMinionRules.takenOver(true, ArenaMinionRules.TAKEN_STEPS + 1, false, false));
	}

	@Test
	void aUnitThePlayerHadIsNotTakenAgain() {
		assertFalse(ArenaMinionRules.takenOver(false, 5, false, false));
	}

	@Test
	void aCorpseRaisedByAnimateDeadIsTakenEvenWhenItWasTheirsAlready() {
		assertTrue(ArenaMinionRules.takenOver(false, -1, true, false));
	}

	@Test
	void aUnitBroughtBackByResurrectionIsNotTaken() {
		assertFalse(ArenaMinionRules.takenOver(false, -1, false, true));
		assertFalse(ArenaMinionRules.takenOver(true, 5, false, true));
	}
}
