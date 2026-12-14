package com.etheller.warsmash.parsers.w3x.objectdata;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.units.StandardObjectData.WarcraftData;

/** The object editor files of a map, also when a map protector left a table that does not read. */
class MapObjectChangesetsTest {
	/** A custom object whose first change has no field id, as a protected map's doodad table has. */
	private static byte[] scrambledTable() {
		final ByteBuffer buffer = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN);
		buffer.putInt(2).putInt(0).putInt(1);
		buffer.put("IRcy".getBytes(StandardCharsets.US_ASCII)).put("D000".getBytes(StandardCharsets.US_ASCII));
		buffer.putInt(1).putInt(0).putInt(3).putInt(0).putInt(0);
		return java.util.Arrays.copyOf(buffer.array(), buffer.position());
	}

	private static MapObjectChangesets read(final Path folder) throws IOException {
		return MapObjectChangesets.read(new FolderDataSource(folder), false, null, null, new WarcraftData(null),
				new WarcraftData(null));
	}

	@Test
	void unreadableDoodadTableIsLeftOut(@TempDir final Path folder) throws IOException {
		Files.write(folder.resolve("war3map.w3d"), scrambledTable());
		final MapObjectChangesets changesets = read(folder);
		assertFalse(changesets.doodads.getCustom().iterator().hasNext());
	}

	@Test
	void unreadableUnitTableStopsTheLoad(@TempDir final Path folder) throws IOException {
		Files.write(folder.resolve("war3map.w3u"), scrambledTable());
		assertThrows(IOException.class, () -> read(folder));
	}
}
