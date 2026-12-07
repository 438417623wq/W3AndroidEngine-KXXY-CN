package com.etheller.warsmash.parsers.jass;

import java.io.IOException;
import java.io.InputStream;

import com.badlogic.gdx.files.FileHandle;
import com.etheller.warsmash.launcher.StorageRoot;

/**
 * The files a map writes with PreloadGenEnd and reads back with Preloader (its save codes). They live in the folder of
 * the player's own files, so that the player sees them and an uninstall does not take them.
 */
public final class PreloadFiles {
	public static final String FOLDER = "CustomMapData";

	private PreloadFiles() {
	}

	/** The path below the preload folder that a name stands for, or null when the name leaves the folder. */
	public static String path(final String name) {
		if (name == null) {
			return null;
		}
		final String path = name.replace('\\', '/');
		if (path.startsWith("/") || path.contains(":")) {
			return null;
		}
		for (final String part : path.split("/", -1)) {
			if (part.isEmpty() || "..".equals(part) || ".".equals(part)) {
				return null;
			}
		}
		return path;
	}

	/** The file a name given to PreloadGenEnd or Preloader stands for, or null when it is not a name inside the folder. */
	public static FileHandle file(final String name) {
		final String path = path(name);
		return path == null ? null : StorageRoot.local(FOLDER + "/" + path);
	}

	/**
	 * The existing file Preloader reads for a name: the file the same name wrote, else, for a name that starts with the
	 * folder's own name, the file below the folder (the form in which the working folder was a data source).
	 */
	private static FileHandle existing(final String name) {
		final String path = path(name);
		if (path == null) {
			return null;
		}
		final FileHandle file = StorageRoot.local(FOLDER + "/" + path);
		if (file.exists() && !file.isDirectory()) {
			return file;
		}
		final String inside = withoutFolder(path);
		if (inside != null) {
			final FileHandle below = StorageRoot.local(FOLDER + "/" + inside);
			return below.exists() && !below.isDirectory() ? below : null;
		}
		return null;
	}

	/** The path without a leading folder name, or null when it has none. */
	static String withoutFolder(final String path) {
		final int length = FOLDER.length();
		return path.regionMatches(true, 0, FOLDER + "/", 0, length + 1) && (path.length() > (length + 1))
				? path.substring(length + 1) : null;
	}

	public static boolean exists(final String name) {
		return existing(name) != null;
	}

	public static InputStream open(final String name) throws IOException {
		final FileHandle file = existing(name);
		if (file == null) {
			throw new IOException("No preload file: " + name);
		}
		return file.read();
	}
}
