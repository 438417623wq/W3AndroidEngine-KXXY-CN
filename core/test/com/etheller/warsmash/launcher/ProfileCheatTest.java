package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/** What a game after a cheat counts for: a victory in a melee, custom or LAN game counts for nothing, a mission still completes. */
class ProfileCheatTest {
	private static final String CAMPAIGN = "classic:Human";

	private static ProfileProgress.Inputs inputs() {
		final ProfileProgress.Inputs inputs = new ProfileProgress.Inputs();
		inputs.missionCounts = Collections.singletonMap(CAMPAIGN, 4);
		return inputs;
	}

	private static ProfileGame game(final long time, final String source, final String kind, final String result,
			final boolean cheat) {
		final ProfileGame game = new ProfileGame();
		game.time = time;
		game.source = source;
		game.kind = kind;
		game.result = result;
		game.cheat = cheat;
		game.race = 2;
		game.chosenRace = 2;
		game.seconds = 15 * 60;
		game.opponents = Arrays.asList("ai:normal");
		return game;
	}

	private static ProfileGame mission(final long time, final int mission, final boolean cheat) {
		final ProfileGame game = game(time, ProfileGame.SOURCE_CAMPAIGN, ProfileGame.KIND_MELEE, "victory", cheat);
		game.mapKey = CAMPAIGN + ":0" + mission;
		game.difficulty = "normal";
		game.totalScore = 1000;
		return game;
	}

	private static ProfileData data(final List<ProfileGame> games) {
		final ProfileProgress progress = ProfileProgress.rebuild(games, inputs(), null);
		final ProfileData data = new ProfileData("p", 0, games, progress);
		data.count();
		return data;
	}

	private static void assertNothingCounted(final ProfileGame game) {
		final List<ProfileGame> games = new ArrayList<>(Arrays.asList(game));
		final ProfileData data = data(games);
		assertEquals(0, data.wins);
		assertEquals(0, data.losses);
		assertEquals(0, data.seconds);
		assertArrayEquals(new int[] { 0, 0 }, data.races[2]);
		assertEquals(0, data.progress.xp);
		assertEquals(0, data.progress.weightedWinsTotal, 1e-9);
		assertEquals(0, data.progress.seriesWins[2], 1e-9);
		assertEquals(0, game.xp);
		assertEquals(ProfileLogic.NO_XP_CHEAT, ProfileLogic.noXpReason(game));
		for (final int filter : new int[] { ProfileLogic.ALL, ProfileLogic.MELEE, ProfileLogic.LAN, ProfileLogic.CUSTOM }) {
			assertArrayEquals(new int[] { 0, 0, 0 }, ProfileLogic.count(games, null, filter));
			assertArrayEquals(new int[] { 0, 0, 0 }, ProfileLogic.count(games, 2, filter));
		}
		// The game stays in the list.
		assertEquals(1, ProfileLogic.filtered(games, ProfileLogic.matches(game, ProfileLogic.MELEE) ? ProfileLogic.MELEE
				: ProfileLogic.matches(game, ProfileLogic.LAN) ? ProfileLogic.LAN : ProfileLogic.CUSTOM).size());
		assertEquals(1, ProfileLogic.filtered(games, ProfileLogic.ALL).size());
	}

	@Test
	void aMeleeVictoryAfterACheatCountsForNothing() {
		assertNothingCounted(game(1, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "victory", true));
	}

	@Test
	void aCustomGameVictoryAfterACheatCountsForNothing() {
		assertNothingCounted(game(1, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_CUSTOM, "victory", true));
	}

	@Test
	void aLanVictoryAfterACheatCountsForNothing() {
		final ProfileGame lan = game(1, ProfileGame.SOURCE_LAN, ProfileGame.KIND_MELEE, "victory", true);
		lan.opponents = Arrays.asList("human");
		assertNothingCounted(lan);
	}

	@Test
	void aDefeatAfterACheatIsNoLossEither() {
		assertNothingCounted(game(1, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "defeat", true));
		assertNothingCounted(game(1, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "quit", true));
	}

	@Test
	void theSameGamesWithoutACheatCount() {
		final List<ProfileGame> games = new ArrayList<>();
		games.add(game(1, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "victory", false));
		games.add(game(2, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_CUSTOM, "victory", false));
		games.add(game(3, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "defeat", false));
		games.add(game(4, ProfileGame.SOURCE_CUSTOM, ProfileGame.KIND_MELEE, "victory", true));
		final ProfileData data = data(games);
		assertEquals(2, data.wins);
		assertEquals(1, data.losses);
		assertArrayEquals(new int[] { 3, 2 }, data.races[2]);
		assertTrue(data.progress.xp > 0);
		assertTrue(games.get(0).xp > 0);
		assertEquals(-1, ProfileLogic.noXpReason(games.get(0)));
		assertEquals(0.5 + 0, data.progress.weightedWinsTotal, 1e-9);
		assertArrayEquals(new int[] { 2, 1, 0 }, ProfileLogic.count(games, null, ProfileLogic.MELEE));
		assertArrayEquals(new int[] { 1, 1, 0 }, ProfileLogic.count(games, null, ProfileLogic.CUSTOM));
		assertEquals(4, ProfileLogic.filtered(games, ProfileLogic.ALL).size());
	}

	@Test
	void aMissionWonAfterACheatIsCompletedButGivesNoExperience() {
		final List<ProfileGame> games = new ArrayList<>();
		games.add(mission(1, 1, true));
		games.add(mission(2, 2, false));
		final ProfileData data = data(games);
		// Both count as won missions in the campaign statistics; only the second gave experience and points.
		assertEquals(2, data.wins);
		assertEquals(0, games.get(0).xp);
		assertTrue(games.get(1).xp > 0);
		assertEquals(games.get(1).xp, data.progress.xp);
		assertEquals(ProfileLogic.NO_XP_CHEAT, ProfileLogic.noXpReason(games.get(0)));
		final CampaignMastery.Mission first = data.progress.missions.get(CAMPAIGN + ":01");
		final CampaignMastery.Mission second = data.progress.missions.get(CAMPAIGN + ":02");
		assertTrue(first.won());
		assertEquals(0, first.points, 1e-9);
		assertTrue(second.points > 0);
		assertArrayEquals(new int[] { 2, 2, 0 }, ProfileLogic.count(games, null, ProfileLogic.CAMPAIGN));
		assertEquals(2, ProfileLogic.filtered(games, ProfileLogic.CAMPAIGN).size());
		// The rating comes from the honest mission only.
		assertEquals(second.points / 400.0, data.progress.campaigns.get(CAMPAIGN).rating, 1e-9);
	}

	@Test
	void aMissionCompletedByACheatStillGivesFullPointsWhenWonWithoutOne() {
		final ProfileGame cheat = mission(1, 1, true);
		final ProfileGame honest = mission(2, 1, false);
		final ProfileProgress progress = ProfileProgress.rebuild(Arrays.asList(cheat, honest), inputs(), null);
		final ProfileProgress alone = ProfileProgress.rebuild(Arrays.asList(mission(2, 1, false)), inputs(), null);
		assertEquals(alone.xp, progress.xp);
		assertEquals(alone.missions.get(CAMPAIGN + ":01").points, progress.missions.get(CAMPAIGN + ":01").points, 1e-9);
		assertEquals(1, progress.missions.get(CAMPAIGN + ":01").wins[CampaignMastery.NORMAL]);
		assertEquals(0, cheat.xp);
		assertTrue(honest.xp > 0);
	}

	@Test
	void everyMissionCompletedCountsForTheCompletenessOfTheTiers() {
		final List<ProfileGame> games = new ArrayList<>();
		for (int i = 1; i <= 4; i++) {
			games.add(mission(i, i, true));
		}
		final ProfileProgress progress = ProfileProgress.rebuild(games, inputs(), null);
		assertEquals(0, progress.xp);
		assertEquals(0, progress.campaigns.get(CAMPAIGN).rating, 1e-9);
		// Completion alone gives no rating, so no tier.
		assertEquals(0, progress.campaigns.get(CAMPAIGN).tier);
		for (int i = 1; i <= 4; i++) {
			assertTrue(progress.missions.get(CAMPAIGN + ":0" + i).won());
		}
	}

	@Test
	void aCustomCampaignMissionAfterACheatGivesNoExperience() {
		final ProfileGame honest = mission(1, 1, false);
		honest.customCampaign = true;
		honest.mapKey = "custom:c.w3n:m1.w3x";
		final ProfileGame cheat = mission(2, 1, true);
		cheat.customCampaign = true;
		cheat.mapKey = "custom:c.w3n:m1.w3x";
		final ProfileProgress progress = ProfileProgress.rebuild(Arrays.asList(honest, cheat), inputs(), null);
		assertTrue(honest.xp > 0);
		assertEquals(0, cheat.xp);
		assertTrue(progress.missions.isEmpty());
		// The cheat game takes no step of the first-wins table: the next game without one is the second win.
		final ProfileGame later = mission(3, 1, false);
		later.customCampaign = true;
		later.mapKey = "custom:c.w3n:m1.w3x";
		ProfileProgress.rebuild(Arrays.asList(honest, cheat, later), inputs(), null);
		final ProfileGame second = mission(2, 1, false);
		second.customCampaign = true;
		second.mapKey = "custom:c.w3n:m1.w3x";
		ProfileProgress.rebuild(Arrays.asList(mission(1, 1, false), second), inputs(), null);
		assertEquals(second.xp, later.xp);
	}

	@Test
	void aCheatedReplayChangesNothingOfAMissionWonBefore() {
		final ProfileGame honest = mission(1, 1, false);
		final ProfileProgress before = ProfileProgress.rebuild(Arrays.asList(honest), inputs(), null);
		final ProfileProgress after = ProfileProgress.rebuild(Arrays.asList(mission(1, 1, false), mission(2, 1, true)),
				inputs(), null);
		final CampaignMastery.Mission a = before.missions.get(CAMPAIGN + ":01");
		final CampaignMastery.Mission c = after.missions.get(CAMPAIGN + ":01");
		assertEquals(a.points, c.points, 1e-9);
		assertEquals(a.stale[CampaignMastery.NORMAL], c.stale[CampaignMastery.NORMAL]);
		assertEquals(a.wins[CampaignMastery.NORMAL], c.wins[CampaignMastery.NORMAL]);
		assertEquals(before.xp, after.xp);
	}

	@Test
	void theCheatedMissionSurvivesTheProgressFile() {
		final ProfileProgress progress = ProfileProgress.rebuild(Arrays.asList(mission(1, 1, true)), inputs(), null);
		final ProfileProgress read = ProfileProgress.fromJson(progress.toJson(), false);
		assertTrue(read.missions.get(CAMPAIGN + ":01").won());
		assertFalse(read.missions.get(CAMPAIGN + ":01").earned());
		assertEquals(1, read.missions.get(CAMPAIGN + ":01").cheated[CampaignMastery.NORMAL]);
	}
}
