package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaChainGesture.End;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaChainGesture.Over;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.ArenaChainGesture.Stage;

class ArenaChainGestureTest {
	private static final long DWELL = ArenaChainGesture.DWELL_MILLIS;

	/** Skill 0 needs a target, skill 1 is instant, skill 2 is on cooldown, skill 3 the minions do not have. */
	private static ArenaChainGesture started() {
		final ArenaChainGesture gesture = new ArenaChainGesture();
		gesture.begin(4);
		gesture.set(0, true, true, false);
		gesture.set(1, true, true, true);
		gesture.set(2, true, false, false);
		gesture.set(3, false, false, false);
		return gesture;
	}

	@Test
	void aGestureWithoutSkillsOffersNothing() {
		final ArenaChainGesture gesture = new ArenaChainGesture();
		gesture.begin(3);
		assertFalse(gesture.anyOffered());
		assertTrue(gesture.active());
	}

	@Test
	void idleTakesNoFingers() {
		final ArenaChainGesture gesture = new ArenaChainGesture();
		gesture.move(Over.WORLD, -1, 0);
		assertEquals(Stage.IDLE, gesture.stage());
		assertEquals(End.NONE, gesture.end(Over.WORLD, -1));
	}

	@Test
	void swipingOntoASkillAndOutToTheWorldAimsItAndLettingGoCastsAtTheTarget() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 100);
		assertEquals(0, gesture.candidate());
		assertEquals(Stage.ARMED, gesture.stage());
		gesture.move(Over.WORLD, -1, 100 + DWELL);
		assertEquals(Stage.TARGET, gesture.stage());
		assertEquals(0, gesture.chosen());
		assertEquals(End.TARGETED, gesture.end(Over.WORLD, -1));
		assertEquals(0, gesture.endSkill());
		assertEquals(Stage.IDLE, gesture.stage());
	}

	@Test
	void aSkillTheFingerOnlyCrossesIsNotChosen() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 100);
		gesture.move(Over.WORLD, -1, 100 + DWELL - 1);
		assertEquals(Stage.ARMED, gesture.stage());
		assertEquals(-1, gesture.chosen());
		assertEquals(End.PLAIN, gesture.end(Over.WORLD, -1));
	}

	@Test
	void anInstantSkillIsCastByLettingGoOnItsButtonWithoutWaiting() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 1, 100);
		assertEquals(End.INSTANT, gesture.end(Over.SKILL, 1));
		assertEquals(1, gesture.endSkill());
	}

	@Test
	void aSkillThatNeedsATargetIsCalledOffByLettingGoOnItsButton() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 100);
		assertEquals(End.CANCEL, gesture.end(Over.SKILL, 0));
	}

	@Test
	void aSkillOnCooldownOrNotSharedCannotBeChosenOrCast() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 2, 100);
		assertEquals(-1, gesture.candidate());
		gesture.move(Over.WORLD, -1, 100 + DWELL);
		assertEquals(Stage.ARMED, gesture.stage());
		assertEquals(End.CANCEL, gesture.end(Over.SKILL, 2));
		gesture.begin(4);
		gesture.set(3, false, true, true);
		gesture.move(Over.SKILL, 3, 0);
		assertEquals(-1, gesture.candidate());
		assertEquals(End.CANCEL, gesture.end(Over.SKILL, 3));
	}

	@Test
	void lettingGoBackOnTheStartButtonCallsItOffWhateverWasChosen() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 0);
		gesture.move(Over.WORLD, -1, DWELL);
		assertEquals(Stage.TARGET, gesture.stage());
		gesture.move(Over.SOURCE, -1, DWELL + 10);
		assertTrue(gesture.onSource());
		assertEquals(Stage.ARMED, gesture.stage());
		assertEquals(-1, gesture.chosen());
		assertEquals(End.CANCEL, gesture.end(Over.SOURCE, -1));
	}

	@Test
	void lettingGoOnAnotherPartOfTheConsoleCallsOffAChosenSkillButLeavesThePlainOrder() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 0);
		gesture.move(Over.WORLD, -1, DWELL);
		gesture.move(Over.HUD, -1, DWELL + 10);
		assertEquals(Stage.TARGET, gesture.stage());
		assertEquals(End.CANCEL, gesture.end(Over.HUD, -1));
		gesture.begin(4);
		assertEquals(End.PLAIN, gesture.end(Over.HUD, -1));
	}

	@Test
	void aDragThatNeverTouchesASkillIsThePlainOrder() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.WORLD, -1, 10);
		gesture.move(Over.WORLD, -1, 500);
		assertEquals(Stage.ARMED, gesture.stage());
		assertEquals(End.PLAIN, gesture.end(Over.WORLD, -1));
	}

	@Test
	void anotherSkillCanBeChosenInstead() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 0);
		gesture.move(Over.WORLD, -1, DWELL);
		assertEquals(0, gesture.chosen());
		gesture.move(Over.SKILL, 1, DWELL + 50);
		assertEquals(-1, gesture.chosen());
		assertEquals(1, gesture.candidate());
		gesture.move(Over.WORLD, -1, (2 * DWELL) + 50);
		assertEquals(1, gesture.chosen());
		assertEquals(End.TARGETED, gesture.end(Over.WORLD, -1));
		assertEquals(1, gesture.endSkill());
	}

	@Test
	void theDwellRestartsWhenTheFingerMovesToAnotherSkill() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 0);
		gesture.move(Over.SKILL, 1, DWELL - 10);
		gesture.move(Over.WORLD, -1, DWELL + 5);
		assertEquals(Stage.ARMED, gesture.stage());
	}

	@Test
	void aCancelledGestureIsOver() {
		final ArenaChainGesture gesture = started();
		gesture.move(Over.SKILL, 0, 0);
		gesture.cancel();
		assertFalse(gesture.active());
		assertEquals(End.NONE, gesture.end(Over.WORLD, -1));
	}
}
