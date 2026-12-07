package com.etheller.warsmash.android;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.etheller.warsmash.launcher.SkinArt;

/**
 * Pictures drawn in a skin's colours for the art that the game data of an older extraction lacks, so that a page never
 * shows an empty or black box where a picture belongs.
 */
final class FallbackArt {
	private static final int SIZE = 192;
	/** The metals of the mastery tiers: unranked, then the seven ranks. */
	private static final int[] TIER_LIGHT = { 0xFF8A8A8A, 0xFFE0A070, 0xFFE4EAF0, 0xFFFFE08A, 0xFF9EF0E4, 0xFF8CB8FF,
		0xFFD9A0FF, 0xFFFF9A8A };
	private static final int[] TIER_DARK = { 0xFF4A4A4A, 0xFF8A5222, 0xFF8C98A6, 0xFFB07818, 0xFF2E9C94, 0xFF2A58B8,
		0xFF7E36B8, 0xFFB02E2E };

	private FallbackArt() {
	}

	/** A drawn picture for a prepared name the data had no file for, or null when the name has no drawing. */
	static Bitmap of(final String name, final boolean reforged) {
		final String prefix = SkinArt.badge(0).replace("0.png", "");
		if (name.startsWith(prefix) && name.endsWith(".png")) {
			try {
				return badge(Integer.parseInt(name.substring(prefix.length(), name.length() - 4)), reforged);
			}
			catch (final NumberFormatException e) {
				return null;
			}
		}
		return null;
	}

	/** A hexagonal emblem in the metal of the tier with the tier's number; unranked is an empty grey one. */
	static Bitmap badge(final int tier, final boolean reforged) {
		final int t = Math.max(0, Math.min(tier, TIER_LIGHT.length - 1));
		final Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
		final Canvas canvas = new Canvas(bitmap);
		final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		final float c = SIZE / 2f;
		final Path outer = hexagon(c, c, SIZE * 0.47f);
		paint.setStyle(Paint.Style.FILL);
		paint.setShader(new LinearGradient(0, 0, 0, SIZE, TIER_LIGHT[t], TIER_DARK[t], Shader.TileMode.CLAMP));
		canvas.drawPath(outer, paint);
		paint.setShader(null);
		final Path inner = hexagon(c, c, SIZE * 0.37f);
		paint.setColor(Color.argb(0xF0, 0x0C, 0x0C, 0x12));
		canvas.drawPath(inner, paint);
		paint.setStyle(Paint.Style.STROKE);
		paint.setStrokeWidth(SIZE * 0.025f);
		paint.setColor(TIER_LIGHT[t]);
		canvas.drawPath(hexagon(c, c, SIZE * 0.31f), paint);
		paint.setStyle(Paint.Style.FILL);
		paint.setColor(TIER_LIGHT[t]);
		if (t == 0) {
			canvas.drawRect(c - (SIZE * 0.12f), c - (SIZE * 0.02f), c + (SIZE * 0.12f), c + (SIZE * 0.02f), paint);
		}
		else {
			paint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
			paint.setTextAlign(Paint.Align.CENTER);
			paint.setTextSize(SIZE * 0.4f);
			canvas.drawText(Integer.toString(t), c, c + (SIZE * 0.14f), paint);
		}
		return bitmap;
	}

	/** A dark square with a faint diamond, for a picture the data has no art of at all. */
	static Bitmap placeholder(final int line) {
		final Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
		final Canvas canvas = new Canvas(bitmap);
		final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		final float c = SIZE / 2f;
		paint.setShader(new RadialGradient(c, c, SIZE * 0.75f, Color.rgb(0x2A, 0x28, 0x30), Color.rgb(0x0C, 0x0C, 0x12),
				Shader.TileMode.CLAMP));
		canvas.drawRect(0, 0, SIZE, SIZE, paint);
		paint.setShader(null);
		paint.setStyle(Paint.Style.STROKE);
		paint.setStrokeWidth(SIZE * 0.03f);
		paint.setColor((line & 0x00FFFFFF) | 0xA0000000);
		final Path diamond = new Path();
		diamond.moveTo(c, SIZE * 0.22f);
		diamond.lineTo(SIZE * 0.78f, c);
		diamond.lineTo(c, SIZE * 0.78f);
		diamond.lineTo(SIZE * 0.22f, c);
		diamond.close();
		canvas.drawPath(diamond, paint);
		return bitmap;
	}

	private static Path hexagon(final float cx, final float cy, final float radius) {
		final Path path = new Path();
		for (int i = 0; i < 6; i++) {
			final double angle = Math.toRadians(-90 + (60 * i));
			final float x = cx + (float) (radius * Math.cos(angle));
			final float y = cy + (float) (radius * Math.sin(angle));
			if (i == 0) {
				path.moveTo(x, y);
			}
			else {
				path.lineTo(x, y);
			}
		}
		path.close();
		return path;
	}
}
