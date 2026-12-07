package com.etheller.warsmash.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

/**
 * A sound is decoded by what its file holds, not by the extension a map names it with.
 */
class AudioContentTest {
	/** MPEG-1 layer III, 128 kbit/s, 44.1 kHz, stereo: a frame of 417 bytes that decodes to silence. */
	private static byte[] mp3Frames(final int count) {
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		for (int i = 0; i < count; i++) {
			final byte[] frame = new byte[417];
			frame[0] = (byte) 0xFF;
			frame[1] = (byte) 0xFB;
			frame[2] = (byte) 0x90;
			out.writeBytes(frame);
		}
		return out.toByteArray();
	}

	private static byte[] id3Tag(final byte[] body) {
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.writeBytes(new byte[] { 'I', 'D', '3', 3, 0, 0, 0, 0, (byte) (body.length >> 7), (byte) (body.length & 0x7F) });
		out.writeBytes(body);
		return out.toByteArray();
	}

	private static byte[] concat(final byte[] first, final byte[] second) {
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.writeBytes(first);
		out.writeBytes(second);
		return out.toByteArray();
	}

	@Test
	void formatIsFoundByContent() {
		assertEquals(AudioContent.FLAC, AudioContent.of(new byte[] { 'f', 'L', 'a', 'C', 0, 0, 0, 0 }));
		assertEquals(AudioContent.OGG, AudioContent.of(new byte[] { 'O', 'g', 'g', 'S', 0, 2, 0, 0 }));
		assertEquals(AudioContent.WAV, AudioContent.of(new byte[] { 'R', 'I', 'F', 'F', 0, 0, 0, 0 }));
		assertEquals(AudioContent.MP3, AudioContent.of(mp3Frames(1)));
		assertEquals(AudioContent.MP3, AudioContent.of(id3Tag(new byte[30])));
		assertEquals(AudioContent.FLAC, AudioContent.of(concat(id3Tag(new byte[30]), new byte[] { 'f', 'L', 'a', 'C' })));
		assertNull(AudioContent.of(new byte[] { 1, 2, 3, 4, 5, 6, 7, 8 }));
	}

	@Test
	void mp3NamedFlacIsDecodedAsMp3() throws IOException {
		final byte[] file = concat(id3Tag(new byte[300]), mp3Frames(3));
		final OggPcm pcm = Flac.decode(file);
		assertEquals(2, pcm.channels);
		assertEquals(44100, pcm.sampleRate);
		assertTrue(pcm.size() > 0);
	}

	@Test
	void mp3NamedOggIsDecodedAsMp3() {
		final OggPcm pcm = Ogg.decode(new ByteArrayInputStream(mp3Frames(3)));
		assertEquals(44100, pcm.sampleRate);
		assertTrue(pcm.size() > 0);
	}

	@Test
	void mp3OfItsOwnNameIsStillRead() {
		final OggPcm pcm = Mp3.decode(new ByteArrayInputStream(concat(id3Tag(new byte[10]), mp3Frames(2))));
		assertEquals(44100, pcm.sampleRate);
	}
}
