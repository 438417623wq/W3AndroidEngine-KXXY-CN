package com.etheller.warsmash.launcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A profile's log of the games it played: one tab separated line per game, only ever appended to. The first line
 * names the version, the second the columns; a reader finds the columns by their names, so a later version may add
 * columns (an older reader ignores them, a newer one finds them empty in the older lines). A line that is cut short
 * or does not make sense is skipped, so a crash in the middle of a write costs that one game and nothing else.
 */
public final class MatchLog {
	public static final String FILE = "matches.tsv";
	private static final String STATS_FILE = "stats";
	public static final int VERSION = 4;
	private static final String VERSION_LINE = "#v" + VERSION;
	private static final String COLUMNS_MARK = "#columns";
	/** The columns of this version, in the order they are written. */
	static final String[] COLUMNS = { "time", "source", "result", "race", "map", "mapName", "campaign",
			"customCampaign", "seconds", "difficulty", "totalScore", "heroScore", "unitScore", "resourceScore",
			"flags", "kind", "mapKey", "mapHash", "opponents", "actions", "replay", "chosenRace", "heroesKilled",
			"unitsKilled", "unitsTrained", "structuresBuilt", "structuresRazed", "team", "color" };
	/** The flag of a game taken over from the older statistics, which have no more than a result and a race. */
	public static final String FLAG_LEGACY = "legacy";
	/** A cheat code took effect in the game. */
	public static final String FLAG_CHEAT = "cheat";
	/** The game was continued from a save the player loaded. */
	public static final String FLAG_SAVE_LOADED = "saveLoaded";
	/** The player watched the game. */
	public static final String FLAG_OBSERVER = "observer";
	/** A replay file was kept; its name is in the replay column. */
	public static final String FLAG_REPLAY = "replay";
	private static final int NONE = -1;

	/** One game. A number the log has no value of is {@link #NONE}. */
	public static final class Match {
		public long time;
		public String source = "";
		public String result = "";
		public int race;
		public String map = "";
		public String mapName = "";
		public int campaign = NONE;
		public String customCampaign = "";
		public int seconds = NONE;
		public String difficulty = "";
		public int totalScore = NONE;
		public int heroScore = NONE;
		public int unitScore = NONE;
		public int resourceScore = NONE;
		/** Comma separated markers such as {@link MatchLog#FLAG_LEGACY}; empty for none. */
		public String flags = "";
		/** melee, custom, campaign or lan; empty in a game logged before the column was added. */
		public String kind = "";
		public String mapKey = "";
		public String mapHash = "";
		/** The opponents as {@link GameResult.Opponent#token()}, comma separated; empty for none or not told. */
		public String opponents = "";
		/** The player's actions in the game; {@link MatchLog#NONE} when not told. */
		public int actions = NONE;
		/** The replay file's name, without its folder; empty for none. */
		public String replay = "";
		/** The race the player chose in the lobby, 0 for Random; {@link MatchLog#NONE} when not told. */
		public int chosenRace = NONE;
		/** What the score screen counts of the player's doing; {@link MatchLog#NONE} when not told. */
		public int heroesKilled = NONE;
		public int unitsKilled = NONE;
		public int unitsTrained = NONE;
		public int structuresBuilt = NONE;
		public int structuresRazed = NONE;
		/** The player's own team and colour, from 0; {@link MatchLog#NONE} when not told. */
		public int team = NONE;
		public int color = NONE;

		public boolean legacy() {
			return hasFlag(FLAG_LEGACY);
		}

		public boolean hasFlag(final String flag) {
			return Arrays.asList(this.flags.split(",")).contains(flag);
		}

		/** The opponents of the game; a token that is not one is left out. */
		public List<GameResult.Opponent> opponentList() {
			final List<GameResult.Opponent> list = new ArrayList<>();
			if (!this.opponents.isEmpty()) {
				for (final String token : this.opponents.split(",")) {
					final GameResult.Opponent opponent = GameResult.Opponent.ofToken(token);
					if (opponent != null) {
						list.add(opponent);
					}
				}
			}
			return list;
		}

		public boolean hasScore() {
			return this.totalScore != NONE;
		}

		public static Match of(final GameResult result, final int race, final long time) {
			final Match match = new Match();
			match.time = time;
			match.source = text(result.source);
			match.result = text(result.result);
			match.race = race;
			match.map = text(result.map);
			match.mapName = text(result.mapName);
			match.campaign = result.campaign >= 0 ? result.campaign : NONE;
			match.customCampaign = text(result.customCampaign);
			match.seconds = result.score != null ? Math.max(0, result.seconds) : NONE;
			match.difficulty = text(result.difficulty);
			if (result.score != null) {
				match.totalScore = result.score.totalScore;
				match.heroScore = result.score.heroScore;
				match.unitScore = result.score.unitScore;
				match.resourceScore = result.score.resourceScore;
				match.heroesKilled = result.score.heroesKilled;
				match.unitsKilled = result.score.unitsKilled;
				match.unitsTrained = result.score.unitsTrained;
				match.structuresBuilt = result.score.structuresBuilt;
				match.structuresRazed = result.score.structuresRazed;
			}
			match.kind = text(result.kind);
			match.mapKey = text(result.mapKey);
			match.mapHash = text(result.mapHash);
			final StringBuilder others = new StringBuilder();
			for (final GameResult.Opponent opponent : result.opponents) {
				others.append(others.length() > 0 ? "," : "").append(opponent.token());
			}
			match.opponents = others.toString();
			match.actions = result.actions > 0 ? result.actions : NONE;
			match.chosenRace = result.chosenRace >= 0 ? result.chosenRace : NONE;
			match.team = result.team >= 0 ? result.team : NONE;
			match.color = result.color >= 0 ? result.color : NONE;
			final List<String> marks = new ArrayList<>();
			if (result.cheat) {
				marks.add(FLAG_CHEAT);
			}
			if (result.saveLoaded) {
				marks.add(FLAG_SAVE_LOADED);
			}
			if (result.observer) {
				marks.add(FLAG_OBSERVER);
			}
			final String replay = text(result.replay);
			if (!replay.isEmpty()) {
				marks.add(FLAG_REPLAY);
				match.replay = replay.substring(Math.max(replay.lastIndexOf('/'), replay.lastIndexOf('\\')) + 1);
			}
			match.flags = String.join(",", marks);
			return match;
		}

		private static String text(final String text) {
			return text == null ? "" : text;
		}
	}

	private final File file;
	private final File stats;

	/** @param folder the profile's folder below the engine's Save folder */
	public MatchLog(final File folder) {
		this.file = new File(folder, FILE);
		this.stats = new File(folder, STATS_FILE);
	}

	public File file() {
		return this.file;
	}

	/** Adds a game. The older statistics are taken over first, so that they come before it. */
	public synchronized boolean append(final Match match) {
		migrate();
		return write(Arrays.asList(match));
	}

	/** Every readable game, in the order they were written. */
	public synchronized List<Match> read() {
		migrate();
		return parse(this.file);
	}

	/**
	 * Makes the log from the older statistics (a line of time, result and race each) when the profile has no log yet.
	 * Those games count as played with no score; the older file stays, as an older launcher still reads it.
	 */
	synchronized void migrate() {
		if (this.file.exists() || !this.stats.isFile()) {
			return;
		}
		final List<Match> old = new ArrayList<>();
		try {
			for (final String line : Files.readAllLines(this.stats.toPath(), StandardCharsets.UTF_8)) {
				final String[] parts = line.split("\t", -1);
				if (parts.length < 3) {
					continue;
				}
				try {
					final Match match = new Match();
					match.time = Long.parseLong(parts[0]);
					match.source = "custom";
					match.result = parts[1];
					match.race = Integer.parseInt(parts[2].trim());
					match.flags = FLAG_LEGACY;
					old.add(match);
				}
				catch (final NumberFormatException e) {
					// a cut or damaged line
				}
			}
		}
		catch (final IOException | RuntimeException e) {
			LauncherLog.w("Unable to read the statistics to take them over", e);
			return;
		}
		final StringBuilder text = new StringBuilder(header());
		for (final Match match : old) {
			text.append(format(match));
		}
		ProfileStorage.writeAtomically(this.file, text.toString().getBytes(StandardCharsets.UTF_8));
	}

	private boolean write(final List<Match> matches) {
		final StringBuilder text = new StringBuilder();
		boolean lineStart = true;
		try {
			if (this.file.isFile() && (this.file.length() > 0)) {
				lineStart = endsWithLineBreak(this.file);
			}
			else {
				text.append(header());
			}
			if (!lineStart) {
				// A write that was cut off leaves a line without its end; the new game must not join it.
				text.append('\n');
			}
			if (this.file.isFile() && (this.file.length() > 0) && !currentColumns(this.file)) {
				// A log written with fewer columns goes on with the columns of this version from here.
				text.append(columnsLine());
			}
			for (final Match match : matches) {
				text.append(format(match));
			}
			this.file.getParentFile().mkdirs();
			final byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
			// One write in append mode, so that the lines of a game are never mixed with others.
			try (OutputStream out = Files.newOutputStream(this.file.toPath(), StandardOpenOption.CREATE,
					StandardOpenOption.APPEND)) {
				out.write(bytes);
			}
			return true;
		}
		catch (final IOException | RuntimeException e) {
			LauncherLog.w("Unable to record the game in the match log", e);
			return false;
		}
	}

	private static boolean endsWithLineBreak(final File file) throws IOException {
		try (java.io.RandomAccessFile in = new java.io.RandomAccessFile(file, "r")) {
			in.seek(in.length() - 1);
			return in.read() == '\n';
		}
	}

	private static String header() {
		return VERSION_LINE + "\n" + columnsLine();
	}

	private static String columnsLine() {
		return COLUMNS_MARK + "\t" + String.join("\t", COLUMNS) + "\n";
	}

	/** Whether the last columns line of the file is the one of this version. */
	private static boolean currentColumns(final File file) throws IOException {
		String last = null;
		for (final String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
			if (line.startsWith(COLUMNS_MARK + "\t")) {
				last = line;
			}
		}
		return (last != null) && (last + "\n").equals(columnsLine());
	}

	static String format(final Match match) {
		final String[] values = { Long.toString(match.time), match.source, match.result, Integer.toString(match.race),
				match.map, match.mapName, number(match.campaign), match.customCampaign, number(match.seconds),
				match.difficulty, number(match.totalScore), number(match.heroScore), number(match.unitScore),
				number(match.resourceScore), match.flags, match.kind, match.mapKey, match.mapHash, match.opponents,
				number(match.actions), match.replay, number(match.chosenRace), number(match.heroesKilled),
				number(match.unitsKilled), number(match.unitsTrained), number(match.structuresBuilt),
				number(match.structuresRazed), number(match.team), number(match.color) };
		final StringBuilder line = new StringBuilder();
		for (int i = 0; i < values.length; i++) {
			if (i > 0) {
				line.append('\t');
			}
			line.append(escape(values[i]));
		}
		return line.append('\n').toString();
	}

	private static String number(final int value) {
		return value == NONE ? "" : Integer.toString(value);
	}

	static String escape(final String text) {
		final StringBuilder out = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			final char c = text.charAt(i);
			switch (c) {
			case '\\':
				out.append("\\\\");
				break;
			case '\t':
				out.append("\\t");
				break;
			case '\n':
				out.append("\\n");
				break;
			case '\r':
				out.append("\\r");
				break;
			default:
				out.append(c);
			}
		}
		return out.toString();
	}

	static String unescape(final String text) {
		if (text.indexOf('\\') < 0) {
			return text;
		}
		final StringBuilder out = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			final char c = text.charAt(i);
			if ((c == '\\') && (i + 1 < text.length())) {
				final char next = text.charAt(++i);
				out.append(next == 't' ? '\t' : next == 'n' ? '\n' : next == 'r' ? '\r' : next);
			}
			else {
				out.append(c);
			}
		}
		return out.toString();
	}

	static List<Match> parse(final File file) {
		if (!file.isFile()) {
			return new ArrayList<>();
		}
		final String text;
		try (InputStream in = Files.newInputStream(file.toPath())) {
			final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			final byte[] buffer = new byte[8192];
			int read;
			while ((read = in.read(buffer)) >= 0) {
				bytes.write(buffer, 0, read);
			}
			text = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
		}
		catch (final IOException | RuntimeException e) {
			LauncherLog.w("Unable to read the match log", e);
			return new ArrayList<>();
		}
		return parseText(text);
	}

	/** The games of a log's text; the one reader of the format. */
	static List<Match> parseText(final String text) {
		final List<Match> matches = new ArrayList<>();
		Map<String, Integer> columns = indexOf(COLUMNS);
		final String[] lines = text.split("\n", -1);
		// What follows the last line break is a line whose write was cut off.
		for (int i = 0; i < lines.length - 1; i++) {
			final String line = lines[i];
			if (line.isEmpty()) {
				continue;
			}
			if (line.charAt(0) == '#') {
				if (line.startsWith(COLUMNS_MARK + "\t")) {
					columns = indexOf(line.substring(COLUMNS_MARK.length() + 1).split("\t", -1));
				}
				continue;
			}
			final Match match = parseLine(line.split("\t", -1), columns);
			if (match != null) {
				matches.add(match);
			}
		}
		return matches;
	}

	private static Map<String, Integer> indexOf(final String[] names) {
		final Map<String, Integer> columns = new HashMap<>();
		for (int i = 0; i < names.length; i++) {
			columns.put(names[i], i);
		}
		return columns;
	}

	/** The game of a line, or null when the line is cut short or damaged. */
	private static Match parseLine(final String[] parts, final Map<String, Integer> columns) {
		// A line cut in the middle has fewer values than the columns it was written with.
		if (parts.length != columns.size()) {
			return null;
		}
		try {
			final Match match = new Match();
			match.time = Long.parseLong(value(parts, columns, "time"));
			match.source = value(parts, columns, "source");
			match.result = value(parts, columns, "result");
			if (match.result.isEmpty()) {
				return null;
			}
			match.race = number(parts, columns, "race", 0);
			match.map = value(parts, columns, "map");
			match.mapName = value(parts, columns, "mapName");
			match.campaign = number(parts, columns, "campaign");
			match.customCampaign = value(parts, columns, "customCampaign");
			match.seconds = number(parts, columns, "seconds");
			match.difficulty = value(parts, columns, "difficulty");
			match.totalScore = number(parts, columns, "totalScore");
			match.heroScore = number(parts, columns, "heroScore");
			match.unitScore = number(parts, columns, "unitScore");
			match.resourceScore = number(parts, columns, "resourceScore");
			match.flags = value(parts, columns, "flags");
			match.kind = value(parts, columns, "kind");
			match.mapKey = value(parts, columns, "mapKey");
			match.mapHash = value(parts, columns, "mapHash");
			match.opponents = value(parts, columns, "opponents");
			match.actions = number(parts, columns, "actions");
			match.replay = value(parts, columns, "replay");
			match.chosenRace = number(parts, columns, "chosenRace");
			match.heroesKilled = number(parts, columns, "heroesKilled");
			match.unitsKilled = number(parts, columns, "unitsKilled");
			match.unitsTrained = number(parts, columns, "unitsTrained");
			match.structuresBuilt = number(parts, columns, "structuresBuilt");
			match.structuresRazed = number(parts, columns, "structuresRazed");
			match.team = number(parts, columns, "team");
			match.color = number(parts, columns, "color");
			return match;
		}
		catch (final NumberFormatException e) {
			return null;
		}
	}

	private static String value(final String[] parts, final Map<String, Integer> columns, final String name) {
		final Integer index = columns.get(name);
		return (index == null) || (index >= parts.length) ? "" : unescape(parts[index]);
	}

	private static int number(final String[] parts, final Map<String, Integer> columns, final String name) {
		return number(parts, columns, name, NONE);
	}

	private static int number(final String[] parts, final Map<String, Integer> columns, final String name,
			final int fallback) {
		final String text = value(parts, columns, name);
		return text.isEmpty() ? fallback : Integer.parseInt(text);
	}
}
