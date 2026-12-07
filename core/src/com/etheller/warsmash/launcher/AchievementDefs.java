package com.etheller.warsmash.launcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.etheller.warsmash.datasources.DataSource;

/**
 * The achievements the game data defines: its chapters and campaigns with their missions, and the list of achievements
 * with the rule of each (a campaign or chapter won at a difficulty, or a number of wins). They are read from the game's
 * own file when the launcher starts and are never kept in the project; what is ours is only which rule an id falls
 * under ({@link AchievementRules}) and the reward portrait of an id ({@link #rewardPortrait}).
 */
public final class AchievementDefs {
	public static final String TYPE_CAMPAIGN = "campaign";
	public static final String TYPE_CHAPTER = "chapter";
	public static final String TYPE_MELEE = "melee";
	public static final String TYPE_IGR = "igr";
	public static final String TYPE_TOURNAMENT = "tournament";
	/** Where the game data keeps the list. */
	public static final String PATH = "achievement\\achievements.json";
	/** What a portrait number says when an achievement has no reward portrait. */
	public static final int NO_PORTRAIT = -1;

	/** One achievement. */
	public static final class Def {
		public final int id;
		public final String type;
		public final String subtype;
		/** The difficulties a campaign or chapter may be won at (any of them); empty for the wins. */
		public final List<String> difficulties;
		/** The wins a series asks for; 0 for a campaign or chapter. */
		public final int requiredWins;
		/** The reward portrait the list gives itself, or {@link #NO_PORTRAIT} when the id's own rule is to be used. */
		final int portrait;

		Def(final int id, final String type, final String subtype, final List<String> difficulties,
				final int requiredWins, final int portrait) {
			this.id = id;
			this.type = type;
			this.subtype = subtype;
			this.difficulties = Collections.unmodifiableList(difficulties);
			this.requiredWins = requiredWins;
			this.portrait = portrait;
		}
	}

	private final Map<Integer, Def> defs = new TreeMap<>();
	/** Chapter id to the number of missions the list gives it. */
	private final Map<String, Integer> chapterMissions = new LinkedHashMap<>();
	/** Chapter id to the maps the list gives it, in the list's order. */
	private final Map<String, List<String>> chapterMaps = new LinkedHashMap<>();
	/** Chapter id to the glue string key of its title. */
	private final Map<String, String> chapterTexts = new LinkedHashMap<>();
	/** Campaign id to its chapter ids. */
	private final Map<String, List<String>> campaignChapters = new LinkedHashMap<>();

	private AchievementDefs() {
	}

	/**
	 * Reads the list the game data holds, or returns null when the data has none (the data of the first game has no
	 * achievements) or it cannot be read.
	 */
	public static AchievementDefs load(final DataSource data) {
		if (data == null) {
			return null;
		}
		try {
			if (!data.has(PATH)) {
				return null;
			}
			final ByteBuffer bytes = data.read(PATH);
			if (bytes == null) {
				return null;
			}
			final byte[] copy = new byte[bytes.remaining()];
			bytes.get(copy);
			return parse(new String(copy, StandardCharsets.UTF_8));
		}
		catch (final IOException | RuntimeException e) {
			LauncherLog.w("Unable to read the achievements of the game data", e);
			return null;
		}
	}

	/**
	 * The list the engine carries, for game data that has none. It names no map, so the missions of a chapter are the
	 * ones the campaign list of the game data has; the texts come from the game data and the launcher.
	 */
	public static AchievementDefs classic() {
		final AchievementDefs list = new AchievementDefs();
		final String[][] chapterTable = { { "Tutorial", "CAMP_TUTORIAL_HEADER" },
				{ "Human", "CAMP_HUMAN_HEADER" }, { "Undead", "CAMP_UNDEAD_HEADER" }, { "Orc", "CAMP_ORC_HEADER" },
			{ "NightElf", "CAMP_NIGHTELF_HEADER" }, { "NightElfEx", "CAMP_NIGHTELFEX_HEADER" },
			{ "HumanEx", "CAMP_HUMANEX_HEADER" }, { "UndeadEx", "CAMP_UNDEADEX_HEADER" },
			{ "OrcEx", "CAMP_ORCEX_HEADER" } };
		final String[][] campaignTable = { { "ROC", "Tutorial", "Human", "Undead", "Orc", "NightElf" },
			{ "TFT", "NightElfEx", "HumanEx", "UndeadEx" }, { "FOD", "OrcEx" },
			{ "TFTFull", "NightElfEx", "HumanEx", "UndeadEx", "OrcEx" } };
		final String[] races = { "Human", "Orc", "Undead", "NightElf", "Random" };
		final String[] races_ALT = { "Human", "Orc", "NightElf", "Undead", "Random" };
		final int[] winsA = { 5, 20, 75, 200, 500, 1000 };
		final int[] winsB = { 25, 250, 500, 1500 };
		final int[] winsC = { 25, 150, 350, 750, 1500 };
		final int[] winsIgr = { 5, 10, 20, 40, 80, 100 };
		final int[] winsTournament = { 10, 75, 150, 250, 500 };
		for (final String[] chapter : chapterTable) {
			list.chapterMissions.put(chapter[0], 0);
			list.chapterMaps.put(chapter[0], new ArrayList<String>());
			list.chapterTexts.put(chapter[0], chapter[1]);
		}
		for (final String[] campaign : campaignTable) {
			final List<String> chapters = new ArrayList<>();
			for (int i = 1; i < campaign.length; i++) {
				chapters.add(campaign[i]);
			}
			list.campaignChapters.put(campaign[0], chapters);
		}
		int id = 1;
		for (final String campaign : new String[] { "ROC", "TFT", "FOD" }) {
			id = list.addPair(id, TYPE_CAMPAIGN, campaign);
		}
		for (final String chapter : new String[] { "Tutorial", "Human", "Undead", "Orc", "NightElf", "NightElfEx",
				"HumanEx", "UndeadEx" }) {
			id = list.addPair(id, TYPE_CHAPTER, chapter);
		}
		id = list.addWins(id, TYPE_MELEE, races, winsA);
		for (final String chapter : new String[] { "Tutorial", "Human", "Undead", "Orc", "NightElf" }) {
			id = list.addPair(id, TYPE_CHAPTER, chapter);
		}
		id = list.addPair(id, TYPE_CAMPAIGN, "ROC");
		for (final String chapter : new String[] { "NightElfEx", "HumanEx", "UndeadEx" }) {
			id = list.addPair(id, TYPE_CHAPTER, chapter);
		}
		id = list.addPair(id, TYPE_CAMPAIGN, "FOD");
		id = list.addPair(id, TYPE_CAMPAIGN, "TFTFull");
		id = list.addWins(id, TYPE_MELEE, races, winsA);
		id = list.addWins(id, TYPE_IGR, new String[] { "Igr" }, winsIgr);
		id = list.addWins(id, TYPE_MELEE, races_ALT, winsB);
		id = list.addWins(id, TYPE_MELEE, races_ALT, winsC);
		id = list.addWins(id, TYPE_TOURNAMENT, new String[] { "Tournament" }, winsTournament);
		list.addWins(id, TYPE_TOURNAMENT, new String[] { "Tournament" }, winsTournament);
		return list;
	}

	private int addPair(final int firstId, final String type, final String subtype) {
		this.defs.put(firstId, new Def(firstId, type, subtype, new ArrayList<>(Collections.singletonList("any")), 0,
				NO_PORTRAIT));
		this.defs.put(firstId + 1, new Def(firstId + 1, type, subtype,
				new ArrayList<>(Collections.singletonList("hard")), 0, NO_PORTRAIT));
		return firstId + 2;
	}

	private int addWins(final int firstId, final String type, final String[] subtypes, final int[] wins) {
		int id = firstId;
		for (final String subtype : subtypes) {
			for (final int required : wins) {
				this.defs.put(id, new Def(id, type, subtype, new ArrayList<String>(), required, NO_PORTRAIT));
				id++;
			}
		}
		return id;
	}
	/**
	 * The list as a game without The Frozen Throne has it: the achievements of the expansion's campaigns, chapters and
	 * melee series are not defined.
	 */
	public AchievementDefs withoutExpansion() {
		final AchievementDefs kept = new AchievementDefs();
		for (final Def def : this.defs.values()) {
			if (!AchievementRules.isExpansion(def)) {
				kept.defs.put(def.id, def);
			}
		}
		for (final Map.Entry<String, Integer> chapter : this.chapterMissions.entrySet()) {
			if (!AchievementRules.isExpansionChapter(chapter.getKey())) {
				kept.chapterMissions.put(chapter.getKey(), chapter.getValue());
				kept.chapterMaps.put(chapter.getKey(), this.chapterMaps.get(chapter.getKey()));
				kept.chapterTexts.put(chapter.getKey(), this.chapterTexts.get(chapter.getKey()));
			}
		}
		for (final Map.Entry<String, List<String>> campaign : this.campaignChapters.entrySet()) {
			if (!AchievementRules.isExpansionCampaign(campaign.getKey())) {
				kept.campaignChapters.put(campaign.getKey(), campaign.getValue());
			}
		}
		return kept;
	}

	/** The definitions a text holds, or null when it is no list of achievements. */
	public static AchievementDefs parse(final String text) {
		try {
			final JsonValue root = new JsonReader().parse(text);
			if ((root == null) || !root.has("achievementList")) {
				return null;
			}
			final AchievementDefs defs = new AchievementDefs();
			for (JsonValue chapter = childOf(root, "chapterList"); chapter != null; chapter = chapter.next) {
				final JsonValue missions = chapter.get("missionList");
				defs.chapterMissions.put(chapter.getString("id", ""), missions == null ? 0 : missions.size);
				final List<String> maps = new ArrayList<>();
				for (JsonValue mission = missions == null ? null : missions.child; mission != null;
						mission = mission.next) {
					maps.add(mission.getString("map", ""));
				}
				defs.chapterMaps.put(chapter.getString("id", ""), maps);
				defs.chapterTexts.put(chapter.getString("id", ""), chapter.getString("text", ""));
			}
			for (JsonValue campaign = childOf(root, "campaignList"); campaign != null; campaign = campaign.next) {
				final List<String> chapters = new ArrayList<>();
				for (JsonValue chapter = childOf(campaign, "chapterList"); chapter != null; chapter = chapter.next) {
					chapters.add(chapter.asString());
				}
				defs.campaignChapters.put(campaign.getString("id", ""), chapters);
			}
			for (JsonValue entry = childOf(root, "achievementList"); entry != null; entry = entry.next) {
				final int id = entry.getInt("id", 0);
				// The list repeats an id here and there; the first definition stands.
				if ((id <= 0) || defs.defs.containsKey(id)) {
					continue;
				}
				final List<String> difficulties = new ArrayList<>();
				for (JsonValue difficulty = childOf(entry, "difficulty"); difficulty != null;
						difficulty = difficulty.next) {
					difficulties.add(difficulty.asString().toLowerCase(java.util.Locale.ROOT));
				}
				defs.defs.put(id, new Def(id, entry.getString("type", ""), entry.getString("subtype", ""), difficulties,
						entry.getInt("requiredWins", 0), entry.getInt("portrait", NO_PORTRAIT)));
			}
			return defs.defs.isEmpty() ? null : defs;
		}
		catch (final RuntimeException e) {
			return null;
		}
	}

	private static JsonValue childOf(final JsonValue json, final String name) {
		final JsonValue value = json.get(name);
		return value == null ? null : value.child;
	}

	/** Every definition, by id. */
	public List<Def> all() {
		return Collections.unmodifiableList(new ArrayList<>(this.defs.values()));
	}

	public Def get(final int id) {
		return this.defs.get(id);
	}

	public int size() {
		return this.defs.size();
	}

	/** The missions the list gives a chapter, 0 for an unknown chapter. */
	public int missionCount(final String chapter) {
		final Integer count = this.chapterMissions.get(chapter);
		return count == null ? 0 : count;
	}

	/** The maps the list gives a chapter, in its order; none for an unknown chapter. */
	public List<String> chapterMaps(final String chapter) {
		final List<String> maps = this.chapterMaps.get(chapter);
		return maps == null ? Collections.<String>emptyList() : Collections.unmodifiableList(maps);
	}

	/** The glue string key the list gives a chapter's title, empty for an unknown chapter. */
	public String chapterText(final String chapter) {
		final String text = this.chapterTexts.get(chapter);
		return text == null ? "" : text;
	}

	/** The chapters of a campaign, in the list's order. */
	public List<String> chaptersOf(final String campaign) {
		final List<String> chapters = this.campaignChapters.get(campaign);
		return chapters == null ? Collections.<String>emptyList() : Collections.unmodifiableList(chapters);
	}

	/** An earlier definition of a rule the list made again later: it shows nothing of its own. */
	public boolean isHidden(final int id) {
		return AchievementRules.twinOf(id) != AchievementRules.NONE;
	}

	/** How many achievements the profile shows: the defined ones without the repeated ones. */
	public int visibleCount() {
		int count = 0;
		for (final Integer id : this.defs.keySet()) {
			if (!isHidden(id)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * The profile portrait an achievement unlocks, as the Reforged portrait number (from 1, as in {@code r:17}), or
	 * {@link #NO_PORTRAIT} for an id that is not defined or has none. A definition that names its portrait is taken
	 * as it says; otherwise the id's place in the list gives it.
	 */
	public int rewardPortrait(final int id) {
		final Def def = this.defs.get(id);
		if (def == null) {
			return NO_PORTRAIT;
		}
		return def.portrait > 0 ? def.portrait : AchievementRules.portraitOf(id);
	}
}
