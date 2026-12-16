package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArenaChainTargetTest {
	@Test
	void aSeenLivingUnitCanBeAimedAt() {
		assertTrue(ArenaChainTarget.aimable(true, false, false, true, false));
	}

	@Test
	void aDeadHiddenOrUnseenUnitCannot() {
		assertFalse(ArenaChainTarget.aimable(true, true, false, true, false));
		assertFalse(ArenaChainTarget.aimable(true, false, true, true, false));
		assertFalse(ArenaChainTarget.aimable(true, false, false, false, false));
	}

	@Test
	void aStandingGateOrTreeCanBeAimedAtWhateverTheFogSays() {
		assertTrue(ArenaChainTarget.aimable(false, false, false, false, false));
	}

	@Test
	void aFelledOrRemovedDestructableCannot() {
		assertFalse(ArenaChainTarget.aimable(false, true, false, false, false));
		assertFalse(ArenaChainTarget.aimable(false, false, false, false, true));
	}
}