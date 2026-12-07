package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

class AccountXpBreakdownTest {
	@Test
	void theFactorsMultiplyToTheExperienceTheGameGave() {
		final java.util.List<String> opponents = Arrays.asList("ai:insane", "ai:normal");
		for (final int today : new int[] { 0, 9, 20 }) {
			final long xp = AccountXp.matchXp("victory", 24, opponents, true, today);
			final double[] parts = AccountXp.matchBreakdown("victory", 24, opponents, true, xp);
			assertArrayEquals(new double[] { 100, 1.5, 1.25 * 1.1, 0.75, AccountXp.dailyFactor(today) }, parts, 1e-9);
		}
	}

	@Test
	void aGameWithoutExperienceHasNoBreakdown() {
		assertNull(AccountXp.matchBreakdown("victory", 2, Collections.<String>emptyList(), false, 0));
		assertNull(AccountXp.campaignBreakdown(1.0, 0));
	}

	@Test
	void aMissionIsBaseTimesDifficultyTimesPerformance() {
		final long xp = AccountXp.campaignXp(1.5, 0.8, 0);
		final double[] parts = AccountXp.campaignBreakdown(1.5, xp);
		assertArrayEquals(new double[] { 60, 1.5, 0.8 }, parts, 0.02);
	}
}
