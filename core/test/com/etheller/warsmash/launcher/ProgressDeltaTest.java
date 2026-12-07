package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ProgressDeltaTest {
	private static final String CAMPAIGN = "reforged:HumanEx";

	private static ProfileProgress.Inputs inputs() {
		final ProfileProgress.Inputs inputs = new ProfileProgress.Inputs();
		final Map<String, Integer> references = new HashMap<>();
		for (int i = 1; i <= 10; i++) {
			references.put(key(i), 1000);
		}
		inputs.references = references;
		inputs.missionCounts = Collections.singletonMap(CAMPAIGN, 10);
		return inputs;
	}

	private static String key(final int mission) {
		return CAMPAIGN + ":" + (mission < 10 ? "0" : "") + mission;
	}

	private static ProfileGame mission(final long time, final int mission) {
		final ProfileGame game = new ProfileGame();
		game.time = time;
		game.source = ProfileGame.SOURCE_CAMPAIGN;
		game.result = "victory";
		game.mapKey = key(mission);
		game.difficulty = "normal";
		game.totalScore = 1000;
		game.seconds = 900;
		return game;
	}

	@Test
	void campaignVictoryGivesExperienceAndMastery() {
		final List<ProfileGame> games = new ArrayList<>();
		games.add(mission(1000, 1));
		final ProfileProgress before = ProfileProgress.rebuild(games, inputs(), null);
		games.add(mission(2000, 2));
		final ProfileProgress after = ProfileProgress.rebuild(games, inputs(), null);
		final ProgressDelta delta = ProgressDelta.between(before, after, null);
		assertEquals(after.xp - before.xp, delta.xpGain);
		assertTrue(delta.xpGain > 0);
		assertEquals(key(2), delta.missionKey);
		assertEquals(CAMPAIGN, delta.campaignKey);
		assertTrue(delta.masteryGain > 0);
		assertTrue(delta.barGain() >= 0);
		assertTrue(delta.barBase() + delta.barGain() <= 1.0001f);
	}

	@Test
	void levelUpFillsTheBarFromTheStart() {
		final ProfileProgress before = new ProfileProgress();
		before.xp = 290;
		before.level = AccountXp.levelOf(290);
		final ProfileProgress after = new ProfileProgress();
		after.xp = 340;
		after.level = AccountXp.levelOf(340);
		final ProgressDelta delta = ProgressDelta.between(before, after, null);
		assertTrue(delta.leveledUp());
		assertEquals(0f, delta.barBase());
		assertEquals(40f / AccountXp.toNext(2), delta.barGain(), 0.0001f);
		assertEquals(1, delta.toasts().size());
		assertEquals(ProgressDelta.Toast.LEVEL, delta.toasts().get(0).kind);
		assertEquals(2, delta.toasts().get(0).value);
	}

	@Test
	void noGainGivesNoNotices() {
		final ProfileProgress same = new ProfileProgress();
		final ProgressDelta delta = ProgressDelta.between(same, same, null);
		assertEquals(0, delta.xpGain);
		assertEquals("", delta.missionKey);
		assertTrue(delta.toasts().isEmpty());
		assertEquals(0f, delta.barGain());
	}

	@Test
	void tierRiseAndAchievementsComeInOrder() {
		final ProfileProgress before = new ProfileProgress();
		final ProfileProgress after = new ProfileProgress();
		final CampaignMastery.Mission mission = new CampaignMastery.Mission();
		mission.points = 80;
		after.missions.put(key(1), mission);
		final ProfileProgress.Campaign campaign = new ProfileProgress.Campaign();
		campaign.tier = 2;
		after.campaigns.put(CAMPAIGN, campaign);
		after.achievements.put("12", 5L);
		after.achievements.put("7", 5L);
		after.achievementGames.put("12", 0);
		after.achievementGames.put("7", 1);
		final ProgressDelta delta = ProgressDelta.between(before, after, null);
		assertTrue(delta.rankedUp());
		assertEquals(80, delta.masteryGain);
		final List<ProgressDelta.Toast> toasts = delta.toasts();
		assertEquals(3, toasts.size());
		assertEquals(ProgressDelta.Toast.RANK, toasts.get(0).kind);
		assertEquals(12, toasts.get(1).value);
		assertEquals(7, toasts.get(2).value);
	}

	@Test
	void noticesSurviveTheirTextAndTheFile() {
		for (final ProgressDelta.Toast toast : new ProgressDelta.Toast[] {
			new ProgressDelta.Toast(ProgressDelta.Toast.RANK, "reforged:Undead:x", 3),
			new ProgressDelta.Toast(ProgressDelta.Toast.LEVEL, "", 12),
			new ProgressDelta.Toast(ProgressDelta.Toast.ACHIEVEMENT, "", 345) }) {
			final ProgressDelta.Toast back = ProgressDelta.Toast.parse(toast.encode());
			assertNotNull(back);
			assertEquals(toast.kind, back.kind);
			assertEquals(toast.campaign, back.campaign);
			assertEquals(toast.value, back.value);
		}
		assertNull(ProgressDelta.Toast.parse("nonsense"));
		assertNull(ProgressDelta.Toast.parse("level:x"));
		final ProfileProgress progress = new ProfileProgress();
		progress.pending.add("level:5");
		progress.pending.add("ach:9");
		final ProfileProgress read = ProfileProgress.fromJson(progress.toJson(), true);
		assertNotNull(read);
		assertEquals(progress.pending, read.pending);
		assertFalse(read.pending.isEmpty());
	}
}
