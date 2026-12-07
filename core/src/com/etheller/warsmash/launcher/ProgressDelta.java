package com.etheller.warsmash.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What one game added to a profile: the experience and the level, the mastery points of the mission and the tier of its
 * campaign, and the achievements it unlocked. Worked out from the progress before the game and the one after it, so
 * that the pages only show it.
 */
public final class ProgressDelta {
	/** The notices shown one by one; the ones after them are told in a single notice. */
	public static final int SHOWN_SINGLY = 3;

	/** One notice of the strip at the top: a campaign's new tier, a new level, or an unlocked achievement. */
	public static final class Toast {
		public static final int RANK = 0;
		public static final int LEVEL = 1;
		public static final int ACHIEVEMENT = 2;

		public final int kind;
		/** The campaign's key of a tier notice, else empty. */
		public final String campaign;
		/** The new tier, the new level or the achievement's id. */
		public final int value;

		public Toast(final int kind, final String campaign, final int value) {
			this.kind = kind;
			this.campaign = campaign == null ? "" : campaign;
			this.value = value;
		}

		public String encode() {
			switch (this.kind) {
			case RANK:
				return "rank:" + this.value + ":" + this.campaign;
			case LEVEL:
				return "level:" + this.value;
			default:
				return "ach:" + this.value;
			}
		}

		/** The notice a text tells, or null for one that is damaged. */
		public static Toast parse(final String text) {
			if (text == null) {
				return null;
			}
			try {
				if (text.startsWith("rank:")) {
					final int split = text.indexOf(':', 5);
					return split < 0 ? null
							: new Toast(RANK, text.substring(split + 1), Integer.parseInt(text.substring(5, split)));
				}
				if (text.startsWith("level:")) {
					return new Toast(LEVEL, "", Integer.parseInt(text.substring(6)));
				}
				if (text.startsWith("ach:")) {
					return new Toast(ACHIEVEMENT, "", Integer.parseInt(text.substring(4)));
				}
			}
			catch (final NumberFormatException e) {
				return null;
			}
			return null;
		}
	}

	public final long xpGain;
	public final int levelBefore;
	public final int levelAfter;
	/** The experience into the level before, and into the level after, which needs {@link #neededAfter}. */
	public final long intoBefore;
	public final long intoAfter;
	public final long neededBefore;
	public final long neededAfter;
	/** The mission the game raised the points of, or empty for a game that is no campaign victory. */
	public final String missionKey;
	/** The campaign of that mission, {@code edition:section}, or empty. */
	public final String campaignKey;
	/** The mastery points the mission gained, rounded. */
	public final int masteryGain;
	public final int tierBefore;
	public final int tierAfter;
	/** The ids of the achievements unlocked, in the order of the unlock. */
	public final List<Integer> achievements;

	private ProgressDelta(final ProfileProgress before, final ProfileProgress after, final String missionKey,
			final double points, final List<Integer> achievements) {
		this.xpGain = after.xp - before.xp;
		this.levelBefore = before.level.level;
		this.levelAfter = after.level.level;
		this.intoBefore = before.level.into;
		this.intoAfter = after.level.into;
		this.neededBefore = before.level.needed;
		this.neededAfter = after.level.needed;
		this.missionKey = missionKey;
		this.campaignKey = missionKey.isEmpty() ? "" : ProfileGame.campaignOf(missionKey);
		this.masteryGain = (int) Math.round(points);
		this.tierBefore = tierOf(before, this.campaignKey);
		this.tierAfter = tierOf(after, this.campaignKey);
		this.achievements = achievements;
	}

	private static int tierOf(final ProfileProgress progress, final String campaignKey) {
		final ProfileProgress.Campaign campaign = campaignKey.isEmpty() ? null : progress.campaigns.get(campaignKey);
		return campaign == null ? 0 : campaign.tier;
	}

	/**
	 * What the progress {@code after} has over the progress {@code before}. The achievements are taken from the
	 * progress that was unlocked in it and not in the earlier one (the hidden ones of {@code defs} left out), ordered by the time and game that unlocked them.
	 */
	public static ProgressDelta between(final ProfileProgress before, final ProfileProgress after,
			final AchievementDefs defs) {
		String mission = "";
		double gained = 0;
		for (final Map.Entry<String, CampaignMastery.Mission> entry : after.missions.entrySet()) {
			final CampaignMastery.Mission earlier = before.missions.get(entry.getKey());
			final double gain = entry.getValue().points - (earlier == null ? 0 : earlier.points);
			if (gain > gained) {
				gained = gain;
				mission = entry.getKey();
			}
		}
		final List<Integer> unlocked = new ArrayList<>();
		for (final String id : after.achievements.keySet()) {
			if (!before.achievements.containsKey(id) && (parse(id) >= 0) && ((defs == null) || !defs.isHidden(parse(id)))) {
				unlocked.add(parse(id));
			}
		}
		unlocked.sort((a, b) -> {
			final int byTime = Long.compare(after.unlockTime(a), after.unlockTime(b));
			if (byTime != 0) {
				return byTime;
			}
			final int byGame = Integer.compare(after.unlockGame(a), after.unlockGame(b));
			return byGame != 0 ? byGame : Integer.compare(a, b);
		});
		return new ProgressDelta(before, after, mission, gained, unlocked);
	}

	private static int parse(final String id) {
		try {
			return Integer.parseInt(id);
		}
		catch (final NumberFormatException e) {
			return -1;
		}
	}

	public boolean rankedUp() {
		return this.tierAfter > this.tierBefore;
	}

	public boolean leveledUp() {
		return this.levelAfter > this.levelBefore;
	}

	/** The share of the level bar the experience from before the game fills; 0 after a level was gained. */
	public float barBase() {
		if (leveledUp()) {
			return 0;
		}
		return this.neededAfter <= 0 ? 1 : (float) this.intoBefore / this.neededAfter;
	}

	/** The share of the level bar this game's experience adds, cut at the bar's end. */
	public float barGain() {
		if (this.neededAfter <= 0) {
			return 0;
		}
		final float end = (float) this.intoAfter / this.neededAfter;
		return Math.max(0, Math.min(1, end) - barBase());
	}

	/** The notices of this game in the order they are shown: the new tier, the new level, then the achievements. */
	public List<Toast> toasts() {
		final List<Toast> list = new ArrayList<>();
		if (rankedUp()) {
			list.add(new Toast(Toast.RANK, this.campaignKey, this.tierAfter));
		}
		if (leveledUp()) {
			list.add(new Toast(Toast.LEVEL, "", this.levelAfter));
		}
		for (final int id : this.achievements) {
			list.add(new Toast(Toast.ACHIEVEMENT, "", id));
		}
		return list;
	}
}
