package com.etheller.warsmash.launcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Resolves deletable map archives strictly inside the configured user Maps directory. */
public final class UserMapFiles {
	private UserMapFiles() {
	}

	/** No extraction, directory deletion, traversal or following links. Broken map archives can also be removed. */
	public static File resolve(final File root, final String logicalPath) {
		if ((root == null) || (logicalPath == null)) {
			return null;
		}
		final String[] parts = logicalPath.replace('\\', '/').split("/", -1);
		if ((parts.length < 2) || !"Maps".equalsIgnoreCase(parts[0])) {
			return null;
		}
		final String lower = parts[parts.length - 1].toLowerCase(Locale.ROOT);
		if (!lower.endsWith(".w3x") && !lower.endsWith(".w3m")) {
			return null;
		}
		try {
			final Path base = root.getCanonicalFile().toPath();
			File file = base.toFile();
			for (final String part : parts) {
				if (part.isEmpty() || part.equals(".") || part.equals("..") || part.indexOf(':') >= 0) {
					return null;
				}
				File next = new File(file, part);
				if (!next.exists()) {
					// The engine's virtual paths ignore case, including on Android's case-sensitive storage.
					final File[] children = file.listFiles();
					next = null;
					if (children != null) {
						for (final File child : children) {
							if (child.getName().equalsIgnoreCase(part)) {
								if (next != null) {
									return null; // An ambiguous name must not delete an arbitrary file.
								}
								next = child;
							}
						}
					}
				}
				if ((next == null) || Files.isSymbolicLink(next.toPath())
						|| !next.getCanonicalFile().toPath().startsWith(base)
						|| !next.getCanonicalFile().toPath().equals(next.toPath().toAbsolutePath().normalize())) {
					return null;
				}
				file = next;
			}
			return file.isFile() ? file : null;
		}
		catch (final IOException | SecurityException e) {
			return null;
		}
	}

	/** Revalidates the directory boundary at the time of deletion. */
	public static boolean delete(final File root, final String logicalPath) {
		final File file = resolve(root, logicalPath);
		if (file == null) {
			return false;
		}
		try {
			return Files.deleteIfExists(file.toPath());
		}
		catch (final IOException | SecurityException e) {
			return false;
		}
	}
}
