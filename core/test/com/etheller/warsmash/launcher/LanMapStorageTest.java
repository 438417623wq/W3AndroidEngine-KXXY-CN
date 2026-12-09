package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.mapsetup.MapListContainer;

/** Where the maps a LAN game sends are kept, and where the hotkey layout is kept beside the keys. */
class LanMapStorageTest {
	@TempDir
	File temp;

	@Test
	void withAContentFolderReceivedMapsGoWhereThePlayersMapsAre() {
		final File content = new File(this.temp, "WC3");
		content.mkdirs();
		final File privateMaps = new File(this.temp, "files/Maps");

		final File download = LanMapStorage.downloadDir(content, privateMaps);

		assertEquals(new File(content, "Maps/Custom/Download"), download);
		assertTrue(download.isDirectory());
		assertFalse(privateMaps.exists(), "nothing is made in the private storage");
	}

	@Test
	void aReceivedMapIsInTheCustomMapList() throws IOException {
		final File content = new File(this.temp, "WC3");
		content.mkdirs();
		final File download = LanMapStorage.downloadDir(content, new File(this.temp, "files/Maps"));
		Files.write(new File(download, "Received.w3x").toPath(), new byte[] { 1 });
		Files.write(new File(download, "Half.w3x.part").toPath(), new byte[] { 1 });

		final FolderDataSource data = new FolderDataSource(content.toPath());
		final java.util.Collection<String> listed = data.getListfile(MapListContainer.LISTED_MAPS);

		assertEquals(Collections.singletonList("Maps\\Custom\\Download\\Received.w3x"), listed.stream()
				.map(path -> path.replace('/', '\\')).collect(java.util.stream.Collectors.toList()));
	}

	@Test
	void withoutAUsableContentFolderTheMapsStayPrivate() throws IOException {
		final File privateMaps = new File(this.temp, "files/Maps");
		final File own = new File(privateMaps, "Download");

		assertEquals(own, LanMapStorage.downloadDir(null, privateMaps));
		assertTrue(own.isDirectory());

		final File missing = new File(this.temp, "gone");
		assertEquals(own, LanMapStorage.downloadDir(missing, privateMaps));
		assertFalse(missing.exists(), "the content folder itself is never made");

		final File notAFolder = new File(this.temp, "file.txt");
		Files.write(notAFolder.toPath(), new byte[] { 1 });
		assertEquals(own, LanMapStorage.downloadDir(notAFolder, privateMaps));
	}

	private static LauncherStore store(final Map<String, Object> values) {
		return new LauncherStore() {
			@Override
			public String getString(final String key, final String fallback) {
				final Object value = values.get(key);
				return value instanceof String ? (String) value : fallback;
			}

			@Override
			public int getInt(final String key, final int fallback) {
				return fallback;
			}

			@Override
			public long getLong(final String key, final long fallback) {
				return fallback;
			}

			@Override
			public boolean getBoolean(final String key, final boolean fallback) {
				return fallback;
			}

			@Override
			public boolean contains(final String key) {
				return values.containsKey(key);
			}

			@Override
			public Object get(final String key) {
				return values.get(key);
			}

			@Override
			public Edit edit() {
				return new Edit() {
					@Override
					public Edit putString(final String key, final String value) {
						values.put(key, value);
						return this;
					}

					@Override
					public Edit putInt(final String key, final int value) {
						return this;
					}

					@Override
					public Edit putLong(final String key, final long value) {
						return this;
					}

					@Override
					public Edit putBoolean(final String key, final boolean value) {
						return this;
					}

					@Override
					public Edit remove(final String key) {
						values.remove(key);
						return this;
					}

					@Override
					public void commit() {
					}

					@Override
					public void apply() {
					}
				};
			}
		};
	}

	@Test
	void theLayoutLivesBesideTheKeysAndOutlivesThePreferences() {
		final File keys = new File(this.temp, "Profiles/" + CustomKeys.FILE);
		keys.getParentFile().mkdirs();
		final Map<String, Object> preferences = new HashMap<>();
		final LauncherStore engine = store(preferences);

		assertFalse(CustomKeys.gridLayout(keys, ""), "nothing chosen yet");
		assertFalse(CustomKeys.layoutFile(keys).exists());

		final KeyEditor editor = KeyEditor.open(keys, engine);
		editor.setGrid(true, engine);
		assertTrue(CustomKeys.layoutFile(keys).isFile());
		assertEquals(keys.getParentFile(), CustomKeys.layoutFile(keys).getParentFile());

		// After a reinstall the preferences are gone, the files are not.
		assertTrue(CustomKeys.gridLayout(keys, ""));
		assertTrue(KeyEditor.open(keys, store(new HashMap<>())).keys().grid());
		editor.setGrid(false, engine);
		assertFalse(CustomKeys.gridLayout(keys, "grid"), "the file wins over an older preference");
	}

	@Test
	void aLayoutOfAnEarlierVersionIsCopiedBesideTheKeys() {
		final File keys = new File(this.temp, "Profiles/" + CustomKeys.FILE);
		keys.getParentFile().mkdirs();

		assertTrue(CustomKeys.gridLayout(keys, "grid"));

		assertTrue(CustomKeys.layoutFile(keys).isFile());
		assertTrue(CustomKeys.gridLayout(keys, ""));
	}
}
