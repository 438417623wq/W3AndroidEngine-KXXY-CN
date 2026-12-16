package com.etheller.warsmash.datasources;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * The files of a map that a data source keeps unpacked, in a folder named like the map, as the files of the map. A
 * folder named in another case or with the other path separator than the listing keeps it is the same folder.
 */
public class UnpackedMapDataSource extends SubdirDataSource {
	private final String folder;

	public UnpackedMapDataSource(final DataSource data, final String mapPath) {
		super(data, folderOf(mapPath));
		this.folder = folderOf(mapPath);
	}

	/** The files belong to the data that keeps them, which stays open for what else it holds. */
	@Override
	public void close() {
	}

	private static String folderOf(final String mapPath) {
		return mapPath.endsWith("\\") || mapPath.endsWith("/") ? mapPath : mapPath + "\\";
	}

	private static boolean sameChar(final char a, final char b) {
		if (a == b) {
			return true;
		}
		final boolean separatorA = (a == '\\') || (a == '/');
		final boolean separatorB = (b == '\\') || (b == '/');
		return (separatorA && separatorB) || (Character.toLowerCase(a) == Character.toLowerCase(b));
	}

	private boolean inFolder(final String path, final int from) {
		final int length = this.folder.length();
		if ((path.length() - from) < length) {
			return false;
		}
		for (int i = 0; i < length; i++) {
			if (!sameChar(path.charAt(from + i), this.folder.charAt(i))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public Collection<String> getListfile(final Predicate<String> accept) {
		final int length = this.folder.length();
		final PathFilter filter = PathFilter.of(accept);
		final List<String> results = new ArrayList<>();
		for (final String path : parentListfile((path, from) -> inFolder(path, from) && filter.test(path, from + length))) {
			results.add(path.substring(length));
		}
		return results;
	}

	@Override
	public Collection<String> getListfile() {
		return getListfile(path -> true);
	}

	@Override
	public Collection<String> getListfileByExtension(final String extension) {
		return getListfile(PathFilter.endingWith(extension));
	}

	private Collection<String> parentListfile(final PathFilter filter) {
		return base().getListfile(filter);
	}
}
