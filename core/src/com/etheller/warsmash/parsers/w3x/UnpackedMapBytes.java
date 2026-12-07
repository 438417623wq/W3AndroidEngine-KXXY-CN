package com.etheller.warsmash.parsers.w3x;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.etheller.warsmash.datasources.DataSource;

/**
 * The bytes that stand for a map kept as separate files, where an archive map is one file: for each file in the order
 * of its name in lower case with backslashes, the name, a zero byte, the length as eight bytes and the contents. The
 * same files give the same bytes on every platform, which a checksum, a hash or a transfer of the map rely on.
 */
final class UnpackedMapBytes extends InputStream {
	private final DataSource files;
	private final List<String> names = new ArrayList<>();
	private final Map<String, String> stored = new TreeMap<>();
	private int next;
	private InputStream current = new ByteArrayInputStream(new byte[0]);

	UnpackedMapBytes(final DataSource files) {
		this.files = files;
		for (final String path : files.getListfile()) {
			this.stored.put(path.replace('/', '\\').toLowerCase(Locale.ROOT), path);
		}
		this.names.addAll(this.stored.keySet());
	}

	private boolean advance() throws IOException {
		while (true) {
			if (this.next >= this.names.size()) {
				return false;
			}
			final String name = this.names.get(this.next++);
			final ByteBuffer contents = this.files.read(this.stored.get(name));
			if (contents == null) {
				continue;
			}
			final byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
			final ByteBuffer header = ByteBuffer.allocate(nameBytes.length + 9);
			header.put(nameBytes).put((byte) 0).putLong(contents.remaining());
			final ByteBuffer body = contents.duplicate();
			final byte[] all = new byte[header.capacity() + body.remaining()];
			System.arraycopy(header.array(), 0, all, 0, header.capacity());
			body.get(all, header.capacity(), all.length - header.capacity());
			this.current = new ByteArrayInputStream(all);
			return true;
		}
	}

	@Override
	public int read() throws IOException {
		final byte[] one = new byte[1];
		return read(one, 0, 1) == -1 ? -1 : (one[0] & 0xFF);
	}

	@Override
	public int read(final byte[] buffer, final int offset, final int length) throws IOException {
		if (length == 0) {
			return 0;
		}
		while (true) {
			final int read = this.current.read(buffer, offset, length);
			if (read != -1) {
				return read;
			}
			if (!advance()) {
				return -1;
			}
		}
	}
}
