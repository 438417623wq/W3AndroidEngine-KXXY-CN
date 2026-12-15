package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Shared dark-fantasy visual kit: translucent obsidian-gold glass cards, crimson-gold CTA buttons,
 * compact glass pills, and rounded glass panels.
 */
final class ModernUiKit {
	static final int TEXT_PRIMARY = Color.rgb(0xF4, 0xE9, 0xD2);
	static final int TEXT_GOLD = Color.rgb(0xF3, 0xD2, 0x7A);
	static final int TEXT_MUTED = Color.rgb(0xCF, 0xC2, 0xA8);

	static final int BORDER_GOLD = Color.argb(0xCC, 0xC4, 0xA2, 0x66);
	static final int BORDER_GOLD_SOFT = Color.argb(0x99, 0xB8, 0x96, 0x5A);
	static final int BORDER_GOLD_BRIGHT = Color.rgb(0xF0, 0xCE, 0x78);
	static final int BORDER_CTA = Color.rgb(0xE3, 0xBE, 0x66);
	static final int BORDER_DISABLED = Color.argb(0x66, 0x5E, 0x56, 0x48);

	static final int GLASS_TOP = Color.argb(0x9E, 0x18, 0x12, 0x0E);
	static final int GLASS_BOT = Color.argb(0xB8, 0x0E, 0x0A, 0x08);
	static final int GLASS_PRESSED_TOP = Color.argb(0xCC, 0x30, 0x22, 0x18);
	static final int GLASS_PRESSED_BOT = Color.argb(0xDC, 0x1A, 0x12, 0x0D);
	static final int GLASS_DISABLED = Color.argb(0x80, 0x14, 0x11, 0x0E);

	static final int CTA_TOP = Color.rgb(0x91, 0x26, 0x1B);
	static final int CTA_MID = Color.rgb(0x6E, 0x1A, 0x12);
	static final int CTA_BOT = Color.rgb(0x52, 0x11, 0x0B);
	static final int CTA_PRESSED_TOP = Color.rgb(0xA8, 0x2C, 0x1F);
	static final int CTA_PRESSED_BOT = Color.rgb(0x61, 0x14, 0x0D);

	static final int PANEL_BG = Color.argb(0xD6, 0x13, 0x0E, 0x0B);
	static final int PILL_BG = Color.argb(0xC6, 0x12, 0x0C, 0x09);
	static final int DIVIDER = Color.argb(0x30, 0x9E, 0x82, 0x54);

	private ModernUiKit() {
	}

	private static GradientDrawable gradientBox(final int[] colors, final float radius, final int strokeWidth,
			final int strokeColor) {
		final GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
		d.setCornerRadius(radius);
		if (strokeWidth > 0) {
			d.setStroke(strokeWidth, strokeColor);
		}
		return d;
	}

	private static GradientDrawable solidBox(final int fill, final float radius, final int strokeWidth,
			final int strokeColor) {
		final GradientDrawable d = new GradientDrawable();
		d.setColor(fill);
		d.setCornerRadius(radius);
		if (strokeWidth > 0) {
			d.setStroke(strokeWidth, strokeColor);
		}
		return d;
	}

	/** Dark translucent glass card button; selected state switches to crimson-gold highlight. */
	static StateListDrawable cardDrawable(final float radius, final int stroke) {
		final StateListDrawable states = new StateListDrawable();
		states.addState(new int[] { -android.R.attr.state_enabled },
				solidBox(GLASS_DISABLED, radius, stroke, BORDER_DISABLED));
		states.addState(new int[] { android.R.attr.state_selected },
				gradientBox(new int[] { CTA_TOP, CTA_MID, CTA_BOT }, radius, stroke, BORDER_GOLD_BRIGHT));
		states.addState(new int[] { android.R.attr.state_pressed },
				gradientBox(new int[] { GLASS_PRESSED_TOP, GLASS_PRESSED_BOT }, radius, stroke, BORDER_GOLD_BRIGHT));
		states.addState(new int[0],
				gradientBox(new int[] { GLASS_TOP, GLASS_BOT }, radius, stroke, BORDER_GOLD));
		return states;
	}

	/** Prominent crimson-gold primary CTA button. */
	static StateListDrawable ctaDrawable(final float radius, final int stroke) {
		final StateListDrawable states = new StateListDrawable();
		states.addState(new int[] { -android.R.attr.state_enabled },
				solidBox(GLASS_DISABLED, radius, stroke, BORDER_DISABLED));
		states.addState(new int[] { android.R.attr.state_pressed },
				gradientBox(new int[] { CTA_PRESSED_TOP, CTA_PRESSED_BOT }, radius, stroke, BORDER_GOLD_BRIGHT));
		states.addState(new int[0],
				gradientBox(new int[] { CTA_TOP, CTA_MID, CTA_BOT }, radius, stroke, BORDER_CTA));
		return states;
	}

	/** Compact dark-gold glass pill for profile chip, footer bar, and edition switch. */
	static StateListDrawable pillDrawable(final float radius, final int stroke) {
		final StateListDrawable states = new StateListDrawable();
		states.addState(new int[] { android.R.attr.state_pressed },
				solidBox(GLASS_PRESSED_TOP, radius, stroke, BORDER_GOLD_BRIGHT));
		states.addState(new int[0], solidBox(PILL_BG, radius, stroke, BORDER_GOLD_SOFT));
		return states;
	}

	/** Rounded dark glass panel for Options, Setup dialogs, and Prep progress. */
	static GradientDrawable panelDrawable(final float radius, final int stroke) {
		return solidBox(PANEL_BG, radius, stroke, BORDER_GOLD_SOFT);
	}

	/** Creates a styled dark-gold glass or crimson-gold CTA text button. */
	static TextView menuButton(final Context context, final CharSequence label, final float textSizePx,
			final Typeface font, final float radius, final int stroke, final boolean primary, final int padH,
			final View.OnClickListener listener) {
		final TextView view = new TextView(context);
		view.setText(label);
		view.setGravity(Gravity.CENTER);
		view.setTextColor(primary ? Color.rgb(0xFF, 0xF5, 0xDE) : TEXT_PRIMARY);
		view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx);
		view.setTypeface(font != null ? font : Typeface.create(Typeface.SERIF, Typeface.BOLD),
				primary ? Typeface.BOLD : Typeface.NORMAL);
		view.setIncludeFontPadding(false);
		view.setSingleLine(true);
		view.setEllipsize(TextUtils.TruncateAt.END);
		view.setPadding(padH, 0, padH, 0);
		view.setShadowLayer(2f, 0f, Math.max(1f, textSizePx * 0.08f), Color.BLACK);
		view.setBackground(primary ? ctaDrawable(radius, stroke) : cardDrawable(radius, stroke));
		final int full = Math.max(12, Math.round(textSizePx));
		final int min = Math.max(10, Math.round(textSizePx * 0.68f));
		if (full > min) {
			view.setAutoSizeTextTypeUniformWithConfiguration(min, full, 1, TypedValue.COMPLEX_UNIT_PX);
		}
		view.setClickable(true);
		if (listener != null) {
			view.setOnClickListener(listener);
		}
		return view;
	}

	/** Fallback metallic title badge when game data logos have not been extracted yet. */
	static LinearLayout logoBadge(final Context context, final String title, final String subtitle,
			final float titleSizePx, final float subSizePx, final float radius, final int stroke,
			final int padH, final int padV) {
		final LinearLayout box = new LinearLayout(context);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setGravity(Gravity.CENTER_HORIZONTAL);
		box.setPadding(padH, padV, padH, padV);
		box.setBackground(pillDrawable(radius, stroke));

		final TextView main = new TextView(context);
		main.setText(title);
		main.setTextSize(TypedValue.COMPLEX_UNIT_PX, titleSizePx);
		main.setTextColor(TEXT_GOLD);
		main.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
		main.setLetterSpacing(0.06f);
		main.setIncludeFontPadding(false);
		main.setShadowLayer(3f, 0f, 2f, Color.BLACK);
		box.addView(main);

		if ((subtitle != null) && !subtitle.isEmpty()) {
			final TextView sub = new TextView(context);
			sub.setText(subtitle);
			sub.setTextSize(TypedValue.COMPLEX_UNIT_PX, subSizePx);
			sub.setTextColor(TEXT_MUTED);
			sub.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
			sub.setLetterSpacing(0.2f);
			sub.setIncludeFontPadding(false);
			sub.setShadowLayer(2f, 0f, 1f, Color.BLACK);
			final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
					LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
			lp.topMargin = Math.max(2, Math.round(subSizePx * 0.25f));
			box.addView(sub, lp);
		}
		return box;
	}
}
