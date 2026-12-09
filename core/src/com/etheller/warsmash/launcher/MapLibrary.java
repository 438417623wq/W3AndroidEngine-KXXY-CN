package com.etheller.warsmash.launcher;

import java.util.Locale;
import java.util.regex.Pattern;

/** Search and identity for the launcher's map list. Favorites never change the list's order. */
public final class MapLibrary {
	private static final Pattern COLORS = Pattern.compile("(?i)\\|c[0-9a-f]{8}|\\|r");

	private MapLibrary() {
	}

	public static String pathKey(final String path) {
		return path.replace('/', '\\').toLowerCase(Locale.ROOT);
	}

	/** Scope includes the content folder/data selection, so same-named maps in other libraries stay independent. */
	public static String favoriteKey(final String scope, final String path) {
		return scope + '\n' + pathKey(path);
	}

	/** Match the displayed name or filename, ignoring Warcraft color escapes and letter case. */
	public static boolean matches(final String name, final String path, final String query) {
		final String needle = plain(query).trim();
		return needle.isEmpty() || plain(name).contains(needle)
				|| plain(MapSections.fileName(path)).contains(needle);
	}

	private static String plain(final String value) {
		return COLORS.matcher(value == null ? "" : value).replaceAll("").toLowerCase(Locale.ROOT);
	}
}
