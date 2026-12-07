package com.etheller.warsmash.launcher;

import java.util.List;

/**
 * The profile's account level, which grows with the experience its games give. The formulas are plain functions of
 * the game, so that the progress of a profile can be worked out again from its match log at any time.
 */
public final class AccountXp {
	public static final int MAX_LEVEL = 50;
	/** Games shorter than this give nothing. */
	public static final double MIN_MINUTES = 3;
	/** A player who gives fewer commands per minute than this was away. */
	public static final double MIN_ACTIONS_PER_MINUTE = 5;
	/** The games of one day that give the full amount, and the games after them that give half. */
	public static final int FULL_GAMES_PER_DAY = 8;
	public static final int HALF_GAMES_PER_DAY = 16;
	/** Games of the older statistics have no length or opponent, so they give a fixed amount. */
	public static final int LEGACY_VICTORY = 50;
	public static final int LEGACY_DEFEAT = 20;
	/** A mission gives experience for this many victories at each difficulty. */
	public static final int CAMPAIGN_XP_WINS = 3;
	private static final double CAMPAIGN_BASE = 60;

	/** Where an experience total puts the account. */
	public static final class Level {
		public final int level;
		/** The experience gained since the level began. */
		public final long into;
		/** The experience the level needs, 0 at the highest level. */
		public final long needed;

		Level(final int level, final long into, final long needed) {
			this.level = level;
			this.into = into;
			this.needed = needed;
		}
	}

	private AccountXp() {
	}

	/** The experience that takes the account from {@code level} to the next. */
	public static long toNext(final int level) {
		return 300 + (50L * (level - 1));
	}

	public static Level levelOf(final long totalXp) {
		long left = Math.max(0, totalXp);
		int level = 1;
		while ((level < MAX_LEVEL) && (left >= toNext(level))) {
			left -= toNext(level);
			level++;
		}
		return new Level(level, level < MAX_LEVEL ? left : 0, level < MAX_LEVEL ? toNext(level) : 0);
	}

	/** The experience that reaches the highest level. */
	public static long totalForMaxLevel() {
		long total = 0;
		for (int level = 1; level < MAX_LEVEL; level++) {
			total += toNext(level);
		}
		return total;
	}

	static double resultBase(final String result) {
		switch (result) {
		case "victory":
			return 100;
		case "tie":
			return 50;
		case "defeat":
			return 35;
		default:
			return 0;
		}
	}

	/** The weight of one opponent for the experience: "ai:easy", "ai:normal", "ai:insane" or "human". */
	static double opponentFactor(final String opponent) {
		switch (opponent) {
		case "ai:easy":
			return 0.5;
		case "ai:insane":
			return 1.5;
		case "human":
			return 1.25;
		default:
			return 1.0;
		}
	}

	/** The weight of one opponent for the wins that raise the player's icon. */
	public static double opponentWinWeight(final String opponent) {
		switch (opponent) {
		case "ai:easy":
			return 0.25;
		case "ai:insane":
		case "human":
			return 1.0;
		default:
			return 0.5;
		}
	}

	static double mean(final List<String> opponents, final boolean forIcon) {
		if (opponents.isEmpty()) {
			return forIcon ? 0.5 : 1.0;
		}
		double sum = 0;
		for (final String opponent : opponents) {
			sum += forIcon ? opponentWinWeight(opponent) : opponentFactor(opponent);
		}
		return sum / opponents.size();
	}

	/** The share of the day's full amount that the game after {@code gamesToday} others of that day gives. */
	static double dailyFactor(final int gamesToday) {
		if (gamesToday < FULL_GAMES_PER_DAY) {
			return 1.0;
		}
		return gamesToday < HALF_GAMES_PER_DAY ? 0.5 : 0.1;
	}

	/**
	 * The experience of a melee or custom game.
	 *
	 * @param gamesToday the games of the same day that gave experience before this one
	 */
	public static long matchXp(final String result, final double minutes, final List<String> opponents,
			final boolean customKind, final int gamesToday) {
		final double base = resultBase(result);
		if ((base <= 0) || (minutes < MIN_MINUTES)) {
			return 0;
		}
		final double length = Math.max(0.25, Math.min(1.5, minutes / 12.0));
		final double opponent = mean(opponents, false) * Math.min(1.4, 1 + (0.1 * (opponents.size() - 1)));
		final double kind = customKind ? 0.75 : 1.0;
		return Math.round(base * length * opponent * kind * dailyFactor(gamesToday));
	}

	/**
	 * What a melee or custom game's experience was made of, for its tip: {@code {result base, length factor, opponent
	 * factor, kind factor, day factor}}, the day factor being the one of the daily limits that fits the experience the
	 * game gave. Null for a game that gave none.
	 */
	public static double[] matchBreakdown(final String result, final double minutes, final List<String> opponents,
			final boolean customKind, final long xp) {
		final double base = resultBase(result);
		if ((xp <= 0) || (base <= 0) || (minutes < MIN_MINUTES)) {
			return null;
		}
		final double length = Math.max(0.25, Math.min(1.5, minutes / 12.0));
		final double opponent = mean(opponents, false) * Math.min(1.4, 1 + (0.1 * (opponents.size() - 1)));
		final double kind = customKind ? 0.75 : 1.0;
		final double full = base * length * opponent * kind;
		double day = 1.0;
		double gap = Double.MAX_VALUE;
		for (final double candidate : new double[] { 1.0, 0.5, 0.1 }) {
			final double off = Math.abs(xp - Math.round(full * candidate));
			if (off < gap) {
				gap = off;
				day = candidate;
			}
		}
		return new double[] { base, length, opponent, kind, day };
	}

	/**
	 * What a mission victory's experience was made of: {@code {base, difficulty factor, performance factor}}; null for
	 * one that gave none.
	 */
	public static double[] campaignBreakdown(final double difficultyFactor, final long xp) {
		if ((xp <= 0) || (difficultyFactor <= 0)) {
			return null;
		}
		return new double[] { CAMPAIGN_BASE, difficultyFactor, xp / (CAMPAIGN_BASE * difficultyFactor) };
	}

	/** The experience of a mission victory, {@code winsBefore} being the victories at that difficulty so far. */
	public static long campaignXp(final double difficultyFactor, final double q, final int winsBefore) {
		if (winsBefore >= CAMPAIGN_XP_WINS) {
			return 0;
		}
		return Math.round(CAMPAIGN_BASE * difficultyFactor * q);
	}
}
