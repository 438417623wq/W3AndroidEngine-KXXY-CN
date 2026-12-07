package com.etheller.warsmash.launcher;

import java.io.File;

/**
 * Turns a folder picked through the system's document picker (a tree URI: authority and document id) back into the
 * path it stands for, since the engine reads its data through plain files. Pure, so it needs no Android classes.
 */
public final class StorageTree {
	public static final String AUTHORITY_STORAGE = "com.android.externalstorage.documents";
	public static final String AUTHORITY_DOWNLOADS = "com.android.providers.downloads.documents";

	public enum Problem {
		/** The folder is served by an app that has no place on the device's storage (cloud, media, gallery). */
		UNKNOWN_PROVIDER,
		/** A Downloads entry known only by a number: its path cannot be told; a folder of the internal storage can. */
		NO_PATH,
		/** The document id has no shape the provider uses. */
		INVALID
	}

	public static final class Result {
		public final File folder;
		public final Problem problem;

		private Result(final File folder, final Problem problem) {
			this.folder = folder;
			this.problem = problem;
		}

		public boolean ok() {
			return this.folder != null;
		}
	}

	/** Where a Downloads folder known by a MediaStore row is: the storage-relative folder it is in and its own name. */
	public static final class Location {
		public final String relativePath;
		public final String name;

		public Location(final String relativePath, final String name) {
			this.relativePath = relativePath;
			this.name = name;
		}
	}

	/** Tells where a Downloads document id that names a MediaStore row ("msd:12", "msf:12") is, or null when it cannot be told. */
	public interface DownloadsIndex {
		Location locate(String documentId);
	}

	private StorageTree() {
	}

	/**
	 * @param authority the authority of the tree URI
	 * @param documentId the tree document id
	 * @param primaryRoot the internal storage, "/storage/emulated/0"
	 * @param downloadsRoot the system's Download folder
	 */
	public static Result resolve(final String authority, final String documentId, final File primaryRoot,
			final File downloadsRoot) {
		return resolve(authority, documentId, primaryRoot, downloadsRoot, null);
	}

	/** @param index where the MediaStore rows of the Downloads provider are; null when the platform has none */
	public static Result resolve(final String authority, final String documentId, final File primaryRoot,
			final File downloadsRoot, final DownloadsIndex index) {
		if ((authority == null) || (documentId == null) || documentId.isEmpty()) {
			return failure(Problem.INVALID);
		}
		if (AUTHORITY_STORAGE.equals(authority)) {
			return resolveStorage(documentId, primaryRoot);
		}
		if (AUTHORITY_DOWNLOADS.equals(authority)) {
			return resolveDownloads(documentId, downloadsRoot, primaryRoot, index);
		}
		return failure(Problem.UNKNOWN_PROVIDER);
	}

	private static Result resolveStorage(final String documentId, final File primaryRoot) {
		final int colon = documentId.indexOf(':');
		if (colon <= 0) {
			return failure(Problem.INVALID);
		}
		final String volume = documentId.substring(0, colon);
		final String relative = documentId.substring(colon + 1);
		if (!safe(relative)) {
			return failure(Problem.INVALID);
		}
		final File base;
		if ("primary".equalsIgnoreCase(volume)) {
			base = primaryRoot;
		}
		else if ("home".equalsIgnoreCase(volume)) {
			base = new File(primaryRoot, "Documents");
		}
		else if (volume.indexOf('/') >= 0) {
			return failure(Problem.INVALID);
		}
		else {
			base = new File("/storage/" + volume);
		}
		return success(relative.isEmpty() ? base : new File(base, relative));
	}

	private static Result resolveDownloads(final String documentId, final File downloadsRoot,
			final File primaryRoot, final DownloadsIndex index) {
		if ("downloads".equals(documentId)) {
			return success(downloadsRoot);
		}
		if (documentId.startsWith("raw:")) {
			final String path = documentId.substring("raw:".length());
			if (!path.startsWith("/") || !safe(path)) {
				return failure(Problem.INVALID);
			}
			return success(new File(path));
		}
		if ((documentId.startsWith("msd:") || documentId.startsWith("msf:")) && (index != null)) {
			// Android 10 hands a folder (msd) or a file (msf) of the Download directory out as a MediaStore row.
			final Location where = index.locate(documentId);
			if ((where == null) || (where.name == null) || where.name.isEmpty() || (where.name.indexOf('/') >= 0)
					|| (where.name.indexOf('\\') >= 0) || !safe(where.name)) {
				return failure(Problem.NO_PATH);
			}
			final String relative = where.relativePath == null ? "" : where.relativePath;
			if (!safe(relative) || relative.startsWith("/")) {
				return failure(Problem.INVALID);
			}
			final File parent = relative.isEmpty() ? primaryRoot : new File(primaryRoot, relative);
			return success(new File(parent, where.name));
		}
		// "msf:123", "123": a row of the downloads database; it stands for a download, not for a place.
		return failure(Problem.NO_PATH);
	}

	private static boolean safe(final String path) {
		for (final String part : path.split("/", -1)) {
			if (part.equals("..")) {
				return false;
			}
		}
		return path.indexOf('\0') < 0;
	}

	private static Result success(final File folder) {
		return new Result(folder, null);
	}

	private static Result failure(final Problem problem) {
		return new Result(null, problem);
	}
}
