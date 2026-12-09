package com.etheller.warsmash.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.junit.jupiter.api.Test;

/**
 * A file named .wav plays by what it holds: an MP3 stream in a WAV (format tag 0x55) or bare, and every other WAV as before.
 */
class WavMpegTest {
	/** MPEG-1 layer III, 128 kbit/s, 44.1 kHz, stereo: frames of 417 bytes that decode to silence. */
	private static byte[] mp3Frames(final int count) {
		final byte[] out = new byte[417 * count];
		for (int i = 0; i < count; i++) {
			out[i * 417] = (byte) 0xFF;
			out[(i * 417) + 1] = (byte) 0xFB;
			out[(i * 417) + 2] = (byte) 0x90;
		}
		return out;
	}

	private static byte[] riff(final int tag, final int bits, final byte[] extra, final byte[] data) {
		final ByteBuffer out = ByteBuffer.allocate(48 + extra.length + data.length).order(ByteOrder.LITTLE_ENDIAN);
		out.put("RIFF".getBytes()).putInt(0).put("WAVE".getBytes()).put("fmt ".getBytes()).putInt(18 + extra.length);
		out.putShort((short) tag).putShort((short) 2).putInt(44100).putInt(16000).putShort((short) 1)
				.putShort((short) bits).putShort((short) extra.length).put(extra);
		out.put("data".getBytes()).putInt(data.length).put(data);
		return java.util.Arrays.copyOf(out.array(), out.position());
	}

	/** The 12 bytes a layer III WAV format carries after the common ones. */
	private static byte[] mpegExtra() {
		final ByteBuffer extra = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN);
		extra.putShort((short) 1).putInt(2).putShort((short) 417).putShort((short) 1).putShort((short) 1393);
		return extra.array();
	}

	private static int rate(final byte[] wav) {
		return ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).getInt(24);
	}

	private static int channels(final byte[] wav) {
		return ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).getShort(22);
	}

	@Test
	void mpegInAWavIsDecodedToPcm() throws IOException {
		final byte[] pcm = Wav.toPcm16(riff(0x55, 0, mpegExtra(), mp3Frames(4)));
		assertEquals(44100, rate(pcm));
		assertEquals(2, channels(pcm));
		assertTrue(pcm.length > 44);
		// the file the open path reads is a plain PCM WAV
		final Wav.WavInputStream stream = new Wav.WavInputStream(new java.io.ByteArrayInputStream(pcm), "test");
		assertEquals(44100, stream.sampleRate);
		assertEquals(pcm.length - 44, stream.dataRemaining);
	}

	@Test
	void mp3UnderAWavNameIsDecodedWithoutItsWrapper() throws IOException {
		final byte[] pcm = Wav.toPcm16(mp3Frames(3));
		assertEquals(44100, rate(pcm));
		assertTrue(pcm.length > 44);
	}

	@Test
	void pcmWavIsLeftAlone() throws IOException {
		final ByteArrayOutputStream data = new ByteArrayOutputStream();
		data.writeBytes(new byte[8]);
		final byte[] file = riff(1, 16, new byte[0], data.toByteArray());
		assertSame(file, Wav.toPcm16(file));
	}

	@Test
	void unknownContentIsRefused() {
		org.junit.jupiter.api.Assertions.assertThrows(IOException.class, () -> Wav.toPcm16(new byte[] { 1, 2, 3, 4, 5 }));
	}
}
