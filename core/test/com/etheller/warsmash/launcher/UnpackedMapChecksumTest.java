package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.datasources.UnpackedMapDataSource;
import com.etheller.warsmash.parsers.w3x.War3Map;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.GameReplays;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.mapsetup.MapListContainer;

/** A map kept as separate files has a checksum, a hash and a place in the map lists, also in data that has no file on disk. */
class UnpackedMapChecksumTest {
	@TempDir
	File temp;

	/** Game data that holds its files in memory, as a storage does that cannot give a file on disk. */
	private static final class MemoryData implements DataSource {
		private final Map<String, byte[]> files = new LinkedHashMap<>();

		MemoryData put(final String path, final int... bytes) {
			final byte[] data = new byte[bytes.length];
			for (int i = 0; i < bytes.length; i++) {
				data[i] = (byte) bytes[i];
			}
			this.files.put(path.toLowerCase(Locale.ROOT), data);
			return this;
		}

		private static String key(final String path) {
			return path.replace('/', '\\').toLowerCase(Locale.ROOT);
		}

		private byte[] get(final String path) {
			for (final Map.Entry<String, byte[]> entry : this.files.entrySet()) {
				if (key(entry.getKey()).equals(key(path))) {
					return entry.getValue();
				}
			}
			return null;
		}

		@Override
		public InputStream getResourceAsStream(final String filepath) {
			final byte[] data = get(filepath);
			return data == null ? null : new ByteArrayInputStream(data);
		}

		@Override
		public File getFile(final String filepath) throws IOException {
			throw new IOException("no file on disk");
		}

		@Override
		public File getDirectory(final String filepath) {
			return null;
		}

		@Override
		public ByteBuffer read(final String path) {
			final byte[] data = get(path);
			return data == null ? null : ByteBuffer.wrap(data);
		}

		@Override
		public boolean has(final String filepath) {
			return get(filepath) != null;
		}

		@Override
		public Collection<String> getListfile() {
			return new ArrayList<>(this.files.keySet());
		}

		@Override
		public void close() {
		}
	}

	private static MemoryData memoryData() {
		return new MemoryData().put("maps\\campaign\\human01.w3m\\war3map.w3i", 1, 2)
				.put("maps\\campaign\\human01.w3m\\war3map.j", 3, 4, 5)
				.put("maps\\campaign\\human01.w3m\\war3mapunits.doo", 6)
				.put("maps\\(2)bootybay.w3m\\war3map.w3i", 7)
				.put("maps\\wc3probes\\test.w3x\\war3map.w3i", 8)
				.put("units\\war3map.w3i", 9);
	}

	private static long checksum(final War3Map map) {
		return map.computeChecksum(new CRC32());
	}

	@Test
	void aMapOfAnDataWithoutFilesOnDiskIsOpenedAndChecksummed() {
		final MemoryData data = memoryData();
		assertTrue(War3Map.hasMap(data, "Maps\\Campaign\\Human01.w3m"));
		final War3Map map = new War3Map(data, "Maps\\Campaign\\Human01.w3m");
		assertTrue(map.hasJassScript());
		assertNotEquals(0L, checksum(map));
		assertEquals(checksum(map), checksum(map));
	}

	@Test
	void theSameFilesGiveTheSameChecksumWhereverTheyAreKept() throws Exception {
		final File folder = new File(this.temp, "maps/campaign/human01.w3m");
		Files.createDirectories(folder.toPath());
		// Written in another order and with other case in the names than the memory data lists them.
		Files.write(new File(folder, "war3mapunits.doo").toPath(), new byte[] { 6 });
		Files.write(new File(folder, "war3map.j").toPath(), new byte[] { 3, 4, 5 });
		Files.write(new File(folder, "War3Map.w3i").toPath(), new byte[] { 1, 2 });
		final War3Map fromFolder = new War3Map(new FolderDataSource(this.temp.toPath()), "maps\\campaign\\human01.w3m");
		final War3Map fromFile = new War3Map(new FolderDataSource(this.temp.toPath()), folder);
		final War3Map fromMemory = new War3Map(memoryData(), "maps\\campaign\\human01.w3m");
		assertEquals(checksum(fromMemory), checksum(fromFolder));
		assertEquals(checksum(fromMemory), checksum(fromFile));
	}

	@Test
	void aChangedFileChangesTheChecksum() {
		final long before = checksum(new War3Map(memoryData(), "maps\\campaign\\human01.w3m"));
		final long after = checksum(new War3Map(memoryData().put("maps\\campaign\\human01.w3m\\war3map.j", 3, 4, 6),
				"maps\\campaign\\human01.w3m"));
		assertNotEquals(before, after);
	}

	@Test
	void theReplayHashOfAnUnpackedMapIsNotEmpty() throws Exception {
		final MemoryData data = memoryData();
		final String hash = GameReplays.mapHash(data, "maps\\campaign\\human01.w3m");
		assertEquals(16, hash.length());
		assertEquals(hash, GameReplays.mapHash(data, "Maps\\Campaign\\Human01.w3m"));
		assertNotEquals(hash, GameReplays.mapHash(data, "maps\\(2)bootybay.w3m"));
		assertEquals("", GameReplays.mapHash(data, "maps\\campaign\\none.w3m"));
		assertTrue(GameReplays.mapChecksum(data, "maps\\campaign\\human01.w3m")[1] > 0);
	}

	@Test
	void theMapListsOfferUnpackedMaps() {
		final Collection<String> listed = MapListContainer.listedMaps(memoryData());
		assertEquals(2, listed.size());
		assertTrue(listed.contains("maps\\campaign\\human01.w3m"));
		assertTrue(listed.contains("maps\\(2)bootybay.w3m"));
		assertFalse(War3Map.unpackedMaps(memoryData()).contains("units"));
	}

	@Test
	void theFilesOfTheMapAreListedWhateverTheCaseOfItsPath() {
		final DataSource files = new UnpackedMapDataSource(memoryData(), "Maps/Campaign/Human01.w3m");
		final List<String> listed = new ArrayList<>(files.getListfile());
		assertEquals(3, listed.size());
		assertTrue(listed.contains("war3map.j"));
		assertEquals(1, files.getListfile(DataSource.PathFilter.endingWith(".doo")).size());
		assertTrue(files.has("WAR3MAP.J"));
	}
}
