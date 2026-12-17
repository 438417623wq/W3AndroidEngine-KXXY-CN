package com.etheller.warsmash.android;

import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.SkinArt;

/** 开心小元 launcher additions. Read the switches again when rebuilding a page after leaving Options. */
final class KxLauncher extends LauncherViews {
	KxLauncher(final LauncherActivity activity) {
		super(activity);
	}

	void addImport(final FrameLayout parent) {
		final LauncherBoard b = this.activity.board;
		final float w = b.tablet ? 320 : 196;
		final TextView zip = ModernUiKit.menuButton(this.activity, getString(R.string.kx_import_zip),
				b.body * this.activity.scale, this.activity.art.font(), px(b.tablet ? 14 : 10),
				Math.max(2, px(2)), false, px(16), null);
		onTap(zip, false, v -> this.activity.openGameData(true));
		place(parent, zip, b.tablet ? b.chipX : b.width - w - 16, b.chipY + b.chipH + 20, w, b.buttonH);
	}

	TextView goldButton(final String label) {
		final LauncherBoard b = this.activity.board;
		final float radius = px(b.tablet ? 14 : 10);
		final int stroke = Math.max(2, px(b.tablet ? 3 : 2));
		final float textSize = b.holderH * 0.594f * 0.50f * this.activity.scale;
		final TextView button = ModernUiKit.menuButton(this.activity, LauncherKit.glueText(label), textSize,
				this.activity.art.font(), radius, stroke, false, px(b.tablet ? 20 : 12), null);
		button.setClickable(false);
		button.setDuplicateParentStateEnabled(true);
		return button;
	}

	void addAccent(final FrameLayout holder, final float buttonH) {
		final LauncherBoard b = this.activity.board;
		final View accent = new View(this.activity);
		final GradientDrawable bar = new GradientDrawable();
		bar.setColor(ModernUiKit.BORDER_GOLD_BRIGHT);
		bar.setCornerRadius(px(4));
		accent.setBackground(bar);
		place(holder, accent, b.holderW * 0.045f, (b.holderH - (buttonH * 0.56f)) / 2f, b.tablet ? 8 : 6,
				buttonH * 0.56f);
	}

	/**
	 * The phone's edition switch in the bottom-right corner: shows the edition icon when the game data has one,
	 * and falls back to the same dark-gold glass pill with text only for pre-1.28 data without edition icons.
	 */
	void addEditionSwitch(final FrameLayout parent, final boolean roc, final View.OnClickListener switchEdition) {
		final LauncherBoard b = this.activity.board;
		final float radius = px(b.tablet ? 14 : 10);
		final int stroke = Math.max(2, px(b.tablet ? 3 : 2));
		final int shown = roc ? 1 : 0;
		final Bitmap up = this.activity.art.bitmap(SkinArt.editionIcon(shown, 0));

		final LinearLayout pill = new LinearLayout(this.activity);
		pill.setOrientation(LinearLayout.HORIZONTAL);
		pill.setGravity(Gravity.CENTER_VERTICAL);
		pill.setBackground(ModernUiKit.pillDrawable(radius, stroke));
		pill.setPadding(px(up != null ? 10 : 18), px(up != null ? 8 : 14), px(18), px(up != null ? 8 : 14));

		if (up != null) {
			final ImageView icon = new ImageView(this.activity);
			icon.setScaleType(ImageView.ScaleType.FIT_XY);
			final android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
			final Bitmap down = this.activity.art.bitmap(SkinArt.editionIcon(shown, 1));
			if (down != null) {
				states.addState(new int[] { android.R.attr.state_pressed },
						new android.graphics.drawable.BitmapDrawable(this.activity.getResources(), down));
			}
			states.addState(new int[0], new android.graphics.drawable.BitmapDrawable(this.activity.getResources(), up));
			icon.setImageDrawable(states);
			final LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(px(64), px(64));
			iconLp.rightMargin = px(10);
			pill.addView(icon, iconLp);
		}

		pill.addView(text(getString(roc ? R.string.setup_edition_tft : R.string.setup_edition_roc), 22,
				ModernUiKit.TEXT_GOLD));
		pill.setContentDescription(roc ? "The Frozen Throne" : "Reign of Chaos");
		onTap(pill, false, switchEdition);
		final FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
				Gravity.BOTTOM | Gravity.END);
		lp.rightMargin = px(20);
		lp.bottomMargin = px(24);
		parent.addView(pill, lp);
	}
}
