package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.etheller.warsmash.launcher.SetupWindow;
import com.etheller.warsmash.launcher.SkinArt;

/**
 * The windows of the game import on a device: a {@link SetupWindow} over the whole screen, drawn with the art of the
 * installed game or of the game that was found, or with the launcher's plain look (icon, gold title, dark buttons)
 * where no art exists, as on the first start. The window has the app's icon, its title and the game's name on top, one
 * row for each step of the setup, and its buttons below.
 */
final class SetupPanel {
	final FrameLayout view;
	private final DataFolderActivity activity;
	private final Consumer<SetupWindow.Act> actions;
	private final boolean tablet;
	private final float boardWidth;
	/** What the shown window is made of but for the parts its steps and notes change in place as a build goes on. */
	private String shown = "";
	private final List<SetupBars.Row> rows = new ArrayList<>();
	private TextView noteLeft;
	private TextView noteRight;

	SetupPanel(final DataFolderActivity activity, final boolean tablet, final float boardWidth,
			final Consumer<SetupWindow.Act> actions) {
		this.activity = activity;
		this.tablet = tablet;
		this.boardWidth = boardWidth;
		this.actions = actions;
		this.view = new FrameLayout(activity);
		// The gate below must not take the taps that miss the buttons.
		this.view.setClickable(true);
		this.view.setVisibility(View.GONE);
	}

	private float titleSize() {
		return this.tablet ? 52 : 38;
	}

	private float textSize() {
		return this.tablet ? 37 : 27;
	}

	private float smallSize() {
		return this.tablet ? 31 : 23;
	}

	private float buttonH() {
		return this.tablet ? 114 : 96;
	}

	private float barH() {
		return buttonH() * 0.34f;
	}

	private float unit() {
		return this.tablet ? 40 : 28;
	}

	private float dialogW() {
		return Math.min(this.boardWidth * 0.94f, this.tablet ? 1760 : 1200);
	}

	private float iconSize() {
		return this.tablet ? 150 : 100;
	}

	private int px(final float design) {
		return this.activity.px(design);
	}

	private TextView label(final CharSequence value, final float size, final int colour, final Typeface face) {
		final TextView text = new TextView(this.activity);
		text.setText(value);
		text.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * this.activity.scale());
		text.setTextColor(colour);
		text.setTypeface(face);
		text.setIncludeFontPadding(false);
		return text;
	}

	private LinearLayout.LayoutParams stacked(final float topMargin) {
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		params.topMargin = px(topMargin);
		return params;
	}

	private static boolean stepped(final SetupWindow window) {
		return !window.steps().isEmpty() || !window.game.isEmpty();
	}

	private static String signature(final SetupWindow window, final SkinCache.Art art) {
		final StringBuilder text = new StringBuilder(window.title).append('|').append(window.icon).append('|')
				.append(art == null ? "plain" : art.reforged() ? "reforged" : "classic").append('|').append(window.game)
				.append('|').append(window.noteLeft.isEmpty()).append(window.noteRight.isEmpty());
		for (final SetupWindow.Step step : window.steps()) {
			text.append('|').append(step.label);
		}
		for (final SetupWindow.Line line : window.lines()) {
			text.append('|').append(line.row).append(line.text);
		}
		for (final SetupWindow.Button button : window.buttons()) {
			text.append('|').append(button.act).append(button.label);
		}
		return text.toString();
	}

	/**
	 * Shows the window with the art it is to be drawn in, or null for the plain look. A window that only moved its steps
	 * is not built again, so that a tap on a button is never lost to a redraw.
	 */
	void show(final SetupWindow window, final SkinCache.Art art) {
		final String signature = signature(window, art);
		if (signature.equals(this.shown) && (this.view.getVisibility() == View.VISIBLE)) {
			for (int i = 0; (i < this.rows.size()) && (i < window.steps().size()); i++) {
				this.rows.get(i).set(window.steps().get(i));
			}
			if (this.noteLeft != null) {
				this.noteLeft.setText(window.noteLeft);
			}
			if (this.noteRight != null) {
				this.noteRight.setText(window.noteRight);
			}
			return;
		}
		this.shown = signature;
		this.rows.clear();
		this.noteLeft = null;
		this.noteRight = null;
		this.view.removeAllViews();
		renderModern(window, art);
		this.view.setVisibility(View.VISIBLE);
	}

	private void renderModern(final SetupWindow window, final SkinCache.Art art) {
		final Typeface font = (art != null) && (art.font() != null) ? art.font()
				: Typeface.create(Typeface.SERIF, Typeface.NORMAL);
		final Typeface boldFont = (art != null) && (art.fontBold() != null) ? art.fontBold()
				: Typeface.create(Typeface.SERIF, Typeface.BOLD);
		final float radius = px(this.tablet ? 18 : 12);
		final int stroke = Math.max(2, px(this.tablet ? 3 : 2));

		// Full-screen bundled dark-fantasy dragon & castle background + balanced dim
		this.view.setBackgroundColor(Color.rgb(0x0B, 0x08, 0x07));
		final ImageView backdrop = new ImageView(this.activity);
		backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
		backdrop.setImageResource(R.drawable.bg_launcher_entry);
		this.view.addView(backdrop, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		final View dim = new View(this.activity);
		dim.setBackgroundColor(Color.argb(0x78, 0x08, 0x06, 0x05));
		this.view.addView(dim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		// Original centered column layout, beautified with obsidian-gold glass modal & crimson-gold CTA
		final LinearLayout column = new LinearLayout(this.activity);
		column.setOrientation(LinearLayout.VERTICAL);
		column.setGravity(Gravity.CENTER);
		final ScrollView scroll = new ScrollView(this.activity);
		scroll.setFillViewport(true);
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
		scroll.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		this.view.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		final Bitmap logoBmp = art != null ? art.bitmap(SkinArt.LOGO_TFT) : null;
		if (logoBmp != null) {
			final ImageView picture = new ImageView(this.activity);
			picture.setImageBitmap(logoBmp);
			picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
			// The phone's landscape screen is low: keep the logo compact so the window's bottom row stays in view.
			final float logoH = this.tablet ? 280 : 72;
			column.addView(picture, new LinearLayout.LayoutParams(px(logoH * 2), px(logoH)));
		}
		else {
			final LinearLayout badge = ModernUiKit.logoBadge(this.activity, "WARCRAFT III", null,
					(this.tablet ? 52 : 34) * this.activity.scale(), 0, radius, stroke,
					px(this.tablet ? 32 : 20), px(this.tablet ? 16 : 10));
			column.addView(badge, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
					ViewGroup.LayoutParams.WRAP_CONTENT));
		}

		final float pad = unit();
		final LinearLayout box = new LinearLayout(this.activity);
		box.setOrientation(LinearLayout.HORIZONTAL);
		box.setBackground(ModernUiKit.panelDrawable(radius, stroke));
		box.setPadding(px(pad * 1.15f), px(pad * 0.9f), px(pad * 1.15f), px(pad * 0.9f));
		box.setClickable(true);

		if (stepped(window) || window.icon) {
			final ImageView icon = new ImageView(this.activity);
			if (stepped(window)) {
				icon.setImageResource(R.mipmap.ic_launcher);
			}
			else if (art != null) {
				icon.setImageBitmap(art.bitmap(SkinArt.QUESTION));
			}
			else {
				icon.setImageResource(R.mipmap.ic_launcher);
			}
			final float size = stepped(window) ? iconSize() : this.tablet ? 120 : 84;
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(px(size), px(size));
			params.rightMargin = px(pad * 0.8f);
			box.addView(icon, params);
		}

		final LinearLayout body = new LinearLayout(this.activity);
		body.setOrientation(LinearLayout.VERTICAL);
		box.addView(body, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

		final TextView title = label(window.title, titleSize(), ModernUiKit.TEXT_GOLD, boldFont);
		title.setShadowLayer(2, 0, 2, Color.BLACK);
		body.addView(title, stacked(0));

		final float gap = pad * 0.45f;
		if (!window.game.isEmpty()) {
			final TextView game = label(window.game, textSize(), ModernUiKit.TEXT_PRIMARY, font);
			game.setSingleLine(true);
			game.setEllipsize(TextUtils.TruncateAt.END);
			game.setShadowLayer(1, 0, 1, Color.BLACK);
			body.addView(game, stacked(gap));
		}

		addSteps(body, window, art, ModernUiKit.TEXT_PRIMARY, ModernUiKit.TEXT_MUTED, font, gap,
				ViewGroup.LayoutParams.MATCH_PARENT);

		for (final SetupWindow.Line line : window.lines()) {
			final int colour = line.row == SetupWindow.Row.DETAIL ? ModernUiKit.TEXT_MUTED
					: line.row == SetupWindow.Row.STATUS ? ModernUiKit.TEXT_GOLD : ModernUiKit.TEXT_PRIMARY;
			final float sz = line.row == SetupWindow.Row.DETAIL ? smallSize() : textSize();
			final TextView text = label(line.text, sz, colour, font);
			text.setShadowLayer(1, 0, 1, Color.BLACK);
			if (line.row == SetupWindow.Row.NAME) {
				text.setSingleLine(true);
				text.setEllipsize(TextUtils.TruncateAt.END);
			}
			else if (line.row == SetupWindow.Row.DETAIL) {
				text.setMaxLines(3);
				text.setEllipsize(TextUtils.TruncateAt.END);
				text.setLineSpacing(0, 1.15f);
			}
			else {
				text.setLineSpacing(0, 1.15f);
			}
			body.addView(text, stacked(gap));
		}

		addNotes(body, window, ModernUiKit.TEXT_MUTED, font, gap, ViewGroup.LayoutParams.MATCH_PARENT);

		if (!window.buttons().isEmpty()) {
			final LinearLayout row = new LinearLayout(this.activity);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			final float between = unit() * 0.45f;
			final int btnH = px(buttonH() * 0.92f);
			final float btnText = textSize() * this.activity.scale();
			final int padH = px(buttonH() * 0.36f);

			for (final SetupWindow.Button button : window.buttons()) {
				if (!button.right) {
					row.addView(modernSetupButton(button, font, boldFont, radius, stroke, btnText, padH),
							buttonParams(0, between));
				}
			}
			row.addView(new View(this.activity), new LinearLayout.LayoutParams(0, 1, 1));
			boolean first = true;
			for (final SetupWindow.Button button : window.buttons()) {
				if (button.right) {
					if (button.link) {
						row.addView(link(button, ModernUiKit.TEXT_GOLD, font, true),
								linkParams(first ? 0 : between));
					}
					else {
						final View v = modernSetupButton(button, font, boldFont, radius, stroke, btnText, padH);
						final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
								ViewGroup.LayoutParams.WRAP_CONTENT, btnH);
						lp.leftMargin = px(first ? 0 : between);
						row.addView(v, lp);
					}
					first = false;
				}
			}
			final LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rowLp.topMargin = px(gap * 1.4f);
			body.addView(row, rowLp);
		}

		final LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(px(dialogW()),
				ViewGroup.LayoutParams.WRAP_CONTENT);
		boxLp.topMargin = px(pad * 0.6f);
		column.addView(box, boxLp);
	}

	private TextView modernSetupButton(final SetupWindow.Button button, final Typeface font, final Typeface boldFont,
			final float radius, final int stroke, final float textSizePx, final int padH) {
		final TextView v = ModernUiKit.menuButton(this.activity, button.label, textSizePx,
				button.primary ? boldFont : font, radius, stroke, button.primary, padH, view -> {
					if (LauncherKit.clicks != null) {
						LauncherKit.clicks.play(button.primary);
					}
					this.actions.accept(button.act);
				});
		v.setMinWidth(px(buttonH() * 2.4f));
		if (button.tip != null) {
			v.setTooltipText(button.tip);
		}
		return v;
	}

	void hide() {
		this.shown = "";
		this.view.setVisibility(View.GONE);
	}

	/** The rows of the steps and the notes under them, added to the column. */
	private void addSteps(final LinearLayout column, final SetupWindow window, final SkinCache.Art art,
			final int text, final int grey, final Typeface face, final float gap, final int width) {
		for (final SetupWindow.Step step : window.steps()) {
			final SetupBars.Row row = new SetupBars.Row(this.activity, art, step, text, grey, face,
					smallSize() * this.activity.scale(), px(barH()), px(unit()));
			this.rows.add(row);
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width,
					ViewGroup.LayoutParams.WRAP_CONTENT);
			params.topMargin = px(gap);
			column.addView(row, params);
		}
	}

	private void addNotes(final LinearLayout column, final SetupWindow window, final int grey, final Typeface face,
			final float gap, final int width) {
		if (window.noteLeft.isEmpty() && window.noteRight.isEmpty()) {
			return;
		}
		final LinearLayout notes = new LinearLayout(this.activity);
		final TextView left = label(window.noteLeft, smallSize(), grey, face);
		final TextView right = label(window.noteRight, smallSize(), grey, face);
		right.setGravity(Gravity.END);
		this.noteLeft = left;
		this.noteRight = right;
		notes.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
		notes.addView(right, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		params.topMargin = px(gap);
		column.addView(notes, params);
	}

	private LinearLayout.LayoutParams buttonParams(final float left, final float right) {
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				px(buttonH()));
		params.leftMargin = px(left);
		params.rightMargin = px(right);
		return params;
	}

	private LinearLayout.LayoutParams linkParams(final float left) {
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				Math.max(px(buttonH()), Math.round(this.activity.getResources().getDisplayMetrics().density * 48)));
		params.leftMargin = px(left);
		params.gravity = Gravity.CENTER_VERTICAL;
		return params;
	}

	/**
	 * A choice that stands beside the next step as gold underlined text: brighter while pressed or hovered. The view is
	 * as tall as a button and at least 48 dp, so the touch target is not only the drawn words.
	 */
	private View link(final SetupWindow.Button button, final int gold, final Typeface face, final boolean click) {
		final TextView link = label(button.label, textSize(), gold, face);
		final int bright = Color.rgb(Math.min(255, Color.red(gold) + ((255 - Color.red(gold)) * 2 / 5)),
				Math.min(255, Color.green(gold) + ((255 - Color.green(gold)) * 2 / 5)),
				Math.min(255, Color.blue(gold) + ((255 - Color.blue(gold)) * 2 / 5)));
		link.setTextColor(new ColorStateList(new int[][] { { android.R.attr.state_pressed },
			{ android.R.attr.state_hovered }, { android.R.attr.state_focused }, {} },
				new int[] { bright, bright, bright, gold }));
		link.setPaintFlags(link.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
		link.setGravity(Gravity.CENTER_VERTICAL);
		link.setPadding(px(unit() * 0.4f), 0, px(unit() * 0.2f), 0);
		link.setClickable(true);
		link.setFocusable(true);
		link.setOnClickListener(v -> {
			if (click && (LauncherKit.clicks != null)) {
				LauncherKit.clicks.play(false);
			}
			this.actions.accept(button.act);
		});
		return link;
	}
}
