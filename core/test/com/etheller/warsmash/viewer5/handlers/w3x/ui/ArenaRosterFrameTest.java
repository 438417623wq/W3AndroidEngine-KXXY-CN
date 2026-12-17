package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui.ArenaRosterModel;

/** The roster is made by the thread that runs the steps and drawn from the frame's copy. */
class ArenaRosterFrameTest {
	private static final class Game implements HeroArenaRoster.Source {
		int level = 5;

		@Override
		public void begin() {
		}

		@Override
		public int playerCount() {
			return 2;
		}

		@Override
		public int referencePlayer() {
			return 0;
		}

		@Override
		public boolean isObserver(final int player) {
			return false;
		}

		@Override
		public boolean isNeutral(final int player) {
			return false;
		}

		@Override
		public boolean allied(final int a, final int b) {
			return a == b;
		}

		@Override
		public int heroCount(final int player) {
			return 1;
		}

		@Override
		public boolean hero(final int player, final int index, final HeroArenaRoster.Hero out) {
			out.id = 100 + player;
			out.player = player;
			out.name = "Hero" + player;
			out.seen = true;
			out.visible = true;
			out.level = this.level;
			out.life = 0.5f;
			return true;
		}

		@Override
		public int heroesKilled(final int player) {
			return player == 0 ? 3 : 1;
		}

		@Override
		public String playerName(final int player) {
			return "Player" + player;
		}

		@Override
		public int playerColor(final int player) {
			return player;
		}

		@Override
		public int tick() {
			return 0;
		}

		@Override
		public float secondsPerTick() {
			return 0.05f;
		}

		@Override
		public float altarSeconds(final int heroId) {
			return -1;
		}

		@Override
		public int timerCount() {
			return 0;
		}

		@Override
		public String timerTitle(final int index) {
			return null;
		}

		@Override
		public float timerSeconds(final int index) {
			return 0;
		}
	}

	@Test
	void theFramesCopyIsWhatTheRenderSideDraws() {
		final Game game = new Game();
		final HeroArenaRoster sim = new HeroArenaRoster();
		final ArenaRosterModel written = new ArenaRosterModel();
		final ArenaRosterModel presented = new ArenaRosterModel();
		final HeroArenaRoster render = new HeroArenaRoster();
		assertTrue(sim.update(game, 1000));
		sim.writeTo(written);
		presented.copyFrom(written);
		render.readFrom(presented);
		assertTrue(render.isArena());
		assertEquals(1, render.allyCount());
		assertEquals(1, render.enemyCount());
		assertEquals(5, render.ally(0).level);
		assertEquals("Hero1", render.enemy(0).heroName);
		assertEquals(3, render.allyKills());
		assertEquals(1, render.enemyKills());
		assertTrue(render.ally(0).mine);
	}

	@Test
	void aFrameWithTheSamePassIsNotCopiedAgainAndANewOneIs() {
		final Game game = new Game();
		final HeroArenaRoster sim = new HeroArenaRoster();
		final ArenaRosterModel frame = new ArenaRosterModel();
		final HeroArenaRoster render = new HeroArenaRoster();
		sim.update(game, 1000);
		sim.writeTo(frame);
		render.readFrom(frame);
		render.ally(0).level = 99;
		render.readFrom(frame);
		assertEquals(99, render.ally(0).level, "the same pass is read once");
		game.level = 7;
		assertFalse(sim.update(game, 1100), "not due yet");
		assertTrue(sim.update(game, 1500));
		sim.writeTo(frame);
		render.readFrom(frame);
		assertEquals(7, render.ally(0).level);
	}
}
