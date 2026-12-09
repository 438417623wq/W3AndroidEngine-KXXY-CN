package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ArenaStickPickTest {
	private final Set<String> undrivable = new HashSet<>();
	private final ArenaStickPick.Units<String> check = unit -> !this.undrivable.contains(unit);

	@Test
	void anEmptySelectionWalksTheHero() {
		final List<String> none = Collections.emptyList();
		final List<String> driven = ArenaStickPick.pick(none, "hero", this.check);
		assertEquals(List.of("hero"), driven);
		assertTrue(ArenaStickPick.selectsHero(driven, "hero", none));
	}

	@Test
	void theHeroSelectedAloneWalksTheHeroWithoutSelectingIt() {
		final List<String> selection = List.of("hero");
		final List<String> driven = ArenaStickPick.pick(selection, "hero", this.check);
		assertEquals(List.of("hero"), driven);
		assertFalse(ArenaStickPick.selectsHero(driven, "hero", selection));
	}

	@Test
	void aSelectedNeutralWalksInsteadOfTheHero() {
		final List<String> selection = List.of("centaur");
		final List<String> driven = ArenaStickPick.pick(selection, "hero", this.check);
		assertEquals(List.of("centaur"), driven);
		assertFalse(ArenaStickPick.selectsHero(driven, "hero", selection));
	}

	@Test
	void aSelectionWithTheHeroAndASummonWalksBoth() {
		assertEquals(List.of("hero", "wolf"), ArenaStickPick.pick(Arrays.asList("hero", "wolf"), "hero", this.check));
	}

	@Test
	void unitsThatCannotBeDrivenAreLeftOut() {
		this.undrivable.add("ward");
		assertEquals(List.of("wolf"), ArenaStickPick.pick(Arrays.asList("ward", "wolf"), "hero", this.check));
	}

	@Test
	void aSelectionWithNothingToDriveFallsBackToTheHero() {
		this.undrivable.add("ward");
		final List<String> selection = List.of("ward");
		final List<String> driven = ArenaStickPick.pick(selection, "hero", this.check);
		assertEquals(List.of("hero"), driven);
		assertTrue(ArenaStickPick.selectsHero(driven, "hero", selection));
	}

	@Test
	void aDeadHeroAndNothingSelectedDrivesNothing() {
		this.undrivable.add("hero");
		assertTrue(ArenaStickPick.pick(Collections.<String>emptyList(), "hero", this.check).isEmpty());
		assertTrue(ArenaStickPick.pick(Collections.<String>emptyList(), null, this.check).isEmpty());
	}

	@Test
	void aNeutralStillWalksWhileTheHeroIsDead() {
		this.undrivable.add("hero");
		assertEquals(List.of("centaur"), ArenaStickPick.pick(List.of("centaur"), "hero", this.check));
	}
}
