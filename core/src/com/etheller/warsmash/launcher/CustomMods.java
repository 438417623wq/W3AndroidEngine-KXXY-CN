package com.etheller.warsmash.launcher;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.MpqDataSource;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.FileReadChannel;
import com.etheller.warsmash.util.Log;

import mpq.ArchivedFile;
import mpq.ArchivedFileExtractor;
import mpq.ArchivedFileStream;
import mpq.HashLookup;
import mpq.MPQArchive;
import mpq.MPQException;

/**
 * External MPQ / MIX / ASI resource packs kept in the player's content folder (Mods/) and toggled in warsmash.ini [Mods].
 * Classic Warcraft III .mix archives are DLLs with a 512-byte aligned MPQ archive appended; MPQArchive locates the
 * embedded MPQ header without executing any native code, so .mpq, .mix and resource-bearing .asi packs are mounted uniformly as
 * streaming MpqDataSource layers.
 * <p>
 * Two mounting tiers match classic Frozen Throne priority rules:
 * <ul>
 * <li>Standard (priority ~10): mounted above base game data and below custom campaigns and maps.</li>
 * <li>Override map (priority ~42): mounted above base game data AND above custom campaigns and maps.</li>
 * </ul>
 */
public final class CustomMods {
	public static final String SECTION = "Mods";
	public static final String KEY_ENABLED = "Enabled";
	public static final String KEY_ORDER = "Order";
	public static final String KEY_ACTIVE = "Active";
	public static final String KEY_OVERRIDE = "OverrideMap";
	/** Subfolder of the custom content folder where external .mpq / .mix / .asi packs live. */
	public static final String FOLDER = "Mods";
	/** Warcraft III classic map archive priority; priorities strictly above this override map imports. */
	public static final int MAP_PRIORITY = 16;
	private static final String PRIORITY_FILE = "(priority)";
	private static final int MAX_NAME = 120;
	private static final String DELIMITER = "|";

	public static final class ModEntry {
		public final File file;
		public final String name;
		public final long sizeBytes;
		public final boolean enabled;
		public final boolean overrideMap;

		public ModEntry(final File file, final boolean enabled, final boolean overrideMap) {
			this.file = file;
			this.name = file.getName();
			this.sizeBytes = file.length();
			this.enabled = enabled;
			this.overrideMap = overrideMap;
		}
	}

	private CustomMods() {
	}

	/** Whether a file name has a supported resource-pack extension. ASI files must contain a readable MPQ. */
	public static boolean isModFile(final String name) {
		if (name == null) {
			return false;
		}
		final String lower = name.toLowerCase(Locale.ROOT);
		return lower.endsWith(".mpq") || lower.endsWith(".mix") || lower.endsWith(".asi");
	}

	/**
	 * The file name a picked mod pack is kept under: its name without folders, sanitized for all filesystems,
	 * or null when it is not named like a .mpq, .mix or .asi pack.
	 */
	public static String modFileName(final String displayName) {
		if (displayName == null) {
			return null;
		}
		String name = displayName.replace('\\', '/');
		name = name.substring(name.lastIndexOf('/') + 1);
		final StringBuilder clean = new StringBuilder();
		for (int i = 0; i < name.length(); i++) {
			final char c = name.charAt(i);
			clean.append((c < ' ') || ("<>:\"|?*".indexOf(c) >= 0) ? '_' : c);
		}
		name = clean.toString().trim();
		if (((name.length() - 4) < 1) || (name.length() > MAX_NAME) || !isModFile(name) || name.startsWith(".")) {
			return null;
		}
		return name;
	}

	/** The Mods subfolder inside the custom content folder, or null when no folder is set. */
	public static File folder(final File root) {
		return root == null ? null : new File(root, FOLDER);
	}

	/** All .mpq, .mix and .asi files directly in the content folder's Mods folder, sorted by name. */
	public static List<File> listFiles(final File root) {
		final List<File> files = new ArrayList<>();
		final File dir = folder(root);
		final File[] raw = dir == null ? null : dir.listFiles();
		if (raw != null) {
			for (final File file : raw) {
				if (file.isFile() && isModFile(file.getName())) {
					files.add(file);
				}
			}
		}
		Collections.sort(files,
				(a, b) -> a.getName().toLowerCase(Locale.ROOT).compareTo(b.getName().toLowerCase(Locale.ROOT)));
		return files;
	}

	/**
	 * Lists all mod packs in load order (configured order first, then any newly added files alphabetically),
	 * annotated with their enabled and override-map flags.
	 */
	public static List<ModEntry> listEntries(final File root, final List<String> order, final Set<String> active,
			final Set<String> overrides) {
		final List<File> onDisk = listFiles(root);
		final Map<String, File> byLower = new LinkedHashMap<>();
		for (final File file : onDisk) {
			byLower.put(file.getName().toLowerCase(Locale.ROOT), file);
		}
		final Set<String> activeLower = toLowerSet(active);
		final Set<String> overrideLower = toLowerSet(overrides);
		final List<ModEntry> result = new ArrayList<>(onDisk.size());
		if (order != null) {
			for (final String name : order) {
				final File file = byLower.remove(name.toLowerCase(Locale.ROOT));
				if (file != null) {
					final String key = file.getName().toLowerCase(Locale.ROOT);
					result.add(new ModEntry(file, activeLower.contains(key), overrideLower.contains(key)));
				}
			}
		}
		for (final File file : byLower.values()) {
			final String key = file.getName().toLowerCase(Locale.ROOT);
			result.add(new ModEntry(file, activeLower.contains(key), overrideLower.contains(key)));
		}
		return result;
	}

	/** Whether importing the picked name would replace a mod pack already in the Mods folder. */
	public static boolean wouldReplace(final File root, final String displayName) {
		final String name = modFileName(displayName);
		return (name != null) && (root != null) && new File(folder(root), name).isFile();
	}

	public static File importMod(final File root, final String displayName, final InputStream in)
			throws CustomContent.ImportException {
		return importMod(root, displayName, in, -1);
	}

	/**
	 * Copies an external .mpq, .mix or .asi archive into the content folder's Mods folder after verifying it is a readable
	 * MPQ archive; invalid files are removed. An existing pack of the same name is replaced.
	 */
	public static File importMod(final File root, final String displayName, final InputStream in, final long size)
			throws CustomContent.ImportException {
		final String name = modFileName(displayName);
		if (name == null) {
			throw new CustomContent.ImportException(CustomContent.Problem.NOT_A_MAP_NAME, null);
		}
		if (!CustomContent.ensureStructure(root)) {
			throw new CustomContent.ImportException(CustomContent.Problem.NO_FOLDER, null);
		}
		final File dir = folder(root);
		final long free = dir.getUsableSpace();
		if (!CustomContent.fits(size, free)) {
			throw new CustomContent.ImportException(CustomContent.Problem.NO_SPACE, null, size, free);
		}
		final File partial = new File(dir, name + ".part");
		try {
			try (InputStream source = in) {
				Files.copy(source, partial.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
			check(partial);
			final File target = new File(dir, name);
			Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
			return target;
		}
		catch (final CustomContent.ImportException e) {
			partial.delete();
			throw e;
		}
		catch (final IOException | RuntimeException e) {
			partial.delete();
			final long left = dir.getUsableSpace();
			if ((size < 0) && (left < CustomContent.MIN_FREE_UNKNOWN)) {
				throw new CustomContent.ImportException(CustomContent.Problem.NO_SPACE, e, 0, left);
			}
			throw new CustomContent.ImportException(CustomContent.Problem.IO, e);
		}
	}

	/** Deletes a single mod pack from the Mods folder. */
	public static boolean deleteMod(final File root, final String fileName) {
		final String clean = modFileName(fileName);
		if ((clean == null) || (root == null)) {
			return false;
		}
		final File target = new File(folder(root), clean);
		return target.isFile() && target.delete();
	}

	/** Verifies the file contains a valid, readable MPQ archive (plain MPQ or MPQ embedded in MIX/ASI). */
	public static void check(final File file) throws CustomContent.ImportException {
		try (FileReadChannel channel = new FileReadChannel(file)) {
			new MPQArchive(channel);
		}
		catch (final IOException | MPQException | RuntimeException e) {
			throw new CustomContent.ImportException(CustomContent.Problem.UNREADABLE, e);
		}
	}

	/**
	 * Reads the optional classic Warcraft III {@code (priority)} file inside a .mix / .mpq / .asi resource archive.
	 *
	 * @return the declared priority integer, or -1 if the archive has no readable {@code (priority)} file
	 */
	public static int readEmbeddedPriority(final File file) {
		if ((file == null) || !file.isFile()) {
			return -1;
		}
		try (FileReadChannel channel = new FileReadChannel(file)) {
			final MPQArchive archive = new MPQArchive(channel);
			final ArchivedFile entry = archive.lookupHash2(new HashLookup(PRIORITY_FILE));
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(
					Channels.newInputStream(new ArchivedFileStream(channel, new ArchivedFileExtractor(), entry)),
					StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					final String trimmed = line.trim();
					if (!trimmed.isEmpty()) {
						return Integer.parseInt(trimmed);
					}
				}
			}
		}
		catch (final IOException | MPQException | RuntimeException ignored) {
			// No (priority) file or not an integer; caller falls back to default standard tier.
		}
		return -1;
	}

	/** Whether an archive's embedded (priority) file declares it as a map-overriding pack (> 16). */
	public static boolean suggestsOverrideMap(final File file) {
		return readEmbeddedPriority(file) > MAP_PRIORITY;
	}

	/** Whether the master mod toggle in warsmash.ini [Mods] is enabled. */
	public static boolean isEnabled(final DataTable ini) {
		final Element section = ini == null ? null : ini.get(SECTION);
		if (section == null) {
			return false;
		}
		final String raw = section.getField(KEY_ENABLED).trim();
		return "1".equals(raw) || "true".equalsIgnoreCase(raw);
	}

	/** Parses a pipe-delimited list of mod file names from warsmash.ini. */
	public static List<String> parseNameList(final String raw) {
		if ((raw == null) || raw.trim().isEmpty()) {
			return Collections.emptyList();
		}
		final List<String> names = new ArrayList<>();
		final Set<String> seen = new LinkedHashSet<>();
		for (final String part : raw.split("\\|")) {
			final String trimmed = part.trim();
			if (!trimmed.isEmpty() && seen.add(trimmed.toLowerCase(Locale.ROOT))) {
				names.add(trimmed);
			}
		}
		return names;
	}

	/** Joins mod file names for warsmash.ini storage. */
	public static String joinNameList(final List<String> names) {
		if ((names == null) || names.isEmpty()) {
			return "";
		}
		final StringBuilder out = new StringBuilder();
		final Set<String> seen = new LinkedHashSet<>();
		for (final String name : names) {
			if (name == null) {
				continue;
			}
			final String trimmed = name.trim();
			if (!trimmed.isEmpty() && seen.add(trimmed.toLowerCase(Locale.ROOT))) {
				if (out.length() > 0) {
					out.append(DELIMITER);
				}
				out.append(trimmed);
			}
		}
		return out.toString();
	}

	/** Active mod entries from warsmash.ini in load order; empty when disabled or no content folder is set. */
	public static List<ModEntry> activeEntries(final DataTable ini) {
		if (!isEnabled(ini)) {
			return Collections.emptyList();
		}
		final File root = CustomContent.folder(ini);
		if ((root == null) || !root.isDirectory()) {
			return Collections.emptyList();
		}
		final Element section = ini.get(SECTION);
		final List<String> order = parseNameList(section.getField(KEY_ORDER));
		final Set<String> active = new LinkedHashSet<>(parseNameList(section.getField(KEY_ACTIVE)));
		final Set<String> overrides = new LinkedHashSet<>(parseNameList(section.getField(KEY_OVERRIDE)));
		final List<ModEntry> entries = listEntries(root, order, active, overrides);
		final List<ModEntry> enabled = new ArrayList<>();
		for (final ModEntry entry : entries) {
			if (entry.enabled) {
				enabled.add(entry);
			}
		}
		return enabled;
	}

	/**
	 * Opens an external .mpq / .mix / .asi pack as a streaming MpqDataSource (backed by FileReadChannel so large model packs
	 * are never buffered into the heap). Returns null and logs a warning if the archive cannot be opened.
	 */
	public static MpqDataSource openArchive(final File file) {
		FileReadChannel channel = null;
		try {
			channel = new FileReadChannel(file);
			return new MpqDataSource(new MPQArchive(channel), channel);
		}
		catch (final IOException | MPQException | RuntimeException e) {
			if (channel != null) {
				try {
					channel.close();
				}
				catch (final IOException ignored) {
				}
			}
			Log.warn("Skipping unreadable external mod archive " + file.getName() + ": " + e.getMessage());
			return null;
		}
	}

	/**
	 * Mounts all enabled external mod packs from warsmash.ini onto the game data layer list.
	 * Standard-tier packs are appended to {@code gameLayers}; map-override packs are appended to both
	 * {@code gameLayers} (for menu / game-wide lookups) and {@code mapOverrides} (so War3Map layers them over maps).
	 */
	public static void mount(final DataTable ini, final List<DataSource> gameLayers,
			final List<DataSource> mapOverrides) {
		final List<ModEntry> active = activeEntries(ini);
		if (active.isEmpty()) {
			return;
		}
		final List<DataSource> standardSources = new ArrayList<>();
		final List<DataSource> overrideSources = new ArrayList<>();
		for (final ModEntry entry : active) {
			final MpqDataSource source = openArchive(entry.file);
			if (source == null) {
				continue;
			}
			final DataSource wrapped = new ModDataSource(source);
			if (entry.overrideMap) {
				overrideSources.add(wrapped);
			}
			else {
				standardSources.add(wrapped);
			}
		}
		gameLayers.addAll(standardSources);
		gameLayers.addAll(overrideSources);
		mapOverrides.addAll(overrideSources);
		if (!standardSources.isEmpty() || !overrideSources.isEmpty()) {
			Log.info("Mounted external mods: standard=" + standardSources.size() + ", overrideMap="
					+ overrideSources.size());
		}
	}

	private static Set<String> toLowerSet(final Set<String> names) {
		if ((names == null) || names.isEmpty()) {
			return Collections.emptySet();
		}
		final Set<String> lower = new LinkedHashSet<>(names.size());
		for (final String name : names) {
			if (name != null) {
				lower.add(name.toLowerCase(Locale.ROOT));
			}
		}
		return lower;
	}

	/**
	 * Wraps an external mod MPQ/MIX/ASI archive so map-list enumeration never decompresses tens of thousands of mod
	 * {@code (listfile)} entries and map archive/metadata lookups never trigger MPQ lookup exceptions on mods.
	 */
	static final class ModDataSource implements DataSource {
		private final MpqDataSource delegate;

		ModDataSource(final MpqDataSource delegate) {
			this.delegate = delegate;
		}

		private static boolean isMapArchiveOrMeta(final String filepath) {
			if (filepath == null) {
				return false;
			}
			final String lower = filepath.toLowerCase(Locale.ROOT);
			return lower.endsWith(".w3x") || lower.endsWith(".w3m") || lower.endsWith(".w3n")
					|| lower.equals("war3map.w3i") || lower.equals("war3map.wts");
		}

		@Override
		public InputStream getResourceAsStream(final String filepath) throws IOException {
			return isMapArchiveOrMeta(filepath) ? null : this.delegate.getResourceAsStream(filepath);
		}

		@Override
		public File getFile(final String filepath) throws IOException {
			return isMapArchiveOrMeta(filepath) ? null : this.delegate.getFile(filepath);
		}

		@Override
		public File getDirectory(final String filepath) throws IOException {
			return this.delegate.getDirectory(filepath);
		}

		@Override
		public java.nio.ByteBuffer read(final String path) throws IOException {
			return isMapArchiveOrMeta(path) ? null : this.delegate.read(path);
		}

		@Override
		public File fileOnDisk(final String filepath) {
			return null;
		}

		@Override
		public boolean has(final String filepath) {
			return !isMapArchiveOrMeta(filepath) && this.delegate.has(filepath);
		}

		@Override
		public String originOf(final String filepath) {
			return isMapArchiveOrMeta(filepath) ? null : this.delegate.originOf(filepath);
		}

		@Override
		public java.util.Collection<String> getListfile() {
			return Collections.emptySet();
		}

		@Override
		public java.util.Collection<String> getListfile(final java.util.function.Predicate<String> accept) {
			return Collections.emptySet();
		}

		@Override
		public void close() throws IOException {
			this.delegate.close();
		}
	}
}
