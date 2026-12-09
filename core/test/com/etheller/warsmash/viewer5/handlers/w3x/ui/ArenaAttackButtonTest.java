package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaAttackButton.Act;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaAttackButton.Aim;

class ArenaAttackButtonTest {
	@Test
	void aTapAttacksWhenTheFingerLifts() {
		final ArenaAttackButton button = new ArenaAttackButton();
		assertEquals(Act.NONE, button.down(1000));
		button.move(true);
		assertFalse(button.aiming());
		assertEquals(Act.ATTACK, button.up(1080, true));
	}

	@Test
	void aFingerHeldStillOnTheButtonStillAttacks() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		assertEquals(Act.ATTACK, button.up(3000, true));
	}

	@Test
	void leavingTheButtonAimsAndLettingGoOverTheWorldUsesTheAim() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		button.move(false);
		assertTrue(button.aiming());
		assertEquals(Act.AIM, button.up(1500, false));
		assertFalse(button.aiming());
	}

	@Test
	void comingBackOntoTheButtonCancels() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		button.move(false);
		button.move(true);
		assertEquals(Act.CANCEL, button.up(1500, true));
	}

	@Test
	void aSecondTapSoonAfterStopsAndItsLiftDoesNothing() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		assertEquals(Act.ATTACK, button.up(1060, true));
		assertEquals(Act.STOP, button.down(1060 + ArenaAttackButton.DOUBLE_TAP_MILLIS));
		assertEquals(Act.NONE, button.up(1400, true), "the stop press attacks nothing when it lifts");
		assertEquals(Act.NONE, button.down(1450), "a third tap starts over");
		assertEquals(Act.ATTACK, button.up(1500, true));
	}

	@Test
	void aSecondTapLaterIsAnotherAttack() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		button.up(1060, true);
		assertEquals(Act.NONE, button.down(1061 + ArenaAttackButton.DOUBLE_TAP_MILLIS));
		assertEquals(Act.ATTACK, button.up(1500, true));
	}

	@Test
	void anAimOrACancelIsNoFirstTap() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		button.move(false);
		button.up(1100, false);
		assertEquals(Act.NONE, button.down(1150));
		button.move(false);
		button.move(true);
		button.up(1200, true);
		assertEquals(Act.NONE, button.down(1250));
	}

	@Test
	void aTakenFingerLeavesNothing() {
		final ArenaAttackButton button = new ArenaAttackButton();
		button.down(1000);
		button.move(false);
		button.cancel();
		assertFalse(button.aiming());
		assertEquals(Act.NONE, button.up(1100, false));
	}

	@Test
	void anEnemyUnderTheFingerIsAttacked() {
		assertEquals(Aim.ENEMY, ArenaAttackButton.aimed(true, false, true, 600, 600));
		assertEquals(Aim.ENEMY, ArenaAttackButton.aimed(true, false, true, 10, 600));
	}

	@Test
	void anAllyUnderHalfItsLifeIsDenied() {
		assertEquals(Aim.DENY, ArenaAttackButton.aimed(true, false, false, 299, 600));
		assertEquals(Aim.GROUND, ArenaAttackButton.aimed(true, false, false, 300, 600), "at half it is not yet");
		assertEquals(Aim.GROUND, ArenaAttackButton.aimed(true, false, false, 550, 600));
	}

	@Test
	void groundAndTheHeroHimselfAttackMove() {
		assertEquals(Aim.GROUND, ArenaAttackButton.aimed(false, false, false, 0, 0));
		assertEquals(Aim.GROUND, ArenaAttackButton.aimed(true, true, false, 10, 600));
	}
}
