package com.etheller.warsmash.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.graphics.Pixmap;
import com.etheller.warsmash.datasources.AssetPathFallback;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.viewer5.handlers.blp.BlpDecoder;
import com.etheller.warsmash.viewer5.handlers.blp.DdsDecoder;
import com.etheller.warsmash.viewer5.handlers.tga.TgaFile;

/** UI icons may name imported raster files, or contain a different format than their extension suggests. */
public final class IconImageLoader {

	@FunctionalInterface
	public interface RasterDecoder {
		ImageUtils.RgbaImage decode(byte[] bytes) throws IOException;
	}

	private static volatile RasterDecoder rasterDecoder = IconImageLoader::decodeRaster;

	private IconImageLoader() {
	}

	/** Android supplies its bitmap decoder, including WebP; desktop uses libGDX's PNG/JPEG/BMP decoder. */
	public static void setRasterDecoder(final RasterDecoder decoder) {
		rasterDecoder = decoder == null ? IconImageLoader::decodeRaster : decoder;
	}

	public static ImageUtils.RgbaImage load(final DataSource data, final String path) throws IOException {
		if ((path == null) || path.trim().isEmpty()) {
			return null;
		}
		final String normalized = AssetPathFallback.normalize(path.trim());
		final int dot = normalized.lastIndexOf('.');
		final String stem = dot > normalized.lastIndexOf('\\') ? normalized.substring(0, dot) : normalized;
		final Set<String> candidates = new LinkedHashSet<>();
		candidates.add(normalized);
		for (final String extension : new String[] { ".blp", ".tga", ".dds", ".png", ".jpg", ".jpeg", ".bmp", ".webp" }) {
			candidates.add(stem + extension);
		}
		IOException failure = null;
		final List<String> remaining = new ArrayList<>(candidates);
		while (!remaining.isEmpty()) {
			// Ask across all extensions together: a map's PNG/TGA must win over the base game's BLP.
			final String found = data.findFirst(remaining.toArray(new String[0]));
			if (found == null) {
				break;
			}
			remaining.remove(found);
			try {
				return read(data, found);
			}
			catch (final IOException | RuntimeException e) {
				failure = new IOException("Cannot decode icon " + found + ": " + e.getMessage(), e);
			}
		}
		// Retain the engine's graphics-package and versioned asset lookup after map-local alternatives.
		final String fallback = AssetPathFallback.find(data, normalized);
		if ((fallback != null) && !candidates.contains(fallback)) {
			try {
				return read(data, fallback);
			}
			catch (final IOException | RuntimeException e) {
				failure = new IOException("Cannot decode icon " + fallback + ": " + e.getMessage(), e);
			}
		}
		throw failure == null ? new IOException("Missing icon " + path) : failure;
	}

	private static ImageUtils.RgbaImage read(final DataSource data, final String path) throws IOException {
		final byte[] bytes;
		try (InputStream stream = data.getResourceAsStream(path)) {
			if (stream == null) {
				throw new IOException("Icon entry cannot be opened");
			}
			bytes = StreamBytes.readAll(stream);
		}
		final ByteBuffer buffer = ByteBuffer.wrap(bytes);
		if (BlpDecoder.isBlp(buffer)) {
			final BlpDecoder image = BlpDecoder.decode(buffer);
			return new ImageUtils.RgbaImage(image.getWidth(), image.getHeight(), image.getRgba(), false);
		}
		if ((bytes.length >= 4) && (bytes[0] == 'D') && (bytes[1] == 'D') && (bytes[2] == 'S') && (bytes[3] == ' ')) {
			final DdsDecoder image = DdsDecoder.decode(buffer, 0, false);
			if (image == null) {
				throw new IOException("Unsupported DDS icon");
			}
			return new ImageUtils.RgbaImage(image.getWidth(), image.getHeight(), image.getRgba(), false);
		}
		if (looksLikeTga(bytes)) {
			final ArgbImage image = TgaFile.readTGAPixels(path, new ByteArrayInputStream(bytes));
			return fromArgb(image.getWidth(), image.getHeight(), image.getPixels());
		}
		return rasterDecoder.decode(bytes);
	}

	private static boolean looksLikeTga(final byte[] bytes) {
		if ((bytes.length < 18) || ((bytes[1] & 255) > 1)) {
			return false;
		}
		final int type = bytes[2] & 255;
		return (type == 1) || (type == 2) || (type == 3) || (type == 9) || (type == 10) || (type == 11);
	}

	public static ImageUtils.RgbaImage fromArgb(final int width, final int height, final int[] pixels) {
		final ByteBuffer rgba = ByteBuffer.allocateDirect(pixels.length * 4);
		for (final int pixel : pixels) {
			rgba.put((byte) (pixel >> 16)).put((byte) (pixel >> 8)).put((byte) pixel).put((byte) (pixel >>> 24));
		}
		rgba.flip();
		return new ImageUtils.RgbaImage(width, height, rgba, false);
	}

	private static ImageUtils.RgbaImage decodeRaster(final byte[] bytes) throws IOException {
		Pixmap decoded = null;
		Pixmap rgba = null;
		try {
			decoded = new Pixmap(bytes, 0, bytes.length);
			rgba = decoded;
			if (decoded.getFormat() != Pixmap.Format.RGBA8888) {
				rgba = new Pixmap(decoded.getWidth(), decoded.getHeight(), Pixmap.Format.RGBA8888);
				rgba.setBlending(Pixmap.Blending.None);
				rgba.drawPixmap(decoded, 0, 0);
			}
			final ByteBuffer pixels = ByteBuffer.allocateDirect(rgba.getWidth() * rgba.getHeight() * 4);
			pixels.put(rgba.getPixels().duplicate()).flip();
			return new ImageUtils.RgbaImage(rgba.getWidth(), rgba.getHeight(), pixels, false);
		}
		catch (final RuntimeException e) {
			throw new IOException("Unsupported or damaged raster icon", e);
		}
		finally {
			if ((rgba != null) && (rgba != decoded)) {
				rgba.dispose();
			}
			if (decoded != null) {
				decoded.dispose();
			}
		}
	}
}
