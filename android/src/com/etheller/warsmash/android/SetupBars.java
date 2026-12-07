package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.launcher.SetupWindow;
import com.etheller.warsmash.launcher.SkinArt;

/**
 * The progress rows of the setup, as every window of it draws them (the import windows and the art preparation): the
 * step's name and percent over a framed bar, and a green check mark at the end of the bar once the step is done. All
 * sizes are in pixels, so that both of the launcher's activities can use the one widget.
 */
final class SetupBars {
	static final int CHECK_GREEN = Color.rgb(0x3C, 0xCB, 0x5A);

	private SetupBars() {
	}

	/** The text size of a step's name and percent, in design units. */
	static float smallSize(final boolean tablet) {
		return tablet ? 31 : 23;
	}

	/** The height of a bar, in design units. */
	static float barHeight(final boolean tablet) {
		return (tablet ? 114 : 96) * 0.34f;
	}

	static float unit(final boolean tablet) {
		return tablet ? 40 : 28;
	}

	/** The height one row takes, in design units. */
	static float rowHeight(final boolean tablet) {
		return (smallSize(tablet) * 1.7f) + barHeight(tablet) + (unit(tablet) * 0.2f);
	}

	/** One step: its name and percent over its bar, and a green check mark at the end of the bar once it is done. */
	static final class Row extends LinearLayout {
		private final TextView percent;
		private final Bar bar;
		private final CheckMark check;

		Row(final Context context, final SkinCache.Art art, final SetupWindow.Step step, final int text, final int grey,
				final Typeface face, final float namePx, final int barPx, final int unitPx) {
			super(context);
			setOrientation(VERTICAL);
			final LinearLayout top = new LinearLayout(context);
			final TextView name = label(context, step.label, namePx, text, face);
			name.setSingleLine(true);
			name.setEllipsize(TextUtils.TruncateAt.END);
			this.percent = label(context, step.percent, namePx, grey, face);
			this.percent.setGravity(Gravity.END);
			top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
			top.addView(this.percent, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
					ViewGroup.LayoutParams.WRAP_CONTENT));
			addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT));
			final LinearLayout line = new LinearLayout(context);
			line.setGravity(Gravity.CENTER_VERTICAL);
			this.bar = new Bar(context, art, barPx);
			line.addView(this.bar, new LinearLayout.LayoutParams(0, barPx, 1));
			this.check = new CheckMark(context);
			final LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(Math.round(barPx * 1.5f),
					Math.round(barPx * 1.5f));
			checkParams.leftMargin = Math.round(unitPx * 0.3f);
			line.addView(this.check, checkParams);
			final LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lineParams.topMargin = Math.round(unitPx * 0.1f);
			addView(line, lineParams);
			set(step);
		}

		void set(final SetupWindow.Step step) {
			this.percent.setText(step.percent);
			this.bar.set(step.fraction);
			this.check.setVisibility(step.done() ? View.VISIBLE : View.INVISIBLE);
		}
	}

	private static TextView label(final Context context, final CharSequence value, final float px, final int colour,
			final Typeface face) {
		final TextView text = new TextView(context);
		text.setText(value);
		text.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
		text.setTextColor(colour);
		text.setTypeface(face);
		text.setIncludeFontPadding(false);
		return text;
	}

	/** A green check mark. */
	private static final class CheckMark extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

		CheckMark(final Context context) {
			super(context);
			this.paint.setColor(CHECK_GREEN);
			this.paint.setStyle(Paint.Style.STROKE);
			this.paint.setStrokeCap(Paint.Cap.ROUND);
		}

		@Override
		protected void onDraw(final Canvas canvas) {
			final float s = Math.min(getWidth(), getHeight());
			this.paint.setStrokeWidth(Math.max(3, s * 0.16f));
			canvas.drawLine(s * 0.12f, s * 0.55f, s * 0.4f, s * 0.82f, this.paint);
			canvas.drawLine(s * 0.4f, s * 0.82f, s * 0.92f, s * 0.2f, this.paint);
		}
	}

	/**
	 * The bar of a step: the Classic track or the Reforged groove of the art, or the plain dark one. The fill is drawn
	 * under the frame and reaches its inner edge on every side, so that at 100 % nothing of the groove shows at either end.
	 */
	private static final class Bar extends View {
		private final SkinCache.Art art;
		private double fraction;
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final LauncherKit.FrameDrawable track;
		private final LauncherKit.FrameDrawable rim;

		Bar(final Context context, final SkinCache.Art art, final float height) {
			super(context);
			this.art = art;
			final boolean classic = (art != null) && !art.reforged();
			this.track = classic ? new LauncherKit.FrameDrawable(art.bitmap(SkinArt.SLIDER_BORDER), height * 0.35f)
					.tiled(art.bitmap(SkinArt.SLIDER_BACKGROUND), 16) : null;
			this.rim = classic ? new LauncherKit.FrameDrawable(art.bitmap(SkinArt.SLIDER_BORDER), height * 0.35f)
					: null;
		}

		void set(final double fraction) {
			this.fraction = fraction;
			invalidate();
		}

		@Override
		protected void onDraw(final Canvas canvas) {
			final float w = getWidth();
			final float h = getHeight();
			final boolean reforged = (this.art != null) && this.art.reforged();
			// Where the opening of the frame begins: the classic frame's bevelled caps, else the 2 px outline.
			final float inset = this.track != null ? h * 0.14f : 2;
			if (this.track != null) {
				this.track.setBounds(0, 0, (int) w, (int) h);
				this.track.draw(canvas);
			}
			else {
				this.paint.setStyle(Paint.Style.FILL);
				this.paint.setColor(this.art == null ? Color.rgb(0x18, 0x18, 0x1F) : Color.rgb(0x0A, 0x09, 0x08));
				canvas.drawRect(0, 0, w, h, this.paint);
			}
			final int from = this.art == null ? Color.rgb(0x2A, 0x45, 0xBF)
					: reforged ? Color.rgb(0x5A, 0xA0, 0xF0) : Color.rgb(0x3A, 0x3A, 0xE0);
			final int to = this.art == null ? Color.rgb(0x13, 0x1D, 0x70)
					: reforged ? Color.rgb(0x1D, 0x4F, 0x9E) : Color.rgb(0x12, 0x12, 0x8A);
			final float width = (float) ((w - (2 * inset)) * Math.max(0, Math.min(1, this.fraction)));
			if (width > 0) {
				this.paint.setShader(new LinearGradient(0, inset, 0, h - inset, from, to, Shader.TileMode.CLAMP));
				canvas.drawRect(inset, inset, inset + width, h - inset, this.paint);
				this.paint.setShader(null);
			}
			if (this.rim != null) {
				this.rim.setBounds(0, 0, (int) w, (int) h);
				this.rim.draw(canvas);
			}
			else {
				this.paint.setStyle(Paint.Style.STROKE);
				this.paint.setStrokeWidth(2);
				this.paint.setColor(this.art == null ? Color.rgb(0x3A, 0x34, 0x30) : Color.rgb(0x3A, 0x36, 0x31));
				canvas.drawRect(1, 1, w - 1, h - 1, this.paint);
				this.paint.setStyle(Paint.Style.FILL);
			}
		}
	}
}
