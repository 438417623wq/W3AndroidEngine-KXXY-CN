package com.etheller.warsmash.parsers.w3x.w3i;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.google.common.io.LittleEndianDataInputStream;
import com.google.common.io.LittleEndianDataOutputStream;

class War3MapW3iTest {
	private static void string(final LittleEndianDataOutputStream out, final String value) throws IOException {
		out.write(value.getBytes("UTF-8"));
		out.write(0);
	}

	/** Writes a minimal map information file with two players and one force. */
	private static byte[] file(final int version, final int editor) throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		final LittleEndianDataOutputStream out = new LittleEndianDataOutputStream(bytes);
		out.writeInt(version);
		out.writeInt(3);
		out.writeInt(editor);
		if (version >= 27) {
			out.writeInt(1);
			out.writeInt(31);
			out.writeInt(0);
			out.writeInt(11527);
		}
		string(out, "name");
		string(out, "author");
		string(out, "description");
		string(out, "players");
		for (int i = 0; i < 8; i++) {
			out.writeFloat(i);
		}
		for (int i = 0; i < 6; i++) {
			out.writeInt(i);
		}
		out.writeInt(0);
		out.write('L');
		out.writeInt(-1);
		if (version >= 39) {
			out.writeInt(1);
		}
		if (version > 24) {
			string(out, "");
		}
		string(out, "");
		string(out, "");
		string(out, "");
		out.writeInt(0);
		if (version > 24) {
			string(out, "");
		}
		string(out, "");
		string(out, "");
		string(out, "");
		if (version > 24) {
			out.writeInt(0);
			out.writeFloat(3000);
			out.writeFloat(5000);
			out.writeFloat(0.5f);
			out.write(new byte[] { 0, 0, 0, (byte) 255 });
			if (version >= 39) {
				out.writeFloat(0);
				out.writeFloat(0);
				out.writeFloat(10000);
				out.writeFloat(10000);
				out.writeFloat(1);
				out.writeInt(0);
			}
			out.writeInt(0);
			string(out, "");
			out.write(0);
			out.write(new byte[] { (byte) 255, (byte) 255, (byte) 255, (byte) 255 });
		}
		if (version > 27) {
			out.write(new byte[4]);
		}
		if (version > 30) {
			out.writeInt(3);
			out.writeInt(1);
		}
		if (version >= 32) {
			out.writeInt(2500);
			out.writeInt(3000);
		}
		if (version >= 33) {
			out.writeInt(1200);
		}
		if (version >= 39) {
			for (int i = 0; i < 7; i++) {
				out.writeInt(i + 1);
			}
			out.write(new byte[] { 1, 2, 3, 4 });
			out.writeInt(9);
			out.write(new byte[] { 5, 6, 7, 8 });
		}
		out.writeInt(2);
		for (int i = 0; i < 2; i++) {
			out.writeInt(i);
			out.writeInt(1);
			out.writeInt(i + 1);
			if ((version >= 39) && (editor > 6127)) {
				out.writeInt(4);
			}
			out.writeInt(0);
			string(out, "p" + i);
			out.writeFloat(100 + i);
			out.writeFloat(200 + i);
			out.writeInt(0);
			out.writeInt(2 - i);
			if (version > 30) {
				out.writeInt(0);
				out.writeInt(0);
			}
		}
		out.writeInt(1);
		out.writeInt(0);
		out.writeInt(-1);
		string(out, "force");
		return bytes.toByteArray();
	}

	private static War3MapW3i parse(final int version, final int editor) throws IOException {
		return new War3MapW3i(new LittleEndianDataInputStream(new ByteArrayInputStream(file(version, editor))));
	}

	private static void assertPlayers(final War3MapW3i info) {
		assertEquals(2, info.getPlayers().size());
		assertEquals("p1", info.getPlayers().get(1).getName());
		assertEquals(2, info.getPlayers().get(1).getRace());
		assertEquals(101f, info.getPlayers().get(1).getStartLocation()[0]);
		assertEquals(1, info.getPlayers().get(1).getAllyHighPriorities());
		assertEquals(1, info.getForces().size());
	}

	@Test
	void version25HasNoGameVersion() throws IOException {
		final War3MapW3i info = parse(25, 6034);
		assertEquals("name", info.getName());
		assertPlayers(info);
	}

	@Test
	void version27CarriesTheGameVersionButNoLuaBytes() throws IOException {
		final War3MapW3i info = parse(27, 6071);
		assertEquals("name", info.getName());
		assertPlayers(info);
	}

	@Test
	void version28CarriesTheGameVersionAndLuaBytes() throws IOException {
		assertPlayers(parse(28, 6072));
	}

	@Test
	void version31CarriesEnemyPriorities() throws IOException {
		assertPlayers(parse(31, 6105));
	}

	@Test
	void version33CarriesTheCameraZoom() throws IOException {
		final War3MapW3i info = parse(33, 6117);
		assertPlayers(info);
		assertEquals(1, info.getForces().size());
	}

	@Test
	void version39CarriesTheRaceHudAndTheWaterSettings() throws IOException {
		assertPlayers(parse(39, 7003));
		assertPlayers(parse(39, 6127));
	}

	@Test
	void theFileWithoutTablesAfterTheForcesReads() throws IOException {
		final byte[] bytes = file(33, 6117);
		for (final int extra : new int[] { 0, 1, 3 }) {
			final byte[] cut = java.util.Arrays.copyOf(bytes, bytes.length + extra);
			final War3MapW3i info = new War3MapW3i(new LittleEndianDataInputStream(new ByteArrayInputStream(cut)));
			assertPlayers(info);
			assertEquals(0, info.getUpgradeAvailabilityChanges().size());
		}
	}

	@Test
	void aFileSavedAgainIsTheSame() throws IOException {
		for (final int[] version : new int[][] { { 25, 6034 }, { 28, 6072 }, { 31, 6105 }, { 33, 6117 },
				{ 39, 6127 }, { 39, 7003 } }) {
			final byte[] original = file(version[0], version[1]);
			final War3MapW3i info = new War3MapW3i(
					new LittleEndianDataInputStream(new ByteArrayInputStream(original)));
			final ByteArrayOutputStream saved = new ByteArrayOutputStream();
			final LittleEndianDataOutputStream out = new LittleEndianDataOutputStream(saved);
			info.save(out);
			out.flush();
			final byte[] head = java.util.Arrays.copyOf(saved.toByteArray(), original.length);
			org.junit.jupiter.api.Assertions.assertArrayEquals(original, head, "version " + version[0]);
		}
	}
}
