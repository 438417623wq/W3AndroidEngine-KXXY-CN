package com.hiveworkshop.blizzard.casc.vfs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

import org.junit.jupiter.api.Test;

/** The ESpec index byte of a storage entry follows the TVFS header flags, not a setting. */
class TVFSDecoderTest {
	private static final int WRITE_SUPPORT = 0x2;
	private static final int KEY_SIZE = 9;

	/** One file "a" with one reference whose storage entry has the given actual size. */
	private static ByteBuffer tvfs(final int flags, final boolean especByte) {
		final ByteArrayOutputStream path = new ByteArrayOutputStream();
		path.write(1);
		path.write('a');
		path.write(0xFF);
		path.write(0);
		path.write(0);
		path.write(0);
		path.write(0);

		final ByteArrayOutputStream logical = new ByteArrayOutputStream();
		logical.write(1);
		writeInt(logical, 0);
		writeInt(logical, 1234);
		logical.write(0);

		final ByteArrayOutputStream storage = new ByteArrayOutputStream();
		for (int i = 0; i < KEY_SIZE; i++) {
			storage.write(i + 1);
		}
		writeInt(storage, 100);
		if (especByte) {
			storage.write(0);
		}
		writeInt(storage, 1234);

		final int headerSize = 38;
		final ByteBuffer file = ByteBuffer.allocate(headerSize + path.size() + logical.size() + storage.size());
		file.put(new byte[] { 'T', 'V', 'F', 'S' });
		file.put((byte) 1);
		file.put((byte) headerSize);
		file.put((byte) KEY_SIZE);
		file.put((byte) 9);
		file.putInt(flags);
		file.putInt(headerSize);
		file.putInt(path.size());
		file.putInt(headerSize + path.size());
		file.putInt(logical.size());
		file.putInt(headerSize + path.size() + logical.size());
		file.putInt(storage.size());
		file.putShort((short) 1);
		file.put(path.toByteArray());
		file.put(logical.toByteArray());
		file.put(storage.toByteArray());
		file.flip();
		return file;
	}

	private static void writeInt(final ByteArrayOutputStream out, final int value) {
		out.write(value >>> 24);
		out.write(value >>> 16);
		out.write(value >>> 8);
		out.write(value);
	}

	private static long actualSize(final TVFSDecoder decoder, final ByteBuffer file) throws IOException {
		final TVFSFile loaded = decoder.loadFile(file);
		final FileNode node = (FileNode) loaded.getRootNode(0);
		assertEquals(1, node.getFileReferenceCount());
		return node.getFileReference(0).getActualSize();
	}

	@Test
	void entriesWithWriteSupportCarryTheEspecIndex() throws IOException {
		assertEquals(1234, actualSize(new TVFSDecoder(false), tvfs(WRITE_SUPPORT | 5, true)));
	}

	@Test
	void entriesWithoutWriteSupportHaveNoEspecIndex() throws IOException {
		assertEquals(1234, actualSize(new TVFSDecoder(false), tvfs(8, false)));
	}

	@Test
	void theOverrideForcesEntriesWithoutTheIndex() throws IOException {
		assertEquals(1234, actualSize(new TVFSDecoder(true), tvfs(WRITE_SUPPORT | 5, false)));
	}
}
