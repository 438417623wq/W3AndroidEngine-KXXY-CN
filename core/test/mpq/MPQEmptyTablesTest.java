package mpq;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.junit.jupiter.api.Test;

/** An archive header that gives its hash table no entries is refused with a named error, not an index error later. */
class MPQEmptyTablesTest {
	@Test
	void aHashTableOfSizeZeroIsRefused() {
		final MPQArchiveTest.Builder builder = new MPQArchiveTest.Builder(0);
		final byte[] archive = builder.build(new byte[0]);
		final MPQException error = assertThrows(MPQException.class,
				() -> new MPQArchive(new SeekableInMemoryByteChannel(archive)));
		assertTrue(error.getMessage().contains("hashtable size"), error.getMessage());
	}
}
