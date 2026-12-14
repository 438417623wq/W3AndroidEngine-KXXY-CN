package com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui;

import com.etheller.warsmash.util.War3ID;

/**
 * Who stands on which team of a hero arena and how each hero is doing, as the Hero Arena bar draws it. Writer: the
 * thread that runs the steps, which makes the lists a few times a second. Reader: the render thread, which copies them
 * when {@link #version} changed and draws from its copy.
 */
public final class ArenaRosterModel {
	public static final int MAX_SLOTS = 12;
	/** The revival time that is not known. */
	public static final int NO_TIME = -1;

	/** One place of the bar. */
	public static class Slot {
		public int player;
		/** The handle of the hero, which is what the touch layer finds it by. */
		public int heroId;
		public War3ID type;
		public boolean enemy;
		public boolean mine;
		/** False for an enemy that has not been seen yet: the place shows a question mark. */
		public boolean known;
		public boolean dead;
		public boolean visibleNow;
		public int level;
		public int skillPoints;
		public float life;
		/** The seconds to the revival, or {@link #NO_TIME}. */
		public int reviveSeconds = NO_TIME;
		/** Whether the time is a guess from earlier revivals of the same level. */
		public boolean approximate;
		public int color;
		public String heroName;
		public String playerName;

		public final void copyFrom(final Slot other) {
			this.player = other.player;
			this.heroId = other.heroId;
			this.type = other.type;
			this.enemy = other.enemy;
			this.mine = other.mine;
			this.known = other.known;
			this.dead = other.dead;
			this.visibleNow = other.visibleNow;
			this.level = other.level;
			this.skillPoints = other.skillPoints;
			this.life = other.life;
			this.reviveSeconds = other.reviveSeconds;
			this.approximate = other.approximate;
			this.color = other.color;
			this.heroName = other.heroName;
			this.playerName = other.playerName;
		}
	}

	/** Changes whenever the lists were made again. */
	public int version;
	public int allyCount;
	public int enemyCount;
	public int allyOverflow;
	public int enemyOverflow;
	public int allyKills;
	public int enemyKills;
	public long scoreChangedMs;
	public final Slot[] allies = new Slot[MAX_SLOTS];
	public final Slot[] enemies = new Slot[MAX_SLOTS];

	public ArenaRosterModel() {
		for (int i = 0; i < MAX_SLOTS; i++) {
			this.allies[i] = new Slot();
			this.enemies[i] = new Slot();
		}
	}

	public void clear() {
		this.allyCount = 0;
		this.enemyCount = 0;
		this.allyOverflow = 0;
		this.enemyOverflow = 0;
		this.allyKills = 0;
		this.enemyKills = 0;
	}

	public void copyFrom(final ArenaRosterModel other) {
		this.version = other.version;
		this.allyCount = other.allyCount;
		this.enemyCount = other.enemyCount;
		this.allyOverflow = other.allyOverflow;
		this.enemyOverflow = other.enemyOverflow;
		this.allyKills = other.allyKills;
		this.enemyKills = other.enemyKills;
		this.scoreChangedMs = other.scoreChangedMs;
		for (int i = 0; i < other.allyCount; i++) {
			this.allies[i].copyFrom(other.allies[i]);
		}
		for (int i = 0; i < other.enemyCount; i++) {
			this.enemies[i].copyFrom(other.enemies[i]);
		}
	}
}
