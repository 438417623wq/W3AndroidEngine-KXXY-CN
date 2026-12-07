package com.hiveworkshop.rms.parsers.mdlx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/** MDL is text: a block it does not know is passed over by its braces, and bytes that are not text are not a model. */
class MdlTextBlocksTest {
	@Test
	void anUnknownBlockIsSkippedAndTheBlocksAfterItAreRead() {
		final String text = "Version {\n\tFormatVersion 800,\n}\n"
				+ "NewThing \"name\" {\n\tNested {\n\t\tValue 1,\n\t}\n\tOther 2,\n}\n"
				+ "Model \"Kept\" {\n\tNumGeosets 0,\n}\n";
		final MdlxModel model = new MdlxModel(ByteBuffer.wrap(text.getBytes(StandardCharsets.US_ASCII)));
		assertEquals(800, model.version);
		assertEquals("Kept", model.name);
	}

	@Test
	void bytesThatAreNeitherMdxNorTextAreRefusedAsNotAModel() {
		final byte[] packed = { 0x65, (byte) 0xbc, 0x71, (byte) 0xbc, 0x0e, 0x2d, 0x30, (byte) 0x8f, 0x00, 0x21 };
		final IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> new MdlxModel(ByteBuffer.wrap(packed)));
		assertTrue(error.getMessage().startsWith("Not a model"), error.getMessage());
	}
}
