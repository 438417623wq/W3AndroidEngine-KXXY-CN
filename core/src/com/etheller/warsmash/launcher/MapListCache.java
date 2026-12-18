package com.etheller.warsmash.launcher;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.Supplier;
import java.util.zip.CRC32;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.GameLanguage;
import com.etheller.warsmash.parsers.w3x.War3Map;
import com.etheller.warsmash.parsers.w3x.objectdata.Warcraft3MapObjectData;
import com.etheller.warsmash.parsers.w3x.w3i.War3MapW3i;
import com.etheller.warsmash.parsers.w3x.w3i.War3MapW3iFlags;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.units.custom.WTS;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.mapsetup.MapListContainer;

/**
 * The custom game list kept on disk between runs. The launcher and the engine's own menu keep and read the same
 * file, so a map is opened only once for both. The list is used while the map files are the same, by name, size and
 * time, and made again when a map was added, replaced or removed.
 */
public final class MapListCache {
	// 2: test maps are no longer listed, so lists kept by format 1 are made again.
	// 3: the header also holds a fingerprint of the map files, so added, removed and changed maps are noticed.
	// 4: maps that cannot be read in the player's own folders are kept with their reason.
	// 5: every map also holds the issue that keeps it from being played.
	// 6: a map whose script calls functions the game data lacks is held back too; the campaigns' maps are left out.
	// 7: every map also holds the size and time of its file, so only added or changed maps are opened again.
	private static final int FORMAT = 7;
	private static final int MAP_FOLDER_DEPTH = 8;
	private static final String SKIPPED = "!";
	/** Starts the second line of a kept list, which says what the list was made for. */
	private static final String IDENTITY = "=";

	/** Where the launcher and the engine keep the list; set by the platform before either reads it. */
	private static volatile File shared;

	/** Why a map of the player's own folders is not in the list. */
	public enum Problem {
		/** The file is not a map archive, or it is damaged. */
		UNREADABLE,
		/** The archive has no map information. */
		NO_INFORMATION
	}

	/** A map of the player's own folders that was left out of the list, and why. */
	public static final class Skipped {
		public final String path;
		public final Problem problem;

		Skipped(final String path, final Problem problem) {
			this.path = path;
			this.problem = problem;
		}
	}

	/** The maps of the list in their order, and the ones left out with a reason. */
	public static final class Listing {
		public final List<GameCatalog.MapEntry> maps;
		public final List<Skipped> skipped;
		/** What each map's file looked like when it was read, by path; a map without one is always read again. */
		final Map<String, String> stamps;

		Listing(final List<GameCatalog.MapEntry> maps, final List<Skipped> skipped) {
			this(maps, skipped, new HashMap<>());
		}

		Listing(final List<GameCatalog.MapEntry> maps, final List<Skipped> skipped, final Map<String, String> stamps) {
			this.maps = maps;
			this.skipped = skipped;
			this.stamps = stamps;
		}
	}

	private MapListCache() {
	}

	public static void setShared(final File file) {
		shared = file;
	}

	/** The file the launcher and the engine share, or null when the platform did not name one. */
	public static File shared() {
		return shared;
	}

	/**
	 * The list for the game data, read from the file while it is for the same data and map files, else made by
	 * opening the maps and kept again.
	 */
	public static Listing load(final File file, final DataTable ini, final DataSource data) {
		final String header = header(GameCatalog.dataKey(ini), ini);
		GameLanguage.useInGame(ini);
		Listing listing = read(file, header);
		if (listing == null) {
			listing = refresh(file, header, GameCatalog.dataKey(ini), ini, data);
		}
		return listing;
	}

	/**
	 * Makes the list again after the map files changed: a map whose file is as it was when the kept list was made is
	 * not opened, only the maps added or replaced are. The list is kept again.
	 */
	public static Listing refresh(final File file, final String header, final String dataKey, final DataTable ini,
			final DataSource data) {
		return refresh(file, header, dataKey, ini, data, () -> true);
	}

	static Listing refresh(File file, String header, String dataKey, DataTable ini, DataSource data, Supplier<Boolean> active) {
		checkActive(active);
		final String identity = identity(dataKey, ini);
		final Listing listing = scan(data, previous(file, identity), archiveStamp(ini), active);
		checkActive(active);
		write(file, header, identity, listing);
		return listing;
	}

	/** What a kept list must have been made for to be used in part: the format, the data sources and the language. */
	static String identity(final String dataKey, final DataTable ini) {
		return FORMAT + "|" + dataKey + "|" + GameLanguage.effective(ini);
	}

	static String header(final String dataKey, final DataTable ini) {
		return header(dataKey, ini, () -> true);
	}

	static String header(String dataKey, DataTable ini, Supplier<Boolean> active) {
		// The titles are read in the game's language, so a list kept for another language is made again.
		final String language = GameLanguage.mapFolder(GameLanguage.effective(ini)) == null ? ""
				: "|" + GameLanguage.effective(ini);
		return FORMAT + "|" + dataKey + "|" + fingerprint(ini, active) + language;
	}

	/**
	 * Tells when the maps of the game data may have changed without opening the data: the map files of the folder
	 * sources and the files the other sources are kept in, by name, size and time. Folder times are left out: a language or graphics pack
	 * changes them without touching any map, and an added, removed or renamed map shows in the file names.
	 */
	static String fingerprint(final DataTable ini) {
		return fingerprint(ini, () -> true);
	}

	private static void checkActive(Supplier<Boolean> active) {
		if (!active.get()) throw new CancellationException();
	}

	private static String fingerprint(DataTable ini, Supplier<Boolean> active) {
		final Element sources = ini.get("DataSources");
		final StringBuilder facts = new StringBuilder();
		for (int i = 0; (sources != null) && (i < sources.size()); i++) {
			checkActive(active);
			final String id = String.format(Locale.ROOT, "%02d", i);
			final String path = sources.getField("Path" + id);
			if ((path == null) || path.isEmpty()) {
				continue;
			}
			final File root = new File(path);
			final String type = sources.getField("Type" + id);
			facts.append('#').append(i).append('\n');
			if ("Folder".equals(type)) {
				addMapFacts(facts, root, "", 0, false, active);
			}
			else if (CustomContent.SOURCE_TYPE.equals(type)) {
				addMapFacts(facts, new File(root, "Maps"), "/Maps", 1, true, active);
			}
			else {
				addArchiveFacts(facts, root);
			}
		}
		return checksum(facts);
	}

	private static String checksum(final StringBuilder facts) {
		final CRC32 crc = new CRC32();
		crc.update(facts.toString().getBytes(StandardCharsets.UTF_8));
		return Long.toHexString(crc.getValue()) + "-" + facts.length();
	}

	private static void addArchiveFacts(final StringBuilder facts, final File root) {
		// A directory's own time changes with any file added beside the maps, so only a file source counts.
		if (root.isFile()) {
			addFileFacts(facts, root, "");
		}
		// A CASC storage is updated through its build information.
		addFileFacts(facts, new File(root, ".build.info"), ".build.info");
	}

	/**
	 * Tells when the game data other than the map folders changed: a map is read again then, since what its script
	 * calls is checked against that data.
	 */
	static String archiveStamp(final DataTable ini) {
		final Element sources = ini.get("DataSources");
		final StringBuilder facts = new StringBuilder();
		for (int i = 0; (sources != null) && (i < sources.size()); i++) {
			final String id = String.format(Locale.ROOT, "%02d", i);
			final String path = sources.getField("Path" + id);
			final String type = sources.getField("Type" + id);
			if ((path == null) || path.isEmpty() || "Folder".equals(type) || CustomContent.SOURCE_TYPE.equals(type)) {
				continue;
			}
			facts.append('#').append(i).append('\n');
			addArchiveFacts(facts, new File(path));
		}
		return checksum(facts);
	}

	private static void addFileFacts(final StringBuilder facts, final File file, final String name) {
		facts.append(name).append('\t').append(file.length()).append('\t').append(file.lastModified()).append('\n');
	}

	/**
	 * A folder source can hold maps in its root, in the folder of a game data layer and below Maps at any depth;
	 * nothing else is looked into, since the data folders hold tens of thousands of files.
	 */
	private static void addMapFacts(final StringBuilder facts, final File folder, final String name, final int depth,
			final boolean inMaps, Supplier<Boolean> active) {
		checkActive(active);
		final File[] children = folder.listFiles();
		if (children == null) {
			return;
		}
		Arrays.sort(children);
		for (final File child : children) {
			checkActive(active);
			final String leaf = child.getName();
			final String childName = name + "/" + leaf;
			final String lower = leaf.toLowerCase(Locale.ROOT);
			// Fetch type, length and timestamp together instead of three storage calls per map.
			if (lower.endsWith(".w3x") || lower.endsWith(".w3m")) {
				try {
					BasicFileAttributes attrs = Files.readAttributes(child.toPath(), BasicFileAttributes.class);
					if (!attrs.isDirectory()) {
						facts.append(childName).append('\t').append(attrs.size()).append('\t')
								.append(attrs.lastModifiedTime().toMillis()).append('\n');
						continue;
					}
				}
				catch (IOException | UnsupportedOperationException ignored) {
					if (!child.isDirectory()) {
						addFileFacts(facts, child, childName);
						continue;
					}
				}
			}
			else if (!child.isDirectory()) continue;
			if (MapListContainer.isListedMap(leaf)) addFileFacts(facts, child, childName);
			final boolean maps = leaf.equalsIgnoreCase("Maps");
			if (depth < MAP_FOLDER_DEPTH && (inMaps || maps || depth == 0)) {
				addMapFacts(facts, child, childName, depth + 1, inMaps || maps, active);
			}
		}
	}

	static Listing read(final File file, final String header) {
		return read(file, header, false);
	}

	/** The kept list made for what the header says, or, with the line of what it was made for, for the same data. */
	private static Listing read(final File file, final String expected, final boolean byIdentity) {
		if ((file == null) || !file.isFile()) {
			return null;
		}
		try {
			final List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
			final boolean hasIdentity = (lines.size() > 1) && lines.get(1).startsWith(IDENTITY);
			if (lines.isEmpty() || (byIdentity ? !(hasIdentity && lines.get(1).equals(IDENTITY + expected))
					: !lines.get(0).equals(expected))) {
				return null;
			}
			final List<GameCatalog.MapEntry> entries = new ArrayList<>();
			final List<Skipped> skipped = new ArrayList<>();
			final Map<String, String> stamps = new HashMap<>();
			for (int i = hasIdentity ? 2 : 1; i < lines.size(); i++) {
				final String[] parts = lines.get(i).split("\t", -1);
				if (((parts.length == 3) || (parts.length == 4)) && SKIPPED.equals(parts[0])) {
					skipped.add(new Skipped(parts[1], Problem.valueOf(parts[2])));
					if (parts.length == 4) {
						stamps.put(parts[1], parts[3]);
					}
				}
				else if ((parts.length == 5) || (parts.length == 6)) {
					entries.add(new GameCatalog.MapEntry(parts[0], Integer.parseInt(parts[1]), parts[2],
							"1".equals(parts[3]), MapIssue.valueOf(parts[4])));
					if (parts.length == 6) {
						stamps.put(parts[0], parts[5]);
					}
				}
			}
			return new Listing(entries, skipped, stamps);
		}
		catch (final IOException | RuntimeException e) {
			return null;
		}
	}

	static Listing previous(final File file, final String identity) {
		return read(file, identity, true);
	}

	static void write(final File file, final String header, final Listing listing) {
		write(file, header, null, listing);
	}

	static void write(final File file, final String header, final String identity, final Listing listing) {
		if (file == null) {
			return;
		}
		final StringBuilder text = new StringBuilder().append(header).append('\n');
		if (identity != null) {
			text.append(IDENTITY).append(identity).append('\n');
		}
		for (final GameCatalog.MapEntry entry : listing.maps) {
			text.append(entry.path).append('\t').append(entry.players).append('\t')
					.append(entry.name.replace('\t', ' ').replace('\n', ' ')).append('\t')
					.append(entry.melee ? '1' : '0').append('\t').append(entry.issue.name());
			appendStamp(text, listing, entry.path);
		}
		for (final Skipped skip : listing.skipped) {
			text.append(SKIPPED).append('\t').append(skip.path).append('\t').append(skip.problem.name());
			appendStamp(text, listing, skip.path);
		}
		// Written beside the file first, since the launcher and a game can write the list at the same time.
		final File partial = new File(file.getAbsoluteFile().getParentFile(),
				file.getName() + "." + Long.toHexString(System.nanoTime()));
		try {
			partial.getParentFile().mkdirs();
			Files.write(partial.toPath(), text.toString().getBytes(StandardCharsets.UTF_8));
			Files.move(partial.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
		catch (final IOException e) {
			LauncherLog.w("Unable to keep the map list", e);
			partial.delete();
		}
	}

	private static void appendStamp(final StringBuilder text, final Listing listing, final String path) {
		final String stamp = listing.stamps.get(path);
		if (stamp != null) {
			text.append('\t').append(stamp);
		}
		text.append('\n');
	}

	/** Whether a map lies in the folders of the player's own content, whose unreadable maps are reported. */
	static boolean isOwnMap(final String path) {
		final String lower = path.replace('/', '\\').toLowerCase(Locale.ROOT);
		return lower.startsWith("maps\\custom\\") || lower.startsWith("maps\\melee\\");
	}

	/** Opens the maps of the data as the engine's list does, ordered by players, then by name. */
	static Listing scan(final DataSource data) {
		return scan(data, null, "");
	}

	/**
	 * As {@link #scan(DataSource)}, but a map whose file is as {@code kept} found it is taken from there and not
	 * opened. A map is opened only to read its information, from its file and not from a copy in memory, and closed.
	 */
	static Listing scan(final DataSource data, final Listing kept, final String archiveStamp) {
		return scan(data, kept, archiveStamp, () -> true);
	}

	private static Listing scan(DataSource data, Listing kept, String archiveStamp, Supplier<Boolean> active) {
		checkActive(active);
		final List<GameCatalog.MapEntry> entries = new ArrayList<>();
		final List<Skipped> skipped = new ArrayList<>();
		final Map<String, String> stamps = new HashMap<>();
		final Map<String, GameCatalog.MapEntry> keptEntries = new HashMap<>();
		final Map<String, Skipped> keptSkipped = new HashMap<>();
		if (kept != null) {
			for (final GameCatalog.MapEntry entry : kept.maps) {
				keptEntries.put(entry.path, entry);
			}
			for (final Skipped skip : kept.skipped) {
				keptSkipped.put(skip.path, skip);
			}
		}
		final Set<String> seen = new HashSet<>();
		final Set<String> campaignMaps = DataContentCheck.campaignMapFiles(data);
		for (final String path : MapListContainer.listedMaps(data)) {
			checkActive(active);
			if (campaignMaps.contains(path.replace('/', '\\').toLowerCase(Locale.ROOT))) {
				continue;
			}
			// Several data sources can list the same file, also spelled with other case or separators.
			if (!seen.add(path.replace('\\', '/').toLowerCase(Locale.ROOT))) {
				continue;
			}
			final String stamp = stampOf(data, path, archiveStamp);
			stamps.put(path, stamp);
			if ((kept != null) && stamp.equals(kept.stamps.get(path))) {
				final GameCatalog.MapEntry entry = keptEntries.get(path);
				if (entry != null) {
					entries.add(entry);
					continue;
				}
				final Skipped skip = keptSkipped.get(path);
				if (skip != null) {
					skipped.add(skip);
					continue;
				}
			}
			Problem problem = Problem.UNREADABLE;
			War3Map map = null;
			try {
				map = War3Map.openForListing(data, path);
				problem = Problem.NO_INFORMATION;
				final War3MapW3i info = map.readMapInformation();
				final WTS wts = Warcraft3MapObjectData.loadWTS(map);
				entries.add(new GameCatalog.MapEntry(path, info.getPlayers().size(),
						GameCatalog.trigStr(wts, info.getName()), info.hasFlag(War3MapW3iFlags.MELEE_MAP),
						MapIssue.of(map, data)));
			}
			catch (final IOException | RuntimeException e) {
				// The engine's list leaves out a map it cannot read, too.
				LauncherLog.w("Skipping map with unreadable info: " + path, e);
				if (isOwnMap(path)) {
					skipped.add(new Skipped(path, problem));
				}
			}
			finally {
				closeQuietly(map);
			}
		}
		Collections.sort(entries, (a, b) -> a.players == b.players ? a.name.compareTo(b.name)
				: Integer.compare(a.players, b.players));
		Collections.sort(skipped, (a, b) -> a.path.compareToIgnoreCase(b.path));
		return new Listing(entries, skipped, stamps);
	}

	/** What the map's file looks like now; a map that is not a file of its own is as the data other than folders is. */
	private static String stampOf(final DataSource data, final String path, final String archiveStamp) {
		final File file = data.fileOnDisk(path);
		return ((file != null) && file.isFile() ? file.length() + ":" + file.lastModified() : "-") + "@" + archiveStamp;
	}

	private static void closeQuietly(final War3Map map) {
		if (map != null) {
			try {
				map.close();
			}
			catch (final IOException | RuntimeException e) {
				LauncherLog.w("Unable to close a map of the list", e);
			}
		}
	}
}
