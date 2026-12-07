package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.junit.jupiter.api.Test;

class StorageTreeTest {
	private static final File PRIMARY = new File("/storage/emulated/0");
	private static final File DOWNLOADS = new File("/storage/emulated/0/Download");

	private static StorageTree.Result resolve(final String authority, final String id) {
		return StorageTree.resolve(authority, id, PRIMARY, DOWNLOADS);
	}

	private static String path(final StorageTree.Result result) {
		return result.folder.getPath().replace(File.separatorChar, '/');
	}

	@Test
	void internalStorageFolders() {
		assertEquals("/storage/emulated/0", path(resolve(StorageTree.AUTHORITY_STORAGE, "primary:")));
		assertEquals("/storage/emulated/0/Games/WC3", path(resolve(StorageTree.AUTHORITY_STORAGE, "primary:Games/WC3")));
		assertEquals("/storage/emulated/0/Documents/WC3", path(resolve(StorageTree.AUTHORITY_STORAGE, "home:WC3")));
	}

	@Test
	void aRemovableCardIsItsOwnVolume() {
		assertEquals("/storage/1234-ABCD/WC3", path(resolve(StorageTree.AUTHORITY_STORAGE, "1234-ABCD:WC3")));
		assertEquals("/storage/1234-ABCD", path(resolve(StorageTree.AUTHORITY_STORAGE, "1234-ABCD:")));
	}

	@Test
	void downloadsRootAndRawIds() {
		assertEquals("/storage/emulated/0/Download", path(resolve(StorageTree.AUTHORITY_DOWNLOADS, "downloads")));
		assertEquals("/storage/emulated/0/Download/WC3",
				path(resolve(StorageTree.AUTHORITY_DOWNLOADS, "raw:/storage/emulated/0/Download/WC3")));
		assertEquals("/storage/1234-ABCD/Download", path(resolve(StorageTree.AUTHORITY_DOWNLOADS, "raw:/storage/1234-ABCD/Download")));
	}

	@Test
	void downloadsRowsHaveNoPath() {
		assertEquals(StorageTree.Problem.NO_PATH, resolve(StorageTree.AUTHORITY_DOWNLOADS, "42").problem);
		assertEquals(StorageTree.Problem.NO_PATH, resolve(StorageTree.AUTHORITY_DOWNLOADS, "msf:42").problem);
	}

	@Test
	void aDownloadsFileRowIsPlacedLikeAFolderRow() {
		assertEquals("/storage/emulated/0/Download/data.mpq",
				path(resolveIndexed("msf:42", new StorageTree.Location("Download/", "data.mpq"))));
		assertEquals(StorageTree.Problem.NO_PATH, resolveIndexed("msf:42", null).problem);
	}

	@Test
	void otherProvidersAreRefusedWithAReason() {
		final StorageTree.Result result = resolve("com.android.providers.media.documents", "image:5");
		assertFalse(result.ok());
		assertNull(result.folder);
		assertEquals(StorageTree.Problem.UNKNOWN_PROVIDER, result.problem);
		assertEquals(StorageTree.Problem.UNKNOWN_PROVIDER, resolve("com.google.android.apps.docs.storage", "abc").problem);
	}

	@Test
	void malformedIdsAreRefused() {
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_STORAGE, "primary").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_STORAGE, ":x").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_STORAGE, "primary:../../data").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_DOWNLOADS, "raw:relative/dir").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_DOWNLOADS, "raw:/sdcard/../data").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(null, "primary:x").problem);
		assertEquals(StorageTree.Problem.INVALID, resolve(StorageTree.AUTHORITY_STORAGE, "").problem);
		assertTrue(resolve(StorageTree.AUTHORITY_STORAGE, "primary:a..b").ok());
	}

	private static StorageTree.Result resolveIndexed(final String id, final StorageTree.Location where) {
		return StorageTree.resolve(StorageTree.AUTHORITY_DOWNLOADS, id, PRIMARY, DOWNLOADS, rowId -> where);
	}

	@Test
	void mediaStoreFoldersOfDownloadsAreFoundByTheirRow() {
		assertEquals("/storage/emulated/0/Download/WC3dl",
				path(resolveIndexed("msd:12", new StorageTree.Location("Download/", "WC3dl"))));
		assertEquals("/storage/emulated/0/Download/Games/WC3",
				path(resolveIndexed("msd:13", new StorageTree.Location("Download/Games", "WC3"))));
	}

	@Test
	void aMediaStoreRowWithoutAPlaceHasNoPath() {
		assertEquals(StorageTree.Problem.NO_PATH, resolveIndexed("msd:12", null).problem);
		assertEquals(StorageTree.Problem.NO_PATH, resolveIndexed("msd:12", new StorageTree.Location("Download/", "")).problem);
		assertEquals(StorageTree.Problem.NO_PATH, resolveIndexed("msd:12", new StorageTree.Location("Download/", "a/b")).problem);
		assertEquals(StorageTree.Problem.NO_PATH, resolve(StorageTree.AUTHORITY_DOWNLOADS, "msd:12").problem);
		assertEquals(StorageTree.Problem.NO_PATH, resolveIndexed("msf:12", null).problem);
		assertEquals(StorageTree.Problem.INVALID, resolveIndexed("msd:12", new StorageTree.Location("../x", "WC3dl")).problem);
		assertEquals(StorageTree.Problem.INVALID, resolveIndexed("msd:12", new StorageTree.Location("/etc", "WC3dl")).problem);
	}
}
