package com.etheller.warsmash.launcher;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Watches a folder the player's own browser saves to (the Downloads folder), only for new map files: a file counts
 * when its name is a map's, campaign's or archive's, it appeared after the watch began and its size has not changed
 * between two looks, so that a download still going is never taken. Nothing else in the folder is read or listed.
 */
public final class DownloadsWatcher {
	private final File folder;
	private final long since;
	private final Map<String, Long> sizes = new HashMap<>();
	private final Map<String, Long> done = new HashMap<>();

	public DownloadsWatcher(final File folder, final long sinceMillis) {
		this.folder = folder;
		// File times are rounded by some file systems.
		this.since = sinceMillis - 2000;
	}

	/** The Downloads folder of the player's account, or null when there is none. */
	public static File userDownloads() {
		final String home = System.getProperty("user.home");
		if (home == null) {
			return null;
		}
		final File folder = new File(home, "Downloads");
		return folder.isDirectory() ? folder : null;
	}

	/** The files that became ready since the last look; each one only once. */
	public List<File> poll() {
		final List<File> ready = new ArrayList<>();
		final File[] files = this.folder == null ? null : this.folder.listFiles();
		if (files == null) {
			return ready;
		}
		for (final File file : files) {
			final String name = file.getName();
			if (!file.isFile() || (file.lastModified() < this.since) || !MapDownloads.isInstallable(name)
					|| name.toLowerCase(Locale.ROOT).endsWith(".part")) {
				continue;
			}
			final long size = file.length();
			final Long finished = this.done.get(name);
			if ((finished != null) && (finished == file.lastModified())) {
				continue;
			}
			final Long before = this.sizes.put(name, size);
			if ((before != null) && (before == size) && (size > 0)) {
				this.done.put(name, file.lastModified());
				ready.add(file);
			}
		}
		return ready;
	}
}
