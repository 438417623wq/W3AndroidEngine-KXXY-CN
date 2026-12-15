package com.etheller.warsmash.android;

import java.io.IOException;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import com.etheller.warsmash.util.IconImageLoader;
import com.etheller.warsmash.util.ImageUtils;

/** Android's raster decoder also reads imported WebP images stored under BLP/TGA names. */
final class AndroidIconDecoder {
	private AndroidIconDecoder() {
	}

	static void install() {
		IconImageLoader.setRasterDecoder(AndroidIconDecoder::decode);
	}

	private static ImageUtils.RgbaImage decode(final byte[] bytes) throws IOException {
		final BitmapFactory.Options options = new BitmapFactory.Options();
		options.inJustDecodeBounds = true;
		BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
		if ((options.outWidth <= 0) || (options.outHeight <= 0)
				|| ((long) options.outWidth * options.outHeight > (1 << 24))) {
			throw new IOException("Unsupported raster icon or invalid dimensions");
		}
		options.inJustDecodeBounds = false;
		options.inPreferredConfig = Bitmap.Config.ARGB_8888;
		options.inPremultiplied = false;
		final Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
		if (bitmap == null) {
			throw new IOException("Android could not decode raster icon");
		}
		try {
			final int width = bitmap.getWidth();
			final int height = bitmap.getHeight();
			final int[] pixels = new int[width * height];
			bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
			return IconImageLoader.fromArgb(width, height, pixels);
		}
		finally {
			bitmap.recycle();
		}
	}
}
