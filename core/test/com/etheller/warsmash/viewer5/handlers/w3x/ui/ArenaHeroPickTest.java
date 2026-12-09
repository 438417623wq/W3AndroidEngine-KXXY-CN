package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ArenaHeroPickTest {
	private final Set<String> dead = new HashSet<>();
	private final Set<String> notCounted = new HashSet<>();
	private final ArenaHeroPick.Heroes<String> check = new ArenaHeroPick.Heroes<String>() {
		@Override
		public boolean counts(final String hero) {
			return !ArenaHeroPickTest.this.notCounted.contains(hero);
		}

		@Override
		public boolean dead(final String hero) {
			return ArenaHeroPickTest.this.dead.contains(hero);
		}
	};

	@Test
	void withoutAChoiceTheFirstLivingHeroIsTheOne() {
		final List<String> heroes = Arrays.asList("hero", "copy1", "copy2");
		assertEquals("hero", ArenaHeroPick.pick(null, heroes, this.check));
		this.dead.add("hero");
		assertEquals("copy1", ArenaHeroPick.pick(null, heroes, this.check));
	}

	@Test
	void aCopySelectedAloneIsTheOneTheStickWalks() {
		final List<String> heroes = Arrays.asList("hero", "copy1", "copy2");
		assertEquals("copy2", ArenaHeroPick.pick("copy2", heroes, this.check));
	}

	@Test
	void aChosenHeroThatDiedOrLeftGivesTheChoiceBack() {
		final List<String> heroes = Arrays.asList("hero", "copy1");
		this.dead.add("copy1");
		assertEquals("hero", ArenaHeroPick.pick("copy1", heroes, this.check));
		assertEquals("hero", ArenaHeroPick.pick("gone", heroes, this.check));
	}

	@Test
	void illusionsAreNeverTheOne() {
		final List<String> heroes = Arrays.asList("illusion", "hero");
		this.notCounted.add("illusion");
		assertEquals("hero", ArenaHeroPick.pick(null, heroes, this.check));
		assertEquals("hero", ArenaHeroPick.pick("illusion", heroes, this.check));
	}

	@Test
	void allDeadGivesTheFirstAndNoneGivesNull() {
		this.dead.add("a");
		this.dead.add("b");
		assertEquals("a", ArenaHeroPick.pick(null, Arrays.asList("a", "b"), this.check));
		assertNull(ArenaHeroPick.pick(null, Arrays.<String>asList(), this.check));
	}

	@Test
	void theButtonsMoveDownOnlyAsFarAsTheBarReaches() {
		// The first button, hidden for the hero on the bar, would stand at 0.55; the second starts a step lower.
		assertEquals(0f, ArenaHeroPick.drop(0.55f, 0.056f, 1, 0.50f, 0.004f), 1e-6f);
		assertEquals(0.054f, ArenaHeroPick.drop(0.55f, 0.056f, 0, 0.50f, 0.004f), 1e-6f);
		assertEquals(0.098f, ArenaHeroPick.drop(0.55f, 0.056f, 1, 0.40f, 0.004f), 1e-6f);
		assertEquals(0f, ArenaHeroPick.drop(0.55f, 0.056f, -1, 0.40f, 0.004f), 1e-6f);
		assertEquals(0f, ArenaHeroPick.drop(0.55f, 0.056f, 0, Float.NaN, 0.004f), 1e-6f);
	}
}
