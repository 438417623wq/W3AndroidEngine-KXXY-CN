package com.etheller.warsmash.viewer5.handlers.blp;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;

import org.junit.jupiter.api.Test;

/** Damaged JPEG data is refused with an IOException, whatever the damage. */
class JpegDecoderDamagedTest {
	private static byte[] bytes(final int... values) {
		final byte[] result = new byte[values.length];
		for (int i = 0; i < values.length; i++) {
			result[i] = (byte) values[i];
		}
		return result;
	}

	@Test
	void aHuffmanTableWithTooManyValuesIsRefused() {
		final int[] header = { 0xFF, 0xD8, 0xFF, 0xC4, 0x01, 0x22, 0x00 };
		final int[] data = new int[header.length + 16 + 4];
		System.arraycopy(header, 0, data, 0, header.length);
		for (int i = 0; i < 16; i++) {
			data[header.length + i] = 255;
		}
		assertThrows(IOException.class, () -> JpegDecoder.decode(bytes(data)));
	}

	@Test
	void aSegmentCutShortIsRefused() {
		assertThrows(IOException.class, () -> JpegDecoder.decode(bytes(0xFF, 0xD8, 0xFF, 0xC4, 0x01)));
		assertThrows(IOException.class, () -> JpegDecoder.decode(bytes(0xFF, 0xD8, 0xFF, 0xDB, 0x00, 0x43, 0x00, 1, 2)));
	}

	@Test
	void aScanWithoutItsTablesIsRefused() {
		final int[] data = { 0xFF, 0xD8, //
				0xFF, 0xC0, 0x00, 0x0B, 0x08, 0x00, 0x08, 0x00, 0x08, 0x01, 0x01, 0x11, 0x00, //
				0xFF, 0xDA, 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00, 0x12, 0x34, 0xFF, 0xD9 };
		assertThrows(IOException.class, () -> JpegDecoder.decode(bytes(data)));
	}
}
