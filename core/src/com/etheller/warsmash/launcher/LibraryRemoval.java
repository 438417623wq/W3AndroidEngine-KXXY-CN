package com.etheller.warsmash.launcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.mapsetup.MapListContainer;

/** A confirmation snapshot. Only the selected, independently stored map or campaign may be erased. */
public final class LibraryRemoval {
	public final String path;
	public final long bytes;
	public final boolean listOnly;
	private final File source;
	private final Path target;
	private final List<Part> parts;

	private static final class Part {
		final Path path;
		final BasicFileAttributes before;

		Part(final Path path) throws IOException {
			this.path = path;
			this.before = Files.readAttributes(path, BasicFileAttributes.class, java.nio.file.LinkOption.NOFOLLOW_LINKS);
		}

		boolean unchanged() throws IOException {
			final BasicFileAttributes now = new Part(this.path).before;
			return !now.isSymbolicLink() && now.isDirectory() == this.before.isDirectory()
					&& now.isRegularFile() == this.before.isRegularFile() && now.size() == this.before.size()
					&& now.lastModifiedTime().equals(this.before.lastModifiedTime())
					&& Objects.equals(now.fileKey(), this.before.fileKey());
		}
	}

	private LibraryRemoval(final String path, final boolean listOnly, final File source, final Path target,
			final List<Part> parts) {
		this.path = path;
		this.listOnly = listOnly;
		this.source = source;
		this.target = target;
		this.parts = parts;
		long size = 0;
		for (final Part part : parts) {
			if (part.before.isRegularFile()) { size += part.before.size(); }
		}
		this.bytes = size;
	}

	static List<LibraryRemoval> preview(final DataTable ini, final DataSource data, final List<String> paths,
			final boolean campaigns) {
		final List<LibraryRemoval> result = new ArrayList<>();
		for (final String path : paths) {
			try {
				final LibraryRemoval plan = campaigns ? campaign(CustomContent.folder(ini), path) : map(ini, data, path);
				if (plan != null) {
					result.add(plan);
					continue;
				}
			}
			catch (final IOException | RuntimeException e) {
				LauncherLog.w("No independent file for " + path, e);
			}
			// Packaged, mixed-layer and read-only maps are removable from the library only.
			result.add(new LibraryRemoval(path, !campaigns, null, null, new ArrayList<>()));
		}
		return result;
	}

	private static LibraryRemoval campaign(final File root, final String name) throws IOException {
		if (root == null || !name.toLowerCase(Locale.ROOT).endsWith(".w3n") || !MapSections.fileName(name).equals(name)
				|| name.indexOf(':') >= 0) { return null; }
		final File folder = new File(root, CustomCampaigns.FOLDER);
		return file(name, root, new File(folder, name), false);
	}

	private static LibraryRemoval map(final DataTable ini, final DataSource data, final String path) throws IOException {
		if (!MapListContainer.isListedMap(path)) { return null; }
		final String key = MapLibrary.pathKey(path);
		for (final String part : key.split("\\\\", -1)) {
			if (part.isEmpty() || part.equals(".") || part.equals("..") || part.contains(":")) { return null; }
		}
		// fileOnDisk respects data-source precedence and never extracts an MPQ/CASC entry to a temp file.
		File found = data.fileOnDisk(path);
		final boolean folder = found == null;
		if (folder) {
			if (data.has(path)) { return null; }
			final File info = data.fileOnDisk(path + "\\war3map.w3i");
			if (info == null || !info.isFile() || Files.isSymbolicLink(info.toPath())
					|| !info.getName().equalsIgnoreCase("war3map.w3i")) { return null; }
			found = info.getParentFile();
		}
		final Element sources = ini.get("DataSources");
		for (int i = 0; sources != null && i < sources.size(); i++) {
			final String id = String.format(Locale.ROOT, "%02d", i);
			final String type = sources.getField("Type" + id);
			final boolean custom = CustomContent.SOURCE_TYPE.equals(type);
			if (!custom && !"Folder".equals(type)) { continue; }
			final String base = sources.getField("Path" + id);
			if (base == null || base.isEmpty()) { continue; }
			final File configuredRoot = CustomContent.parse(base);
			if (configuredRoot == null) { continue; }
			final File root = configuredRoot.getAbsoluteFile();
			final Path absolute = found.toPath().toAbsolutePath().normalize();
			if (!absolute.startsWith(root.toPath())) { continue; }
			final String relative = MapLibrary.pathKey(root.toPath().relativize(absolute).toString());
			if (custom && !key.startsWith("maps\\")) { continue; }
			// Game data may put Maps below a single edition layer.
			if (!relative.equals(key) && (custom || !key.startsWith("maps\\")
					|| !relative.substring(relative.indexOf('\\') + 1).equals(key))) { continue; }
			return file(path, root, found, folder);
		}
		return null;
	}

	private static LibraryRemoval file(final String path, final File source, final File file, final boolean folder)
			throws IOException {
		final Path target = file.toPath().toAbsolutePath().normalize();
		if (!safe(source, target) || !Files.isWritable(target.getParent()) || !Files.isWritable(target)
				|| (folder ? !file.isDirectory() : !file.isFile())) { return null; }
		final List<Part> parts = new ArrayList<>();
		// Snapshot every entry before asking. No links, other maps, campaigns, replays or saves in a map folder.
		try (java.util.stream.Stream<Path> walk = Files.walk(target)) {
			final java.util.Iterator<Path> iterator = walk.iterator();
			while (iterator.hasNext()) {
				final Path child = iterator.next();
				final Part part = new Part(child);
				if ((!part.before.isDirectory() && !part.before.isRegularFile()) || part.before.isSymbolicLink()
						|| (part.before.isDirectory() && !Files.isWritable(child))) { return null; }
				if (!child.equals(target)) {
					final String name = child.getFileName().toString().toLowerCase(Locale.ROOT);
					if (name.endsWith(".w3x") || name.endsWith(".w3m") || name.endsWith(".w3n")
							|| name.endsWith(".w3z") || name.endsWith(".w3v") || name.endsWith(".w3g")) { return null; }
				}
				parts.add(part);
			}
		}
		return new LibraryRemoval(path, false, source, target, parts);
	}

	private static boolean safe(final File source, final Path target) throws IOException {
		final Path root = source.toPath().toAbsolutePath().normalize();
		if (!target.startsWith(root) || target.equals(root) || Files.isSymbolicLink(root)) { return false; }
		for (Path at = target; !at.equals(root); at = at.getParent()) {
			if (Files.isSymbolicLink(at)) { return false; }
		}
		return target.toFile().getCanonicalFile().toPath().equals(source.getCanonicalFile().toPath().resolve(root.relativize(target)));
	}

	/** A changed target is left alone. No new files found after confirmation are ever removed. */
	public boolean deleteFile() {
		if (this.target == null) { return false; }
		try {
			if (!safe(this.source, this.target)) { return false; }
			for (final Part part : this.parts) {
				if (!part.unchanged()) { return false; }
			}
			for (int i = this.parts.size() - 1; i >= 0; i--) {
				final Path child = this.parts.get(i).path;
				if (!safe(this.source, child)) { return false; }
				Files.delete(child);
			}
			return true;
		}
		catch (final IOException | RuntimeException e) {
			LauncherLog.w("Could not delete " + this.path, e);
			return false;
		}
	}

	public File indexRoot() {
		return this.source;
	}
}
