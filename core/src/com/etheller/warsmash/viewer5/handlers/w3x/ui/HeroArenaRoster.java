package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui.ArenaRosterModel;

/**
 * Who stands on which team of a hero arena and how each hero is doing, for the Hero Arena bar. Only reads: the teams
 * come from the alliances the game holds now (a map's scripts change them while it runs), the heroes from the players'
 * hero lists and the score from the players' hero kills, so every client shows the same. All that is done on a fixed
 * array set of its own, a few times a second, so that the frame makes no garbage.
 * <p>
 * How long a dead hero stays dead is taken from the first source that knows it and never made up: the altar queue, a
 * timer window that names the hero or its player, the time the same level took the last time (shown with a tilde),
 * and else the hero is only dead.
 */
final class HeroArenaRoster {
	static final int MAX_SLOTS = ArenaRosterModel.MAX_SLOTS;
	/** How often the lists are made again, in milliseconds. */
	static final long UPDATE_MS = 500;
	/** A hero back this soon after its death was reborn on the spot, which says nothing of a revival's time. */
	static final float MIN_LEARNED_SECONDS = 4f;
	static final int MAX_LEVEL = 50;
	private static final int TRACKED = 48;
	/** The revival time that is not known. */
	static final int NO_TIME = ArenaRosterModel.NO_TIME;

	/** What the roster reads. */
	interface Source {
		/** Called before a pass; the source prepares what it will be asked for. */
		void begin();

		int playerCount();

		/** The player whose team is the left one. */
		int referencePlayer();

		boolean isObserver(int player);

		boolean isNeutral(int player);

		/**
		 * Whether the slot is a contestant of the game: a human or a computer the game was set up with, which is
		 * playing (or left); not an empty slot and not one nobody controls.
		 */
		default boolean plays(final int player) {
			return true;
		}

		/** Whether the slot is a computer the map itself made, not one a lobby chose. */
		default boolean mapComputer(final int player) {
			return false;
		}

		/** Whether the two players give each other passive alliance. */
		boolean allied(int a, int b);

		int heroCount(int player);

		/** Fills the hero of the player's list, or says false when it does not count (an illusion, one without a button). */
		boolean hero(int player, int index, Hero out);

		int heroesKilled(int player);

		String playerName(int player);

		/** The colour of the player, as the index of the game's player colours. */
		int playerColor(int player);

		int tick();

		float secondsPerTick();

		/** The seconds an altar still needs to revive the hero, or a negative number when none does. */
		float altarSeconds(int heroId);

		int timerCount();

		String timerTitle(int index);

		float timerSeconds(int index);
	}

	/** One hero as the source tells it. */
	static final class Hero {
		int id;
		int player;
		/** The unit type, read while the simulation was held; the roster keeps no reference to the unit itself. */
		War3ID type;
		String name;
		boolean dead;
		boolean seen;
		boolean visible;
		int level;
		/** The skill points the hero has not spent. */
		int skillPoints;
		float life;
		int deathTick;
	}

	/** One place of the bar. */
	static final class Slot extends ArenaRosterModel.Slot {
		void clear() {
			this.heroId = 0;
			this.type = null;
			this.known = false;
			this.dead = false;
			this.visibleNow = false;
			this.mine = false;
			this.level = 0;
			this.skillPoints = 0;
			this.life = 0;
			this.reviveSeconds = NO_TIME;
			this.approximate = false;
			this.heroName = null;
			this.playerName = null;
		}
	}

	private final Slot[] allies = makeSlots();
	private final Slot[] enemies = makeSlots();
	private int allyCount;
	private int enemyCount;
	private int allyOverflow;
	private int enemyOverflow;
	private int allyKills;
	private int enemyKills;
	private long scoreChangedMs = Long.MIN_VALUE / 2;
	private long lastUpdateMs = Long.MIN_VALUE / 2;
	/** Counts the passes made; what a frame carries is told apart by it. */
	private int version;
	private int readVersion;
	private final Hero scratch = new Hero();
	private final Hero counting = new Hero();

	private final int[] seenIds = new int[TRACKED];
	private int seenCount;
	private final int[] deathIds = new int[TRACKED];
	private final int[] deathTicks = new int[TRACKED];
	private final int[] deathLevels = new int[TRACKED];
	private final boolean[] deathSides = new boolean[TRACKED];
	private final boolean[] deathAlive = new boolean[TRACKED];
	private int deathCount;
	// What a revival took in game turns, for each side and level; 0 where none was seen.
	private final int[][] learned = new int[2][MAX_LEVEL + 1];

	private static Slot[] makeSlots() {
		final Slot[] slots = new Slot[MAX_SLOTS];
		for (int i = 0; i < slots.length; i++) {
			slots[i] = new Slot();
		}
		return slots;
	}

	int allyCount() {
		return this.allyCount;
	}

	int enemyCount() {
		return this.enemyCount;
	}

	Slot ally(final int index) {
		return this.allies[index];
	}

	Slot enemy(final int index) {
		return this.enemies[index];
	}

	/** Heroes past the places of the left side that the bar cannot show. */
	int allyOverflow() {
		return this.allyOverflow;
	}

	int enemyOverflow() {
		return this.enemyOverflow;
	}

	int allyKills() {
		return this.allyKills;
	}

	int enemyKills() {
		return this.enemyKills;
	}

	long scoreChangedMs() {
		return this.scoreChangedMs;
	}

	/** Whether the game is a contest of teams of heroes, which is when the bar is shown. */
	boolean isArena() {
		return (this.allyCount > 0) && (this.enemyCount > 0);
	}

	boolean isDue(final long nowMs) {
		return (nowMs - this.lastUpdateMs) >= UPDATE_MS;
	}

	/** The simulation side: puts the lists made into the frame, where the render side takes them from. */
	void writeTo(final ArenaRosterModel model) {
		model.version = this.version;
		model.allyCount = this.allyCount;
		model.enemyCount = this.enemyCount;
		model.allyOverflow = this.allyOverflow;
		model.enemyOverflow = this.enemyOverflow;
		model.allyKills = this.allyKills;
		model.enemyKills = this.enemyKills;
		model.scoreChangedMs = this.scoreChangedMs;
		for (int i = 0; i < this.allyCount; i++) {
			model.allies[i].copyFrom(this.allies[i]);
		}
		for (int i = 0; i < this.enemyCount; i++) {
			model.enemies[i].copyFrom(this.enemies[i]);
		}
	}

	/** The render side: takes the lists a frame carries, unless it has them already. */
	void readFrom(final ArenaRosterModel model) {
		if ((model.version == this.readVersion) && (model.version != 0)) {
			return;
		}
		this.readVersion = model.version;
		this.allyCount = model.allyCount;
		this.enemyCount = model.enemyCount;
		this.allyOverflow = model.allyOverflow;
		this.enemyOverflow = model.enemyOverflow;
		this.allyKills = model.allyKills;
		this.enemyKills = model.enemyKills;
		this.scoreChangedMs = model.scoreChangedMs;
		for (int i = 0; i < model.allyCount; i++) {
			this.allies[i].copyFrom(model.allies[i]);
		}
		for (int i = 0; i < model.enemyCount; i++) {
			this.enemies[i].copyFrom(model.enemies[i]);
		}
	}

	/** Makes the lists again when they are due; true when it did. */
	boolean update(final Source source, final long nowMs) {
		if ((nowMs - this.lastUpdateMs) < UPDATE_MS) {
			return false;
		}
		this.lastUpdateMs = nowMs;
		this.version++;
		source.begin();
		final int players = source.playerCount();
		final int ref = referenceOf(source, players);
		this.allyCount = 0;
		this.enemyCount = 0;
		this.allyOverflow = 0;
		this.enemyOverflow = 0;
		int allyScore = 0;
		int enemyScore = 0;
		if (ref < 0) {
			this.allyKills = 0;
			this.enemyKills = 0;
			return true;
		}
		final int tick = source.tick();
		final float perTick = source.secondsPerTick();
		markPresent();
		int lobbyAllies = 0;
		int lobbyEnemies = 0;
		for (int p = 0; p < players; p++) {
			if (contestant(source, p) && !source.mapComputer(p)) {
				if ((p == ref) || source.allied(ref, p)) {
					lobbyAllies++;
				}
				else {
					lobbyEnemies++;
				}
			}
		}
		for (int p = 0; p < players; p++) {
			if (!contestant(source, p)) {
				continue;
			}
			final boolean ally = (p == ref) || source.allied(ref, p);
			// A computer of the map's own is an extra (a map's guardian or quest hero) unless its team has no player
			// of the lobby at all, when the map's computers are the team.
			if (source.mapComputer(p) && ((ally ? lobbyAllies : lobbyEnemies) > 0)) {
				continue;
			}
			if (ally) {
				allyScore += source.heroesKilled(p);
			}
			else {
				enemyScore += source.heroesKilled(p);
			}
			final int count = source.heroCount(p);
			for (int i = 0; i < count; i++) {
				if (!source.hero(p, i, this.scratch)) {
					continue;
				}
				addHero(source, this.scratch, ally, ref, tick, perTick);
				// One hero stands for a player: the first one it got that counts.
				break;
			}
		}
		dropGone();
		if ((allyScore != this.allyKills) || (enemyScore != this.enemyKills)) {
			if ((this.allyKills != 0) || (this.enemyKills != 0) || (allyScore != 0) || (enemyScore != 0)) {
				this.scoreChangedMs = nowMs;
			}
			this.allyKills = allyScore;
			this.enemyKills = enemyScore;
		}
		return true;
	}

	private static boolean contestant(final Source source, final int player) {
		return !source.isObserver(player) && !source.isNeutral(player) && source.plays(player);
	}

	/** The player whose side is the left one: the local player, or the first one playing when it only watches. */
	private int referenceOf(final Source source, final int players) {
		final int local = source.referencePlayer();
		if ((local >= 0) && (local < players) && !source.isObserver(local) && !source.isNeutral(local)) {
			return local;
		}
		for (int p = 0; p < players; p++) {
			if (contestant(source, p) && (source.heroCount(p) > 0)) {
				return p;
			}
		}
		return -1;
	}

	private void markPresent() {
		for (int i = 0; i < this.deathCount; i++) {
			this.deathAlive[i] = false;
		}
	}

	private int deathIndex(final int heroId) {
		for (int i = 0; i < this.deathCount; i++) {
			if (this.deathIds[i] == heroId) {
				return i;
			}
		}
		return -1;
	}

	private boolean wasSeen(final int heroId) {
		for (int i = 0; i < this.seenCount; i++) {
			if (this.seenIds[i] == heroId) {
				return true;
			}
		}
		return false;
	}

	private void addHero(final Source source, final Hero hero, final boolean ally, final int ref, final int tick,
			final float perTick) {
		final Slot[] side = ally ? this.allies : this.enemies;
		final int at = ally ? this.allyCount : this.enemyCount;
		final boolean isNew = !wasSeen(hero.id);
		if (hero.seen && isNew && (this.seenCount < TRACKED)) {
			this.seenIds[this.seenCount++] = hero.id;
		}
		learn(hero, ally, tick);
		if (at >= MAX_SLOTS) {
			if (ally) {
				this.allyOverflow++;
			}
			else {
				this.enemyOverflow++;
			}
			return;
		}
		if (ally) {
			this.allyCount++;
		}
		else {
			this.enemyCount++;
		}
		final Slot slot = side[at];
		slot.clear();
		slot.player = hero.player;
		slot.enemy = !ally;
		slot.mine = hero.player == ref;
		slot.color = source.playerColor(hero.player);
		slot.known = ally || hero.seen || wasSeen(hero.id);
		slot.dead = hero.dead;
		if (slot.known) {
			slot.heroId = hero.id;
			slot.type = hero.type;
			slot.heroName = hero.name;
			slot.playerName = source.playerName(hero.player);
			slot.level = hero.level;
			slot.skillPoints = hero.skillPoints;
			slot.life = hero.life;
			slot.visibleNow = ally || hero.visible;
		}
		if (hero.dead) {
			reviveOf(source, hero, slot, ally, tick, perTick);
		}
	}

	/** Notes how long a revival took, from the moment a hero seen dead is alive again. */
	private void learn(final Hero hero, final boolean ally, final int tick) {
		int at = deathIndex(hero.id);
		if (hero.dead) {
			if (at < 0) {
				if (this.deathCount >= TRACKED) {
					return;
				}
				at = this.deathCount++;
				this.deathIds[at] = hero.id;
				this.deathTicks[at] = hero.deathTick > 0 ? hero.deathTick : tick;
				this.deathLevels[at] = hero.level;
				this.deathSides[at] = ally;
			}
			this.deathAlive[at] = true;
			return;
		}
		if (at >= 0) {
			final float took = (tick - this.deathTicks[at]);
			final int level = Math.max(0, Math.min(MAX_LEVEL, this.deathLevels[at]));
			if (took > 0) {
				this.learned[this.deathSides[at] ? 0 : 1][level] = Math.round(took);
			}
			removeDeath(at);
		}
	}

	private void removeDeath(final int at) {
		final int last = this.deathCount - 1;
		this.deathIds[at] = this.deathIds[last];
		this.deathTicks[at] = this.deathTicks[last];
		this.deathLevels[at] = this.deathLevels[last];
		this.deathSides[at] = this.deathSides[last];
		this.deathAlive[at] = this.deathAlive[last];
		this.deathCount = last;
	}

	/** A hero that left the lists while dead was removed by the map, and its revival teaches nothing. */
	private void dropGone() {
		for (int i = this.deathCount - 1; i >= 0; i--) {
			if (!this.deathAlive[i]) {
				removeDeath(i);
			}
		}
	}

	private void reviveOf(final Source source, final Hero hero, final Slot slot, final boolean ally, final int tick,
			final float perTick) {
		final float altar = source.altarSeconds(hero.id);
		if (altar >= 0) {
			slot.reviveSeconds = Math.round(altar);
			return;
		}
		final float timer = timerSeconds(source, hero);
		if (timer >= 0) {
			slot.reviveSeconds = Math.round(timer);
			return;
		}
		final int at = deathIndex(hero.id);
		final int level = Math.max(0, Math.min(MAX_LEVEL, hero.level));
		final int ticks = this.learned[ally ? 0 : 1][level];
		if ((ticks > 0) && (at >= 0) && ((ticks * perTick) >= MIN_LEARNED_SECONDS)) {
			final float left = (ticks - (tick - this.deathTicks[at])) * perTick;
			if (left > 0) {
				slot.reviveSeconds = Math.round(left);
				slot.approximate = true;
			}
		}
	}

	/** The countdown of a timer window that names the hero, or else its player when the player has one hero. */
	private float timerSeconds(final Source source, final Hero hero) {
		final int timers = source.timerCount();
		if (timers == 0) {
			return -1;
		}
		for (int i = 0; i < timers; i++) {
			if (names(source.timerTitle(i), hero.name)) {
				return source.timerSeconds(i);
			}
		}
		final String player = source.playerName(hero.player);
		if (ownHeroCount(source, hero.player) == 1) {
			for (int i = 0; i < timers; i++) {
				if (names(source.timerTitle(i), player)) {
					return source.timerSeconds(i);
				}
			}
		}
		return -1;
	}

	private int ownHeroCount(final Source source, final int player) {
		int count = 0;
		final int heroes = source.heroCount(player);
		for (int i = 0; i < heroes; i++) {
			if (source.hero(player, i, this.counting)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * Whether the title holds the name as a word of its own, ignoring the colour codes and the case; an empty name
	 * names nothing.
	 */
	static boolean names(final String title, final String name) {
		if ((title == null) || (name == null) || name.trim().isEmpty()) {
			return false;
		}
		final String clean = stripColors(title).toLowerCase(java.util.Locale.ROOT);
		final String wanted = stripColors(name).trim().toLowerCase(java.util.Locale.ROOT);
		if (wanted.isEmpty()) {
			return false;
		}
		int from = 0;
		while (true) {
			final int at = clean.indexOf(wanted, from);
			if (at < 0) {
				return false;
			}
			final int end = at + wanted.length();
			final boolean before = (at == 0) || !Character.isLetterOrDigit(clean.charAt(at - 1));
			final boolean after = (end == clean.length()) || !Character.isLetterOrDigit(clean.charAt(end));
			if (before && after) {
				return true;
			}
			from = at + 1;
		}
	}

	/** Takes the |cAARRGGBB ... |r colour codes out of a game text. */
	static String stripColors(final String text) {
		if (text.indexOf('|') < 0) {
			return text;
		}
		final StringBuilder out = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			final char c = text.charAt(i);
			if (c == '|' && (i + 1) < text.length()) {
				final char next = text.charAt(i + 1);
				if (((next == 'c') || (next == 'C')) && ((i + 10) <= text.length())) {
					i += 9;
					continue;
				}
				if ((next == 'r') || (next == 'R')) {
					i += 1;
					continue;
				}
			}
			out.append(c);
		}
		return out.toString();
	}
}
