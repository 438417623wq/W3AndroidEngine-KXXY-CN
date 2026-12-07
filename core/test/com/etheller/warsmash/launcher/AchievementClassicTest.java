package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The list of achievements the engine carries for game data that has none. */
class AchievementClassicTest {
	@Test
	void everyIdOfTheGamesListIsDefined() {
		final AchievementDefs defs = AchievementDefs.classic();
		assertNotNull(defs);
		assertEquals(165, defs.size());
		for (int id = 1; id <= 165; id++) {
			assertNotNull(defs.get(id), "id " + id);
		}
		assertEquals(115, defs.visibleCount());
	}

	@Test
	void campaignsAndChaptersAreTheGamesOwn() {
		final AchievementDefs defs = AchievementDefs.classic();
		assertEquals(5, defs.chaptersOf("ROC").size());
		assertEquals(4, defs.chaptersOf("TFTFull").size());
		assertEquals(1, defs.chaptersOf("FOD").size());
		assertEquals("Tutorial", defs.chaptersOf("ROC").get(0));
		assertTrue(defs.chapterMaps("Human").isEmpty());
		assertEquals(0, defs.missionCount("Human"));
		assertEquals(AchievementDefs.TYPE_MELEE, defs.get(75).type);
		assertEquals(5, defs.get(75).requiredWins);
		assertTrue(ProfileLogic.hardOnly(defs.get(2)));
		assertFalse(ProfileLogic.hardOnly(defs.get(1)));
	}

	@Test
	void theFirstGameKeepsNoExpansionAchievement() {
		final AchievementDefs first = AchievementDefs.classic().withoutExpansion();
		assertNull(first.get(3));
		assertNull(first.get(5));
		assertNull(first.get(65));
		assertNull(first.get(73));
		assertNull(first.get(140));
		assertNotNull(first.get(63));
		assertNotNull(first.get(55));
		assertNotNull(first.get(125));
		assertNotNull(first.get(165));
		assertTrue(first.chaptersOf("TFT").isEmpty());
		assertEquals(5, first.chaptersOf("ROC").size());
	}

	@Test
	void everyRuleHasADescriptionExceptTheWins() {
		final AchievementDefs defs = AchievementDefs.classic();
		assertEquals("profile_ach_desc_campaign_hard", AchievementRules.descriptionName(defs.get(64)));
		assertEquals("profile_ach_desc_chapter", AchievementRules.descriptionName(defs.get(55)));
		assertEquals("profile_ach_desc_lan_one", AchievementRules.descriptionName(defs.get(156)));
		assertEquals("profile_ach_desc_lan", AchievementRules.descriptionName(defs.get(161)));
		assertNull(AchievementRules.descriptionName(defs.get(75)));
	}

	static String describe(final AchievementDefs defs) {
		final StringBuilder out = new StringBuilder();
		for (final AchievementDefs.Def def : defs.all()) {
			out.append(def.id).append(' ').append(def.type).append(' ').append(def.subtype).append(' ')
					.append(def.difficulties).append(' ').append(def.requiredWins).append(' ')
					.append(defs.rewardPortrait(def.id)).append('\n');
		}
		for (final String chapter : new String[] { "Tutorial", "Human", "Undead", "Orc", "NightElf", "NightElfEx",
				"HumanEx", "UndeadEx", "OrcEx" }) {
			out.append(chapter).append(' ').append(defs.chapterText(chapter)).append(' ')
					.append(defs.missionCount(chapter)).append(' ').append(defs.chapterMaps(chapter)).append('\n');
		}
		for (final String campaign : new String[] { "ROC", "TFT", "FOD", "TFTFull" }) {
			out.append(campaign).append(' ').append(defs.chaptersOf(campaign)).append('\n');
		}
		out.append(defs.size()).append(' ').append(defs.visibleCount()).append('\n');
		return out.toString();
	}

	/** The SHA-256 of the whole list as {@link #describe} writes it; the list was a JSON file before it was code. */
	private static String digest(final String text) {
		try {
			final byte[] hash = java.security.MessageDigest.getInstance("SHA-256")
					.digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			final StringBuilder hex = new StringBuilder();
			for (final byte b : hash) {
				hex.append(String.format("%02x", b));
			}
			return hex.toString();
		}
		catch (final java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	@Test
	void generatedListIsTheOneTheJsonFileHeld() {
		assertEquals("d923d2f984778a5689a65a617f372133a4465a32f1af7c011d2780b325fa718b", digest(describe(AchievementDefs.classic())));
	}
}
