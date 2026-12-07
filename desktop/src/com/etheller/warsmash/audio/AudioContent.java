package com.etheller.warsmash.audio;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * The format a sound file really holds. Maps and game data name a sound by one extension and ship another format
 * under it (an MP3 stored as .flac), and the game plays it by what it holds, so the decoders are chosen by the
 * content: the extension only decides for a file that no format claims.
 */
enum AudioContent {
	FLAC("flac"), OGG("ogg"), MP3("mp3"), WAV("wav");

	private static final int PEEK = 10;

	final String extension;

	AudioContent(final String extension) {
		this.extension = extension;
	}

	/** The format of the start of a file, or null when it is none of these; a tag in front reads as MP3. */
	static AudioContent of(final byte[] head, final int length) {
		if ((length >= 3) && (head[0] == 'I') && (head[1] == 'D') && (head[2] == '3')) {
			return MP3;
		}
		if (is(head, 0, "fLaC")) {
			return FLAC;
		}
		if (is(head, 0, "OggS")) {
			return OGG;
		}
		if (is(head, 0, "RIFF")) {
			return WAV;
		}
		if ((length >= 2) && ((head[0] & 0xFF) == 0xFF) && ((head[1] & 0xE0) == 0xE0)) {
			return MP3;
		}
		return null;
	}

	/** The format of a file's bytes; an ID3 tag in front of FLAC is skipped by {@link #flacStart}. */
	static AudioContent of(final byte[] bytes) {
		if ((bytes.length >= 10) && (bytes[0] == 'I') && (bytes[1] == 'D') && (bytes[2] == '3')) {
			return flacStart(bytes) >= 0 ? FLAC : MP3;
		}
		return of(bytes, bytes.length);
	}

	/** Where "fLaC" begins after an optional ID3v2 tag, or -1 when the bytes are no FLAC stream. */
	static int flacStart(final byte[] bytes) {
		int offset = 0;
		if ((bytes.length >= 10) && (bytes[0] == 'I') && (bytes[1] == 'D') && (bytes[2] == '3')) {
			offset = 10 + ((bytes[6] & 0x7F) << 21 | (bytes[7] & 0x7F) << 14 | (bytes[8] & 0x7F) << 7 | (bytes[9] & 0x7F))
					+ (((bytes[5] & 0x10) != 0) ? 10 : 0);
		}
		return ((offset + 4 <= bytes.length) && is(bytes, offset, "fLaC")) ? offset : -1;
	}

	/** The format of an open stream, which is left at its start (it must support mark); null when unknown. */
	static AudioContent peek(final BufferedInputStream stream) throws IOException {
		stream.mark(PEEK + 1);
		final byte[] head = new byte[PEEK];
		int length = 0;
		while (length < PEEK) {
			final int count = stream.read(head, length, PEEK - length);
			if (count < 0) {
				break;
			}
			length += count;
		}
		stream.reset();
		return of(head, length);
	}

	/** The format of a file by its content, or by its extension when no format claims the content. */
	static String extensionOf(final FileHandle file) {
		final String named = file.extension().toLowerCase(Locale.ROOT);
		try (BufferedInputStream stream = new BufferedInputStream(file.read(), PEEK + 1)) {
			final AudioContent content = peek(stream);
			return content == null ? named : content.extension;
		}
		catch (final IOException | RuntimeException e) {
			return named;
		}
	}

	/**
	 * Decodes the stream by its content when that is another format than the decoder asked for, or returns null
	 * (the stream untouched) when it is the decoder's own format or none that is known.
	 */
	static OggPcm decodeOther(final BufferedInputStream stream, final AudioContent own) {
		try {
			final AudioContent content = peek(stream);
			if ((content == null) || (content == own) || (content == WAV)) {
				return null;
			}
			final byte[] bytes = stream.readAllBytes();
			return decode(of(bytes), bytes);
		}
		catch (final IOException e) {
			throw new GdxRuntimeException("Error reading audio data.", e);
		}
	}

	/** Decodes a file of another format than the decoder asked, which the content names. */
	static OggPcm decode(final AudioContent content, final byte[] bytes) throws IOException {
		if (content == null) {
			throw new IOException("Not a known audio format");
		}
		switch (content) {
		case FLAC:
			return Flac.decode(bytes);
		case OGG:
			return Ogg.decode(new ByteArrayInputStream(bytes));
		case MP3:
			return Mp3.decode(new ByteArrayInputStream(bytes));
		default:
			throw new IOException("A " + content + " file is not decoded to PCM here");
		}
	}

	private static boolean is(final byte[] bytes, final int offset, final String magic) {
		if (offset + magic.length() > bytes.length) {
			return false;
		}
		for (int i = 0; i < magic.length(); i++) {
			if (bytes[offset + i] != magic.charAt(i)) {
				return false;
			}
		}
		return true;
	}
}
