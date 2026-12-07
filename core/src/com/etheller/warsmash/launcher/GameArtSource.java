package com.etheller.warsmash.launcher;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.etheller.warsmash.WarsmashGdxMapScreen;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.StringBundle;

/**
 * The art of a game that was found but is not game data yet: the first windows of the import draw with the found
 * game's own background, logo and frames, read where the game is. Nothing of it is kept.
 */
public final class GameArtSource {
	private GameArtSource() {
	}

	/** The "[DataSources]" section that reads the found game, or null when it holds none of its files. */
	public static String dataSources(final File folder, final boolean casc) {
		final StringBuilder section = new StringBuilder("[DataSources]\n");
		if (casc) {
			return section.append("Count=1\nType00=CASC\nPath00=\"").append(folder.getAbsolutePath())
					.append("\"\nPrefixes00=").append(DataFolderCheck.cascPrefixes(folder)).append('\n').toString();
		}
		final File[] children = folder.listFiles();
		if (children == null) {
			return null;
		}
		final String[] archives = { "war3.mpq", "war3local.mpq", "war3x.mpq", "war3xlocal.mpq", "war3patch.mpq" };
		int count = 0;
		final StringBuilder lines = new StringBuilder();
		for (final String archive : archives) {
			for (final File child : children) {
				if (child.isFile() && child.getName().toLowerCase(Locale.ROOT).equals(archive)) {
					final String id = String.format(Locale.ROOT, "%02d", count++);
					lines.append("Type").append(id).append("=MPQ\nPath").append(id).append("=\"")
							.append(child.getAbsolutePath()).append("\"\n");
				}
			}
		}
		return count == 0 ? null : section.append("Count=").append(count).append('\n').append(lines).toString();
	}

	/**
	 * Opens the found game for reading its interface; null when its files cannot be opened.
	 *
	 * @param casc whether the game is an installed (CASC) one rather than old MPQ archives
	 * @param locale the game's language such as "enUS", or empty
	 */
	public static DataSource open(final File folder, final boolean casc, final String locale) {
		final String section = dataSources(folder, casc);
		if (section == null) {
			return null;
		}
		try {
			final DataTable ini = new DataTable(StringBundle.EMPTY);
			ini.readTXT(new ByteArrayInputStream(section.getBytes(StandardCharsets.UTF_8)), true);
			return new SharedDataSource(WarsmashGdxMapScreen.parseDataSources(ini, locale));
		}
		catch (final IOException | RuntimeException | LinkageError e) {
			LauncherLog.w("The found game's art could not be opened", e);
			return null;
		}
	}
}
