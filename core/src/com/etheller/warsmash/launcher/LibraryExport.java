package com.etheller.warsmash.launcher;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.mapsetup.MapListContainer;

/** Export the original archive bytes, never a campaign save or the contents of an unpacked folder. */
public final class LibraryExport {
	private LibraryExport() {
	}

	public interface Destination {
		void write(String name, InputStream source) throws IOException;
	}

	static List<String> copy(final File root, final DataSource data, final List<String> paths, final boolean campaigns,
			final Destination destination) {
		final List<String> failed = new ArrayList<>();
		for (final String path : paths) {
			final String name = MapSections.fileName(path);
			try (InputStream in = campaigns ? campaign(root, path) : map(data, path)) {
				if (in == null) { throw new IOException("No archive for " + path); }
				destination.write(name, in);
			}
			catch (final IOException | RuntimeException e) {
				LauncherLog.w("Cannot export " + path, e);
				failed.add(name);
			}
		}
		return failed;
	}

	private static InputStream campaign(final File root, final String name) throws IOException {
		if (root == null || !name.equals(CustomCampaigns.campaignFileName(name))) { return null; }
		final File folder = new File(root, CustomCampaigns.FOLDER);
		final File file = new File(folder, name);
		if (Files.isSymbolicLink(folder.toPath()) || Files.isSymbolicLink(file.toPath()) || !file.isFile()) { return null; }
		return Files.newInputStream(file.toPath());
	}

	private static InputStream map(final DataSource data, final String path) throws IOException {
		if (!MapListContainer.isListedMap(path)) { return null; }
		for (final String part : path.replace('\\', '/').split("/")) {
			if (part.isEmpty() || part.equals(".") || part.equals("..") || part.contains(":")) { return null; }
		}
		return data.getResourceAsStream(path);
	}
}
