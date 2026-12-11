package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
	private static final int PLAIN_BACKGROUND = Color.rgb(0x0A, 0x0C, 0x16);
	private static final int PLAIN_TITLE = Color.rgb(0xF5, 0xC5, 0x18);
	private static final int PLAIN_GREY = Color.rgb(0xBD, 0xB6, 0xA6);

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
		if (art == null) {
			plain(window);
		}
		else {
			skinned(window, art);
		}
		this.view.setVisibility(View.VISIBLE);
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

	// ---------------------------------------------------------------- skinned

	private void skinned(final SetupWindow window, final SkinCache.Art art) {
		final boolean reforged = art.reforged();
		final Typeface font = art.font();
		Bitmap background = art.bitmap(SkinArt.setupBackground(reforged));
		if (background == null) {
			background = art.bitmap(SkinArt.BACKGROUND);
		}
		final ImageView backdrop = new ImageView(this.activity);
		backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
		backdrop.setImageBitmap(background);
		this.view.setBackgroundColor(Color.BLACK);
		this.view.addView(backdrop, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		final View dim = new View(this.activity);
		dim.setBackgroundColor(Color.argb(0x6B, 0, 0, 0));
		this.view.addView(dim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		final LinearLayout column = new LinearLayout(this.activity);
		column.setOrientation(LinearLayout.VERTICAL);
		column.setGravity(Gravity.CENTER);
		final ScrollView scroll = new ScrollView(this.activity);
		scroll.setFillViewport(true);
		scroll.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		this.view.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		// Reforged's own setup windows stand on the scene without the logo; the Classic menu keeps it above the dialog.
		final Bitmap logo = reforged ? null : art.bitmap(SkinArt.LOGO_TFT);
		if (logo != null) {
			final ImageView picture = new ImageView(this.activity);
			picture.setImageBitmap(logo);
			picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
			// The phone's landscape screen is low: the logo is small there so that the window's last row stays in view.
			final float logoH = this.tablet ? 330 : 56;
			column.addView(picture, new LinearLayout.LayoutParams(px(logoH * 2), px(logoH)));
		}

		final float edge = this.tablet ? 48 : 32;
		final float pad = unit();
		final LinearLayout box = new LinearLayout(this.activity);
		box.setOrientation(LinearLayout.HORIZONTAL);
		box.setBackground(new LauncherKit.FrameDrawable(art.bitmap(SkinArt.DIALOG_BORDER), px(edge))
				.tiled(art.bitmap(SkinArt.DIALOG_BACKGROUND), px(this.tablet ? 256 : 128)).fillInset(px(edge * 0.4f))
				.fallback(Color.argb(0xEB, 0x03, 0x04, 0x0A)).line(art.line()));
		box.setPadding(px(edge + pad), px(edge + (pad * 0.4f)), px(edge + pad), px(edge + (pad * 0.4f)));
		box.setClickable(true);
		if (stepped(window) || window.icon) {
			final ImageView icon = new ImageView(this.activity);
			if (stepped(window)) {
				icon.setImageResource(R.mipmap.ic_launcher);
			}
			else {
				icon.setImageBitmap(art.bitmap(SkinArt.QUESTION));
			}
			final float size = stepped(window) ? iconSize() : this.tablet ? 130 : 90;
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(px(size), px(size));
			params.rightMargin = px(pad);
			box.addView(icon, params);
		}
		final LinearLayout body = new LinearLayout(this.activity);
		body.setOrientation(LinearLayout.VERTICAL);
		box.addView(body, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
		final TextView title = label(window.title, titleSize(), art.gold(), font);
		title.setShadowLayer(1, 1, 1, Color.BLACK);
		body.addView(title, stacked(0));
		final float gap = pad * 0.45f;
		if (!window.game.isEmpty()) {
			final TextView game = label(window.game, textSize(), art.text(), font);
			game.setSingleLine(true);
			game.setEllipsize(TextUtils.TruncateAt.END);
			game.setShadowLayer(1, 1, 1, Color.BLACK);
			body.addView(game, stacked(gap));
		}
		addSteps(body, window, art, art.text(), art.text2(), font, gap, ViewGroup.LayoutParams.MATCH_PARENT);
		for (final SetupWindow.Line line : window.lines()) {
			final TextView text;
			switch (line.row) {
			case NAME:
				text = label(line.text, textSize(), art.text(), font);
				text.setSingleLine(true);
				text.setEllipsize(TextUtils.TruncateAt.END);
				break;
			case DETAIL:
				text = label(line.text, smallSize(), art.text2(), font);
				text.setMaxLines(3);
				text.setEllipsize(TextUtils.TruncateAt.END);
				break;
			case STATUS:
				text = label(line.text, smallSize(), art.gold(), font);
				break;
			default:
				text = label(line.text, textSize(), art.text(), font);
				break;
			}
			text.setShadowLayer(1, 1, 1, Color.BLACK);
			body.addView(text, stacked(gap));
		}
		addNotes(body, window, art.text2(), font, gap, ViewGroup.LayoutParams.MATCH_PARENT);
		if (!window.buttons().isEmpty()) {
			final LinearLayout row = new LinearLayout(this.activity);
			row.setOrientation(LinearLayout.HORIZONTAL);
			final float between = unit() * 0.5f;
			for (final SetupWindow.Button button : window.buttons()) {
				if (!button.right) {
					row.addView(glue(button, art), buttonParams(0, between));
				}
			}
			row.addView(new View(this.activity), new LinearLayout.LayoutParams(0, 1, 1));
			boolean first = true;
			for (final SetupWindow.Button button : window.buttons()) {
				if (button.right) {
					row.addView(button.link ? link(button, art.gold(), font, true) : glue(button, art),
							button.link ? linkParams(first ? 0 : between) : buttonParams(first ? 0 : between, 0));
					first = false;
				}
			}
			body.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT) {
				{
					this.topMargin = px(gap * 1.6f);
				}
			});
		}
		column.addView(box, new LinearLayout.LayoutParams(px(dialogW()), ViewGroup.LayoutParams.WRAP_CONTENT) {
			{
				this.topMargin = px(pad);
			}
		});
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

	private View glue(final SetupWindow.Button button, final SkinCache.Art art) {
		final LauncherKit.GlueButton glue = new LauncherKit.GlueButton(this.activity, art, px(buttonH()),
				px(textSize()));
		glue.setText(button.label);
		glue.setMinWidth(px(buttonH() * 3));
		glue.setPadding(px(buttonH() * 0.45f), 0, px(buttonH() * 0.45f), 0);
		glue.setOnClickListener(v -> {
			if (LauncherKit.clicks != null) {
				LauncherKit.clicks.play(false);
			}
			this.actions.accept(button.act);
		});
		if (button.tip != null) {
			glue.setTooltipText(button.tip);
		}
		return glue;
	}

	// ---------------------------------------------------------------- plain

	private void plain(final SetupWindow window) {
		this.view.setBackgroundColor(PLAIN_BACKGROUND);
		final LinearLayout column = new LinearLayout(this.activity);
		column.setOrientation(LinearLayout.VERTICAL);
		column.setGravity(Gravity.CENTER_HORIZONTAL);
		final ScrollView scroll = new ScrollView(this.activity);
		scroll.setFillViewport(true);
		final LinearLayout centred = new LinearLayout(this.activity);
		centred.setOrientation(LinearLayout.VERTICAL);
		centred.setGravity(Gravity.CENTER);
		centred.addView(column, new LinearLayout.LayoutParams(px(dialogW()), ViewGroup.LayoutParams.WRAP_CONTENT));
		scroll.addView(centred, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		this.view.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		final float gap = unit() * 0.7f;
		final ImageView emblem = new ImageView(this.activity);
		emblem.setImageResource(R.mipmap.ic_launcher);
		final float em = (this.tablet ? 330 : 148) * 0.75f;
		column.addView(emblem, new LinearLayout.LayoutParams(px(em), px(em)));
		final TextView title = label(window.title, titleSize() * 0.8f, PLAIN_TITLE, Typeface.SANS_SERIF);
		title.setGravity(Gravity.CENTER);
		title.setShadowLayer(1, 1, 1, Color.BLACK);
		column.addView(title, wide(gap));
		if (!window.game.isEmpty()) {
			final TextView game = label(window.game, textSize(), Color.WHITE, Typeface.SANS_SERIF);
			game.setGravity(Gravity.CENTER);
			column.addView(game, wide(gap * 0.5f));
		}
		final int stepsW = px(dialogW() * 0.72f);
		addSteps(column, window, null, Color.WHITE, PLAIN_GREY, Typeface.SANS_SERIF, gap, stepsW);
		for (final SetupWindow.Line line : window.lines()) {
			final int colour = line.row == SetupWindow.Row.DETAIL ? PLAIN_GREY
					: line.row == SetupWindow.Row.STATUS ? PLAIN_TITLE : Color.WHITE;
			final TextView text = label(line.text, textSize(), colour, Typeface.SANS_SERIF);
			text.setGravity(Gravity.CENTER);
			column.addView(text, wide(gap));
		}
		addNotes(column, window, PLAIN_GREY, Typeface.SANS_SERIF, gap * 0.4f, stepsW);
		if (!window.buttons().isEmpty()) {
			final LinearLayout row = new LinearLayout(this.activity);
			row.setOrientation(LinearLayout.HORIZONTAL);
			final float between = unit() * 0.6f;
			boolean first = true;
			final List<SetupWindow.Button> ordered = new ArrayList<>();
			for (final SetupWindow.Button button : window.buttons()) {
				if (!button.right) {
					ordered.add(button);
				}
			}
			for (final SetupWindow.Button button : window.buttons()) {
				if (button.right) {
					ordered.add(button);
				}
			}
			for (final SetupWindow.Button button : ordered) {
				if (button.link) {
					row.addView(link(button, PLAIN_TITLE, Typeface.SANS_SERIF, false), linkParams(first ? 0 : between));
					first = false;
					continue;
				}
				final Button plainButton = new Button(this.activity);
				plainButton.setAllCaps(false);
				plainButton.setText(button.label);
				plainButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize() * this.activity.scale());
				plainButton.setTextColor(PLAIN_TITLE);
				plainButton.setTypeface(Typeface.SANS_SERIF);
				plainButton.setStateListAnimator(null);
				plainButton.setMinWidth(px(buttonH() * 3));
				plainButton.setMinimumWidth(px(buttonH() * 3));
				plainButton.setPadding(px(buttonH() * 0.45f), 0, px(buttonH() * 0.45f), 0);
				if (button.primary) {
					final GradientDrawable blue = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
							new int[] { Color.rgb(0x2A, 0x45, 0xBF), Color.rgb(0x13, 0x1D, 0x70) });
					blue.setStroke(Math.max(1, px(3)), Color.rgb(0x9A, 0xA8, 0xF0));
					plainButton.setBackground(blue);
				}
				else {
					final GradientDrawable dark = new GradientDrawable();
					dark.setColor(Color.rgb(0x18, 0x18, 0x1F));
					dark.setStroke(Math.max(1, px(3)), Color.rgb(0x6A, 0x5A, 0x40));
					plainButton.setBackground(dark);
				}
				plainButton.setOnClickListener(v -> this.actions.accept(button.act));
				final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.WRAP_CONTENT, px(buttonH()));
				if (!first) {
					params.leftMargin = px(between);
				}
				first = false;
				row.addView(plainButton, params);
			}
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			params.topMargin = px(gap);
			column.addView(row, params);
		}
	}

	private LinearLayout.LayoutParams wide(final float topMargin) {
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		params.topMargin = px(topMargin);
		return params;
	}
}
