package com.etheller.warsmash.audio;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** A decoded ogg sound, ready to be given to OpenAL. */
final class OggPcm {
	private byte[] pcm;
	private final int length;
	private ByteBuffer direct;
	final int channels;
	final int sampleRate;

	OggPcm(final byte[] pcm, final int channels, final int sampleRate) {
		this(pcm, pcm.length, channels, sampleRate);
	}

	/** The first length bytes of pcm are the samples; the array is kept as it is, with no trimmed copy of it. */
	OggPcm(final byte[] pcm, final int length, final int channels, final int sampleRate) {
		this.pcm = pcm;
		this.length = length;
		this.channels = channels;
		this.sampleRate = sampleRate;
	}

	/** The bytes the sound holds, as {@link #buffer()} gives them (whole sample frames only). */
	int size() {
		return this.direct != null ? this.direct.limit() : this.length - (this.length % frameBytes());
	}

	private int frameBytes() {
		return this.channels > 1 ? 4 : 2;
	}

	/**
	 * Makes the native buffer OpenAL reads from, which for a long ambient loop is a copy of megabytes: done by the
	 * helper that decoded the sound, the game thread is left with the upload only.
	 */
	void prepare() {
		if (this.direct == null) {
			final int bytes = size();
			final ByteBuffer buffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
			buffer.put(this.pcm, 0, bytes);
			buffer.flip();
			this.direct = buffer;
			this.pcm = null;
		}
	}

	/** @return how loud the sound is over its length, for a sound whose bytes are not made into a native buffer */
	com.etheller.warsmash.parsers.facefx.SpeechEnvelope speechEnvelope() {
		return (this.pcm == null) ? null
				: com.etheller.warsmash.parsers.facefx.SpeechEnvelope.ofPcm16(this.pcm, this.length,
						this.channels > 1 ? 2 : 1, this.sampleRate);
	}

	ByteBuffer buffer() {
		prepare();
		return this.direct;
	}

	/** The samples as a 16 bit PCM WAV file, for the paths that take a WAV (a file of another format named .wav). */
	byte[] toWav() {
		final int bytes = size();
		final int channelCount = this.channels > 1 ? 2 : 1;
		final ByteBuffer out = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN);
		out.put(new byte[] { 'R', 'I', 'F', 'F' }).putInt(36 + bytes).put(new byte[] { 'W', 'A', 'V', 'E' });
		out.put(new byte[] { 'f', 'm', 't', ' ' }).putInt(16).putShort((short) 1).putShort((short) channelCount);
		out.putInt(this.sampleRate).putInt(this.sampleRate * channelCount * 2).putShort((short) (channelCount * 2))
				.putShort((short) 16);
		out.put(new byte[] { 'd', 'a', 't', 'a' }).putInt(bytes);
		if (this.pcm != null) {
			out.put(this.pcm, 0, bytes);
		}
		else {
			out.put(this.direct.duplicate().position(0).limit(bytes));
		}
		return out.array();
	}

	/** Collects decoded samples and hands over its array whole, where toByteArray would copy it. */
	static final class Collector extends java.io.ByteArrayOutputStream {
		Collector(final int capacity) {
			super(capacity);
		}

		OggPcm toPcm(final int channels, final int sampleRate) {
			return new OggPcm(this.buf, this.count, channels, sampleRate);
		}
	}
}
