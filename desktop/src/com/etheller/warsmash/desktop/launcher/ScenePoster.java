package com.etheller.warsmash.desktop.launcher;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import org.bytedeco.ffmpeg.avcodec.AVCodec;
import org.bytedeco.ffmpeg.avcodec.AVCodecParameters;
import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avformat.AVFormatContext;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avformat;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacpp.PointerPointer;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.desktop.FfmpegMovieDecoders;
import com.etheller.warsmash.movie.MovieDecoders;
import com.etheller.warsmash.movie.MoviePicture;
import com.etheller.warsmash.util.ArgbImage;

/** The first picture of a scene recording as plain pixels, for the windows that show it as a backdrop. */
final class ScenePoster {
	private ScenePoster() {
	}

	/** @return the first picture of the recording, or null when the data has none or it cannot be decoded */
	static ArgbImage first(final DataSource data, final String path) throws IOException {
		if (!data.has(path)) {
			return null;
		}
		final File file = data.getFile(path);
		if ((file != null) && file.isFile()) {
			return decode(file);
		}
		final File copy = File.createTempFile("poster", ".webm");
		try {
			try (InputStream in = data.getResourceAsStream(path)) {
				if (in == null) {
					return null;
				}
				Files.copy(in, copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
			return decode(copy);
		}
		finally {
			copy.delete();
		}
	}

	private static ArgbImage decode(final File file) throws IOException {
		final AVFormatContext format = new AVFormatContext(null);
		if (avformat.avformat_open_input(format, file.getAbsolutePath(), null, null) < 0) {
			throw new IOException("Unable to open " + file);
		}
		final AVPacket packet = avcodec.av_packet_alloc();
		try {
			if (avformat.avformat_find_stream_info(format, (PointerPointer<?>) null) < 0) {
				throw new IOException("Unable to read " + file);
			}
			final int stream = avformat.av_find_best_stream(format, avutil.AVMEDIA_TYPE_VIDEO, -1, -1, (AVCodec) null,
					0);
			if (stream < 0) {
				return null;
			}
			final AVCodecParameters parameters = format.streams(stream).codecpar();
			if (parameters.codec_id() != avcodec.AV_CODEC_ID_VP9) {
				return null;
			}
			final MoviePicture picture = new MoviePicture();
			try (MovieDecoders.VideoDecoder decoder = new FfmpegMovieDecoders(1).openVideo("VP90", parameters.width(),
					parameters.height())) {
				long number = 0;
				while (avformat.av_read_frame(format, packet) >= 0) {
					try {
						if ((packet.stream_index() == stream) && (packet.size() > 0)) {
							decoder.send(packet.data().capacity(packet.size()).asByteBuffer(), number++);
							if (decoder.receive(picture) == MovieDecoders.VideoDecoder.PICTURE) {
								return pixels(picture);
							}
						}
					}
					finally {
						avcodec.av_packet_unref(packet);
					}
				}
				decoder.send(null, -1);
				return decoder.receive(picture) == MovieDecoders.VideoDecoder.PICTURE ? pixels(picture) : null;
			}
		}
		finally {
			avcodec.av_packet_free(packet);
			avformat.avformat_close_input(format);
		}
	}

	/** The planes of a picture as colours, by the picture's own range and colour standard. */
	private static ArgbImage pixels(final MoviePicture picture) {
		final int width = picture.getWidth();
		final int height = picture.getHeight();
		final ByteBuffer y = picture.getY();
		final ByteBuffer u = picture.getU();
		final ByteBuffer v = picture.getV();
		final int chromaWidth = picture.getChromaWidth();
		final float kr = picture.isBt709() ? 0.2126f : 0.299f;
		final float kb = picture.isBt709() ? 0.0722f : 0.114f;
		final float kg = 1 - kr - kb;
		final float lumaScale = picture.isFullRange() ? 1 : 255f / 219f;
		final float lumaBase = picture.isFullRange() ? 0 : 16;
		final float chromaScale = picture.isFullRange() ? 1 : 255f / 224f;
		final int[] argb = new int[width * height];
		for (int row = 0; row < height; row++) {
			for (int column = 0; column < width; column++) {
				final float luma = ((y.get((row * width) + column) & 0xFF) - lumaBase) * lumaScale;
				final int chroma = ((row / 2) * chromaWidth) + (column / 2);
				final float cb = ((u.get(chroma) & 0xFF) - 128) * chromaScale;
				final float cr = ((v.get(chroma) & 0xFF) - 128) * chromaScale;
				final float r = luma + (2 * (1 - kr) * cr);
				final float b = luma + (2 * (1 - kb) * cb);
				final float g = (luma - (kr * r) - (kb * b)) / kg;
				argb[(row * width) + column] = 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
			}
		}
		return new ArgbImage(width, height, argb);
	}

	private static int clamp(final float value) {
		return Math.max(0, Math.min(255, Math.round(value)));
	}
}