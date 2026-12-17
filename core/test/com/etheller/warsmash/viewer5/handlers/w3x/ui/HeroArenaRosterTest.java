package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;

class HeroArenaRosterTest {
	/** A game of players with heroes, alliances, scores, altars and timer windows, set up by the test. */
	private static final class Game implements HeroArenaRoster.Source {
		final int players = 12;
		int local = 0;
		final boolean[][] ally = new boolean[16][16];
		final boolean[] observer = new boolean[16];
		final boolean[] notPlaying = new boolean[16];
		final boolean[] mapComputer = new boolean[16];
		final List<List<HeroArenaRoster.Hero>> heroes = new ArrayList<>();
		final int[] kills = new int[16];
		final float[] altar = new float[256];
		final List<String> timerTitles = new ArrayList<>();
		final List<Float> timerSeconds = new ArrayList<>();
		int tick;

		Game() {
			for (int i = 0; i < 16; i++) {
				this.heroes.add(new ArrayList<>());
			}
			java.util.Arrays.fill(this.altar, -1f);
		}

		void team(final int... members) {
			for (final int a : members) {
				for (final int b : members) {
					this.ally[a][b] = true;
				}
			}
		}

		HeroArenaRoster.Hero hero(final int player, final int id, final String name, final int level) {
			final HeroArenaRoster.Hero hero = new HeroArenaRoster.Hero();
			hero.id = id;
			hero.player = player;
			hero.name = name;
			hero.level = level;
			hero.type = War3ID.fromString("H00" + (id % 10));
			hero.life = 1f;
			hero.seen = true;
			hero.visible = true;
			this.heroes.get(player).add(hero);
			return hero;
		}

		@Override
		public void begin() {
		}

		@Override
		public int playerCount() {
			return 16;
		}

		@Override
		public int referencePlayer() {
			return this.local;
		}

		@Override
		public boolean isObserver(final int player) {
			return this.observer[player];
		}

		@Override
		public boolean isNeutral(final int player) {
			return player >= 12;
		}

		@Override
		public boolean plays(final int player) {
			return !this.notPlaying[player];
		}

		@Override
		public boolean mapComputer(final int player) {
			return this.mapComputer[player];
		}

		@Override
		public boolean allied(final int a, final int b) {
			return this.ally[a][b] && this.ally[b][a];
		}

		@Override
		public int heroCount(final int player) {
			return this.heroes.get(player).size();
		}

		@Override
		public boolean hero(final int player, final int index, final HeroArenaRoster.Hero out) {
			final HeroArenaRoster.Hero from = this.heroes.get(player).get(index);
			if (from.name.startsWith("illusion")) {
				return false;
			}
			out.id = from.id;
			out.player = from.player;
			out.type = from.type;
			out.name = from.name;
			out.dead = from.dead;
			out.seen = from.seen;
			out.visible = from.visible;
			out.level = from.level;
			out.life = from.life;
			out.deathTick = from.deathTick;
			return true;
		}

		@Override
		public int heroesKilled(final int player) {
			return this.kills[player];
		}

		@Override
		public String playerName(final int player) {
			return "Player " + player;
		}

		@Override
		public int playerColor(final int player) {
			return player;
		}

		@Override
		public int tick() {
			return this.tick;
		}

		@Override
		public float secondsPerTick() {
			return 0.05f;
		}

		@Override
		public float altarSeconds(final int heroId) {
			return this.altar[heroId];
		}

		@Override
		public int timerCount() {
			return this.timerTitles.size();
		}

		@Override
		public String timerTitle(final int index) {
			return this.timerTitles.get(index);
		}

		@Override
		public float timerSeconds(final int index) {
			return this.timerSeconds.get(index);
		}
	}

	private long now;

	private HeroArenaRoster pass(final HeroArenaRoster roster, final Game game) {
		this.now += HeroArenaRoster.UPDATE_MS;
		assertTrue(roster.update(game, this.now));
		return roster;
	}

	private static Game fiveAgainstFive() {
		final Game game = new Game();
		game.team(0, 1, 2, 3, 4);
		game.team(5, 6, 7, 8, 9);
		for (int p = 0; p < 10; p++) {
			game.hero(p, 100 + p, "Hero" + p, 1);
		}
		return game;
	}

	@Test
	void theTeamsComeFromTheAlliancesOfTheLocalPlayer() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertTrue(roster.isArena());
		assertEquals(5, roster.allyCount());
		assertEquals(5, roster.enemyCount());
		assertTrue(roster.ally(0).mine);
		assertFalse(roster.ally(1).mine);
		for (int i = 0; i < 5; i++) {
			assertFalse(roster.ally(i).enemy);
			assertTrue(roster.enemy(i).enemy);
			assertEquals(i, roster.ally(i).player);
			assertEquals(5 + i, roster.enemy(i).player);
		}
	}

	@Test
	void aPlaceKeepsTheHeroTypeAndHandleOfItsPassWhateverHappensToTheHeroAfter() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero own = game.heroes.get(0).get(0);
		final War3ID before = own.type;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		own.type = War3ID.fromString("Hmrf");
		assertEquals(before, roster.ally(0).type);
		assertEquals(own.id, roster.ally(0).heroId);
		pass(roster, game);
		assertEquals(War3ID.fromString("Hmrf"), roster.ally(0).type);
	}

	@Test
	void anAllianceThatChangesWhileTheGameRunsMovesTheHeroToTheOtherSide() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(5, roster.allyCount());
		game.ally[4][0] = false;
		game.ally[0][4] = false;
		pass(roster, game);
		assertEquals(4, roster.allyCount());
		assertEquals(6, roster.enemyCount());
	}

	@Test
	void anAllianceGivenInOneDirectionOnlyIsNoTeam() {
		final Game game = fiveAgainstFive();
		game.ally[0][5] = true;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(5, roster.allyCount());
	}

	@Test
	void illusionsObserversAndNeutralHeroesDoNotCount() {
		final Game game = fiveAgainstFive();
		game.hero(0, 200, "illusionA", 1);
		game.observer[9] = true;
		game.hero(12, 300, "Mercenary", 5);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(5, roster.allyCount());
		assertEquals(4, roster.enemyCount());
	}

	@Test
	void aMapsOwnComputerWithAHeroIsNotAPlayerOfATeamThatHasPlayers() {
		final Game game = fiveAgainstFive();
		game.team(0, 1, 2, 3, 4, 10);
		game.team(5, 6, 7, 8, 9, 11);
		game.mapComputer[10] = true;
		game.mapComputer[11] = true;
		game.hero(10, 110, "Guardian", 20);
		game.hero(11, 111, "Guardian2", 20);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(5, roster.allyCount());
		assertEquals(5, roster.enemyCount());
	}

	@Test
	void aLobbyComputerCountsAsAPlayerEvenOnTheSideOfAMapComputer() {
		final Game game = fiveAgainstFive();
		game.team(0, 1, 2, 3, 4, 10);
		game.hero(10, 110, "Computer", 1);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(6, roster.allyCount());
		assertEquals(5, roster.enemyCount());
	}

	@Test
	void mapComputersAreTheTeamWhenTheTeamHasNoPlayerOfTheLobby() {
		final Game game = new Game();
		game.team(0, 1);
		game.team(10, 11);
		game.mapComputer[10] = true;
		game.mapComputer[11] = true;
		for (int p = 2; p < 10; p++) {
			game.notPlaying[p] = true;
		}
		for (final int p : new int[] { 0, 1, 10, 11 }) {
			game.hero(p, 100 + p, "Hero" + p, 1);
		}
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertTrue(roster.isArena());
		assertEquals(2, roster.allyCount());
		assertEquals(2, roster.enemyCount());
	}

	@Test
	void aSlotThatIsNotPlayingHasNoPlaceInTheRow() {
		final Game game = fiveAgainstFive();
		game.notPlaying[3] = true;
		game.notPlaying[7] = true;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(4, roster.allyCount());
		assertEquals(4, roster.enemyCount());
	}

	@Test
	void aPlayerWithSeveralHeroesHasOnePlaceForTheFirstOneThatCounts() {
		final Game game = fiveAgainstFive();
		game.hero(0, 200, "illusionA", 1);
		game.hero(0, 201, "Second", 5);
		game.hero(5, 202, "Extra", 5);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(5, roster.allyCount());
		assertEquals(5, roster.enemyCount());
		assertEquals("Hero0", roster.ally(0).heroName);
		assertEquals("Hero5", roster.enemy(0).heroName);
	}

	@Test
	void aPlayersFirstCountingHeroIsTheOneShownWhenItsFirstOneIsAnIllusion() {
		final Game game = new Game();
		game.team(0);
		game.hero(0, 200, "illusionA", 1);
		game.hero(0, 201, "Real", 3);
		game.hero(5, 100, "Foe", 1);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals("Real", roster.ally(0).heroName);
	}

	@Test
	void aGameWithoutTwoTeamsOfHeroesIsNoArena() {
		final Game game = new Game();
		game.team(0, 1);
		game.hero(0, 100, "A", 1);
		game.hero(1, 101, "B", 1);
		assertFalse(pass(new HeroArenaRoster(), game).isArena());
	}

	@Test
	void theScoreSumsTheHeroKillsOfEveryPlayerOfATeamCreepsIncluded() {
		final Game game = fiveAgainstFive();
		game.kills[0] = 3;
		game.kills[1] = 2;
		game.kills[5] = 4;
		game.kills[9] = 1;
		game.kills[12] = 50;
		game.team(10, 11, 0, 1, 2, 3, 4);
		game.kills[10] = 6;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(3 + 2 + 6, roster.allyKills());
		assertEquals(4 + 1, roster.enemyKills());
	}

	@Test
	void theScoreFlashesWhenItChangesAndNotWhenItStartsAtZero() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		final long start = roster.scoreChangedMs();
		game.kills[0] = 1;
		pass(roster, game);
		assertEquals(this.now, roster.scoreChangedMs());
		assertTrue(roster.scoreChangedMs() > start);
		final long changed = roster.scoreChangedMs();
		pass(roster, game);
		assertEquals(changed, roster.scoreChangedMs());
	}

	@Test
	void theListsAreMadeAgainOnlyWhenDue() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertFalse(roster.update(game, this.now + 100));
		assertFalse(roster.isDue(this.now + 499));
		assertTrue(roster.isDue(this.now + 500));
	}

	@Test
	void anEnemyNotSeenYetIsAQuestionMarkWithNoHeroButItsDeathAndTimerShow() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero unseen = game.heroes.get(7).get(0);
		unseen.seen = false;
		unseen.visible = false;
		unseen.dead = true;
		game.timerTitles.add("Hero7 returns in");
		game.timerSeconds.add(41.4f);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		final HeroArenaRoster.Slot slot = roster.enemy(2);
		assertFalse(slot.known);
		assertNull(slot.type);
		assertNull(slot.heroName);
		assertTrue(slot.dead);
		assertEquals(41, slot.reviveSeconds);
		assertFalse(slot.approximate);
	}

	@Test
	void anEnemyThatWasSeenStaysKnownWhenItIsOutOfSightAgain() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero hero = game.heroes.get(6).get(0);
		final HeroArenaRoster roster = new HeroArenaRoster();
		pass(roster, game);
		hero.seen = false;
		hero.visible = false;
		pass(roster, game);
		assertTrue(roster.enemy(1).known, "the sticky mark of the first pass keeps the icon");
		assertFalse(roster.enemy(1).visibleNow);
	}

	@Test
	void anAltarQueueGivesTheExactTimeAndComesBeforeATimerWindow() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero hero = game.heroes.get(1).get(0);
		hero.dead = true;
		game.altar[hero.id] = 33.6f;
		game.timerTitles.add("Hero1");
		game.timerSeconds.add(5f);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(34, roster.ally(1).reviveSeconds);
		assertFalse(roster.ally(1).approximate);
	}

	@Test
	void aTimerWindowCountsOnlyWhenItNamesTheHeroOrItsOnlyHero() {
		final Game game = fiveAgainstFive();
		game.heroes.get(1).get(0).dead = true;
		game.heroes.get(2).get(0).dead = true;
		game.timerTitles.add("Creep Spawn");
		game.timerSeconds.add(12f);
		game.timerTitles.add("|cffff0000Player 2|r revives");
		game.timerSeconds.add(20f);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(1).reviveSeconds);
		assertEquals(20, roster.ally(2).reviveSeconds);
	}

	@Test
	void aPlayerNameOnAPlayerWithTwoHeroesNamesNoneOfThem() {
		final Game game = fiveAgainstFive();
		game.hero(2, 150, "Second", 1);
		game.heroes.get(2).get(0).dead = true;
		game.timerTitles.add("Player 2");
		game.timerSeconds.add(20f);
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(2).reviveSeconds);
	}

	@Test
	void theNameMatchIsOfWholeWordsIgnoringCaseAndColorCodes() {
		assertTrue(HeroArenaRoster.names("Hero7", "hero7"));
		assertTrue(HeroArenaRoster.names("|cff00ff00Lina|r returns", "Lina"));
		assertTrue(HeroArenaRoster.names("Revive: Lina.", "Lina"));
		assertFalse(HeroArenaRoster.names("Carolina", "Lina"));
		assertFalse(HeroArenaRoster.names("Creep Spawn", "Lina"));
		assertFalse(HeroArenaRoster.names("Anything", ""));
		assertFalse(HeroArenaRoster.names(null, "Lina"));
		assertFalse(HeroArenaRoster.names("Anything", null));
	}

	@Test
	void aTimeLearnedFromARevivalOfTheSameLevelShowsAsAGuessWithATilde() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero first = game.heroes.get(1).get(0);
		first.level = 6;
		first.dead = true;
		first.deathTick = 1000;
		game.tick = 1000;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(1).reviveSeconds, "no revival seen yet");
		game.tick = 1000 + 600;
		first.dead = false;
		pass(roster, game);
		final HeroArenaRoster.Hero second = game.heroes.get(2).get(0);
		second.level = 6;
		second.dead = true;
		second.deathTick = 5000;
		game.tick = 5000 + 200;
		pass(roster, game);
		assertEquals(20, roster.ally(2).reviveSeconds, "600 turns of 0.05 s took 30 s, 10 s have passed");
		assertTrue(roster.ally(2).approximate);
		// Another level has taught nothing.
		second.level = 7;
		pass(roster, game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(2).reviveSeconds);
	}

	@Test
	void aLearnedTimeThatHasRunOutShowsNoNumber() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero first = game.heroes.get(1).get(0);
		first.dead = true;
		first.deathTick = 100;
		game.tick = 100;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		game.tick = 400;
		first.dead = false;
		pass(roster, game);
		first.dead = true;
		first.deathTick = 1000;
		game.tick = 1000 + 300;
		pass(roster, game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(1).reviveSeconds);
		assertTrue(roster.ally(1).dead);
	}

	@Test
	void aRebornHeroThatReturnsAtOnceTeachesNoRevivalTime() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero hero = game.heroes.get(1).get(0);
		hero.dead = true;
		hero.deathTick = 100;
		game.tick = 100;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		game.tick = 130;
		hero.dead = false;
		pass(roster, game);
		hero.dead = true;
		hero.deathTick = 200;
		game.tick = 200;
		pass(roster, game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(1).reviveSeconds);
	}

	@Test
	void aDeadHeroTheMapRemovesTeachesNothingAndTheNewOneIsAlive() {
		final Game game = fiveAgainstFive();
		final HeroArenaRoster.Hero old = game.heroes.get(1).get(0);
		old.dead = true;
		old.deathTick = 100;
		game.tick = 100;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		game.heroes.get(1).clear();
		game.tick = 900;
		game.hero(1, 999, "Replacement", 1);
		pass(roster, game);
		assertFalse(roster.ally(1).dead);
		old.level = 1;
		game.heroes.get(2).get(0).dead = true;
		game.heroes.get(2).get(0).deathTick = 900;
		pass(roster, game);
		assertEquals(HeroArenaRoster.NO_TIME, roster.ally(2).reviveSeconds);
	}

	@Test
	void aWatcherSeesTheTeamOfTheFirstPlayerWhoPlays() {
		final Game game = fiveAgainstFive();
		game.observer[0] = true;
		game.local = 0;
		game.ally[0][5] = false;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(4, roster.allyCount());
		assertEquals(1, roster.ally(0).player);
		assertEquals(5, roster.enemyCount());
	}

	@Test
	void theLevelsAndLifeOfKnownHeroesAreKeptAndHiddenForUnseenOnes() {
		final Game game = fiveAgainstFive();
		game.heroes.get(1).get(0).level = 9;
		game.heroes.get(1).get(0).life = 0.4f;
		game.heroes.get(7).get(0).seen = false;
		game.heroes.get(7).get(0).level = 12;
		final HeroArenaRoster roster = pass(new HeroArenaRoster(), game);
		assertEquals(9, roster.ally(1).level);
		assertEquals(0.4f, roster.ally(1).life, 0.001f);
		assertEquals(0, roster.enemy(2).level);
		assertEquals("Hero1", roster.ally(1).heroName);
		assertEquals("Player 1", roster.ally(1).playerName);
	}
}
