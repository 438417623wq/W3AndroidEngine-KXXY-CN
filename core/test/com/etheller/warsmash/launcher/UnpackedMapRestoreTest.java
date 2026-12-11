package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.zip.CRC32;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.parsers.w3x.UnpackedMapRestore;
import com.etheller.warsmash.parsers.w3x.War3Map;

/** A map kept as separate files that crosses the network as one stream is put back as the files it was. */
class UnpackedMapRestoreTest {
	@TempDir
	File temp;

	private File hostMap() throws IOException {
		final File folder = new File(this.temp, "host/maps/campaign/human01.w3m");
		Files.createDirectories(new File(folder, "war3mapimported").toPath());
		Files.write(new File(folder, "war3map.w3i").toPath(), new byte[] { 1, 2 });
		Files.write(new File(folder, "War3Map.j").toPath(), new byte[] { 3, 4, 5 });
		Files.write(new File(folder, "war3mapunits.doo").toPath(), new byte[0]);
		Files.write(new File(folder, "war3mapimported/Icon.blp").toPath(), new byte[300000]);
		return folder;
	}

	/** The bytes the host sends of the map: what the Battle.net host and the checksum read. */
	private File streamOf(final File hostFolder, final String name) throws IOException {
		final File received = new File(this.temp, "received/" + name);
		received.getParentFile().mkdirs();
		final War3Map map = new War3Map(new FolderDataSource(this.temp.toPath()), hostFolder);
		try (InputStream in = map.openContents()) {
			Files.copy(in, received.toPath());
		}
		return received;
	}

	private static long checksum(final War3Map map) {
		return map.computeChecksum(new CRC32());
	}

	private File write(final String name, final byte[] bytes) throws IOException {
		final File file = new File(this.temp, name);
		file.getParentFile().mkdirs();
		Files.write(file.toPath(), bytes);
		return file;
	}

	private static byte[] stream(final Object... nameAndLength) throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		final DataOutputStream out = new DataOutputStream(bytes);
		for (int i = 0; i < nameAndLength.length; i += 2) {
			final byte[] contents = (byte[]) nameAndLength[i + 1];
			out.write(((String) nameAndLength[i]).getBytes(StandardCharsets.UTF_8));
			out.writeByte(0);
			out.writeLong(contents.length);
			out.write(contents);
		}
		return bytes.toByteArray();
	}

	@Test
	void theReceivedStreamBecomesTheFolderOfTheHost() throws Exception {
		final File host = hostMap();
		final File received = streamOf(host, "human01.w3m");
		assertTrue(received.isFile());

		assertTrue(UnpackedMapRestore.restoreInPlace(received));

		assertTrue(received.isDirectory(), "the file is now the folder of the map");
		assertArrayEquals(new byte[] { 3, 4, 5 }, Files.readAllBytes(new File(received, "war3map.j").toPath()));
		assertEquals(300000, new File(received, "war3mapimported/icon.blp").length());
		assertTrue(new File(received, "war3mapunits.doo").isFile());
		assertEquals(0, new File(received, "war3mapunits.doo").length());
		assertFalse(new File(this.temp, "received/human01.w3m.unpack").exists());
		final FolderDataSource base = new FolderDataSource(this.temp.toPath());
		assertEquals(checksum(new War3Map(base, host)), checksum(new War3Map(base, received)),
				"the guest has the checksum the host announced");
	}

	@Test
	void anArchiveIsLeftAsItIs() throws Exception {
		final byte[] archive = new byte[4096];
		Arrays.fill(archive, (byte) 7);
		System.arraycopy("HM3W".getBytes(StandardCharsets.US_ASCII), 0, archive, 0, 4);
		System.arraycopy("MPQ\u001A".getBytes(StandardCharsets.ISO_8859_1), 0, archive, 512, 4);
		final File file = write("received/Archive.w3x", archive);

		assertFalse(UnpackedMapRestore.restoreInPlace(file));

		assertTrue(file.isFile());
		assertArrayEquals(archive, Files.readAllBytes(file.toPath()));
	}

	@Test
	void anIncompleteStreamIsLeftAsItIs() throws Exception {
		final File complete = streamOf(hostMap(), "human01.w3m");
		final byte[] bytes = Files.readAllBytes(complete.toPath());
		for (final int cut : new int[] { 0, 5, 12, bytes.length - 1 }) {
			final File file = write("cut" + cut + "/human01.w3m", Arrays.copyOf(bytes, cut));
			assertFalse(UnpackedMapRestore.restoreInPlace(file), "cut at " + cut);
			assertTrue(file.isFile());
		}
		final byte[] extra = Arrays.copyOf(bytes, bytes.length + 3);
		final File file = write("extra/human01.w3m", extra);
		assertFalse(UnpackedMapRestore.restoreInPlace(file), "bytes after the last file");
		assertTrue(file.isFile());
	}

	@Test
	void aNameThatLeavesTheFolderIsNotRestored() throws Exception {
		final byte[] contents = { 1 };
		for (final String name : new String[] { "..\\evil.txt", "a\\..\\..\\evil.txt", "\\evil.txt", "c:\\evil.txt",
				"a//b", "a\\\\b", "a\\.\\b", "Upper.txt", "war3map.j\\" }) {
			final File file = write("evil/map.w3x", stream(name, contents));
			assertFalse(UnpackedMapRestore.restoreInPlace(file), name);
			assertTrue(file.isFile(), name);
		}
		assertFalse(new File(this.temp, "evil/evil.txt").exists());
		assertFalse(new File(this.temp, "evil.txt").exists());
	}

	@Test
	void theSameNameTwiceIsNotRestored() throws Exception {
		final File file = write("dup/map.w3x", stream("war3map.j", new byte[] { 1 }, "war3map.j", new byte[] { 2 }));
		assertFalse(UnpackedMapRestore.restoreInPlace(file));
		assertTrue(file.isFile());
	}

	@Test
	void aLeftoverOfAnEarlierTryDoesNotGetInTheWay() throws Exception {
		final File received = streamOf(hostMap(), "human01.w3m");
		write("received/human01.w3m.unpack/old.txt", new byte[] { 9 });

		assertTrue(UnpackedMapRestore.restoreInPlace(received));

		assertTrue(received.isDirectory());
		assertFalse(new File(received, "old.txt").exists());
	}
}
