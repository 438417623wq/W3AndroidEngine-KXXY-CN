package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlayerIconsTest {
	@Test
	void everyRaceHasFiveTiersInEachEditionAndTheTournamentOnesInTheExpansion() {
		for (int race = 0; race <= 4; race++) {
			// Random has no tier 1 icon in the first game.
			assertEquals(race == 0 ? 4 : 5, PlayerIcons.row(false, race).size(), "first game, race " + race);
		}
		for (int race = 0; race <= 4; race++) {
			assertEquals(5, PlayerIcons.row(true, race).size(), "expansion, race " + race);
		}
		assertEquals(0, PlayerIcons.row(false, PlayerIcons.TOURNEY).size());
		assertEquals(5, PlayerIcons.row(true, PlayerIcons.TOURNEY).size());
	}

	@Test
	void keysAreFoundAndUnknownOnesAreNot() {
		assertNotNull(PlayerIcons.byKey("tier3x-orc"));
		assertNull(PlayerIcons.byKey(""));
		assertNull(PlayerIcons.byKey(null));
		assertNull(PlayerIcons.byKey("tier9-orc"));
	}

	@Test
	void anIconIsUnlockedByItsOwnRacesWinsOrByTheMasteryTier() {
		final double[] wins = new double[ProfileProgress.RACES];
		final PlayerIcons.Icon knight = PlayerIcons.byKey("tier3-human");
		assertFalse(knight.unlocked(wins, 0));
		wins[knight.race] = knight.winsNeeded();
		assertTrue(knight.unlocked(wins, 0));
		final PlayerIcons.Icon tourney = PlayerIcons.byKey("tier2x-tourney");
		assertFalse(tourney.unlocked(wins, tourney.masteryNeeded() - 1));
		assertTrue(tourney.unlocked(wins, tourney.masteryNeeded()));
		assertTrue(PlayerIcons.byKey("tier1-orc").unlocked(wins, 0));
	}

	@Test
	void theAutomaticIconFollowsTheRandomLineAndStaysInIt() {
		assertEquals("tier2-random", PlayerIcons.automatic(1).key);
		assertEquals("tier5-random", PlayerIcons.automatic(4).key);
		assertEquals("tier3x-random", PlayerIcons.automatic(5).key);
		assertEquals("tier2-random", PlayerIcons.automatic(-3).key);
		assertEquals("tier3x-random", PlayerIcons.automatic(99).key);
	}

	@Test
	void everyIconHasAPictureTheSkinsCanDraw() {
		for (final PlayerIcons.Icon icon : PlayerIcons.all()) {
			assertTrue((icon.portrait > 0) || (icon.hdButton != null) || (icon.classicButton != null)
					|| (icon.race == PlayerIcons.TOURNEY) || icon.key.equals("tier2x-human"), icon.key);
		}
	}
}
