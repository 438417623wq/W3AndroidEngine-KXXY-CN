package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.etheller.warsmash.input.touch.RtsKeyBinding;

/**
 * The pictures a key can wear, shown over the editor: the player's own imported ones first, because those are the ones
 * they came for, and the built-in set under them. Importing happens from here, and a long press on one of their own
 * pictures offers to delete it, so the library is managed where it is used instead of somewhere else.
 */
final class RtsIconPicker extends LinearLayout {
	private static final int CARD = RtsEditorTheme.CARD;
	private static final int ACCENT = RtsEditorTheme.ACCENT;
	private static final int TEXT = RtsEditorTheme.INK;
	private static final int TEXT_DIM = RtsEditorTheme.INK_DIM;
	private static final int COLUMNS = 5;

	private final float density;
	private final Sink sink;

	RtsIconPicker(final Context context, final String chosen, final Sink sink) {
		super(context);
		this.density = context.getResources().getDisplayMetrics().density;
		this.sink = sink;
		setOrientation(VERTICAL);
		setPadding(px(12), px(10), px(12), px(12));
		setBackground(rounded(CARD, 0x1A000000, 12, 1));

		addView(header(context));
		addView(mineTitle(context));

		// The player's own pictures come first: an imported picture is the reason this panel is opened most of the time.
		final List<String> mine = RtsIcons.customIds(context);
		if (mine.isEmpty()) {
			addView(empty(context));
		}
		else {
			addView(grid(context, mine, chosen), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT));
		}

		addView(builtInTitle(context));

		final ScrollView scroll = new ScrollView(context);
		scroll.setVerticalScrollBarEnabled(true);
		scroll.addView(grid(context, builtInIds(), chosen), new ScrollView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(232)));
	}

	interface Sink {
		void onPicked(String icon);

		void onClosed();

		/** The player wants a picture from their gallery added to the library. */
		void onImport();

		/** A picture of the player's own was deleted and is no longer available. */
		void onDeleted(String icon);
	}

	private View header(final Context context) {
		final LinearLayout row = new LinearLayout(context);
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		final TextView title = new TextView(context);
		title.setText("图标库");
		title.setTextColor(TEXT);
		title.setTextSize(13);
		title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
		row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final TextView close = new TextView(context);
		close.setText("关闭");
		close.setTextSize(12);
		close.setTextColor(ACCENT);
		close.setPadding(px(10), px(6), px(10), px(6));
		close.setOnClickListener(v -> this.sink.onClosed());
		row.addView(close);
		return row;
	}

	private View mineTitle(final Context context) {
		final LinearLayout row = new LinearLayout(context);
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, px(6), 0, px(2));
		final TextView label = new TextView(context);
		label.setText("我的图标");
		label.setTextColor(TEXT_DIM);
		label.setTextSize(11);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final TextView add = new TextView(context);
		add.setText("＋ 导入图片");
		add.setTextColor(ACCENT);
		add.setTextSize(11);
		add.setPadding(px(10), px(5), px(10), px(5));
		add.setBackground(rounded(0x141E88E5, ACCENT, 7, 1));
		add.setOnClickListener(v -> this.sink.onImport());
		row.addView(add);
		return row;
	}

	private View builtInTitle(final Context context) {
		final TextView label = new TextView(context);
		label.setText("内置图标");
		label.setTextColor(TEXT_DIM);
		label.setTextSize(11);
		label.setPadding(0, px(8), 0, px(2));
		return label;
	}

	private View empty(final Context context) {
		final TextView hint = new TextView(context);
		hint.setText("还没有导入的图片。点「导入图片」从相册选一张，它会留在这里反复使用。");
		hint.setTextColor(TEXT_DIM);
		hint.setTextSize(10);
		hint.setPadding(px(2), px(2), 0, px(4));
		return hint;
	}

	private static List<String> builtInIds() {
		final List<String> ids = new ArrayList<>();
		for (final RtsIcons.Icon icon : RtsIcons.ALL) {
			ids.add(icon.id);
		}
		return ids;
	}

	private View grid(final Context context, final List<String> icons, final String chosen) {
		final LinearLayout grid = new LinearLayout(context);
		grid.setOrientation(VERTICAL);
		LinearLayout line = null;
		for (int i = 0; i < icons.size(); i++) {
			if ((i % COLUMNS) == 0) {
				line = new LinearLayout(context);
				line.setOrientation(HORIZONTAL);
				grid.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
						ViewGroup.LayoutParams.WRAP_CONTENT));
			}
			final String id = icons.get(i);
			final IconCell cell = new IconCell(context, id, id.equals(chosen));
			cell.setOnClickListener(v -> this.sink.onPicked(id));
			if (RtsIcons.isCustom(id)) {
				cell.setLongClickable(true);
				cell.setOnLongClickListener(v -> {
					confirmDelete(id);
					return true;
				});
			}
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, px(62), 1f);
			params.setMargins(px(2), px(3), px(2), px(3));
			line.addView(cell, params);
		}
		return grid;
	}

	/** Deleting one of the player's own pictures, after asking, because every key that used it loses it. */
	private void confirmDelete(final String icon) {
		RtsDialog.create(getContext()).title("删除图标").message("这张图片会从图标库删除，用过它的按键会回到自动图标。")
				.action("删除", false, () -> this.sink.onDeleted(icon)).show();
	}

	/** One cell: the picture over its name, so an icon can be recognised without learning what it is called. */
	private final class IconCell extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final String id;
		private final boolean chosen;

		IconCell(final Context context, final String id, final boolean chosen) {
			super(context);
			this.id = id;
			this.chosen = chosen;
		}

		@Override
		protected void onDraw(final Canvas canvas) {
			final GradientDrawable background = new GradientDrawable();
			background.setColor(this.chosen ? 0x141E88E5 : 0xFFF7F9FA);
			background.setCornerRadius(px(7));
			background.setStroke(Math.max(1, px(1)), this.chosen ? ACCENT : RtsEditorTheme.LINE);
			background.setBounds(0, 0, getWidth(), getHeight());
			background.draw(canvas);
			if (RtsIcons.isCustom(this.id)) {
				RtsIcons.drawCustom(canvas, this.paint, RtsIcons.custom(getContext(), this.id),
						new RectF(getWidth() * 0.18f, getHeight() * 0.10f, getWidth() * 0.82f, getHeight() * 0.62f),
						false);
			}
			else {
				RtsIcons.draw(canvas, this.paint, this.id, getWidth() / 2f, getHeight() * 0.36f, getWidth() * 0.42f,
						this.chosen ? ACCENT : TEXT);
			}
			this.paint.setStyle(Paint.Style.FILL);
			this.paint.setTextAlign(Paint.Align.CENTER);
			this.paint.setTextSize(px(9));
			this.paint.setColor(TEXT_DIM);
			canvas.drawText(RtsIcons.labelOf(this.id), getWidth() / 2f, getHeight() - px(6), this.paint);
		}
	}

	private int px(final float dp) {
		return Math.round(dp * this.density);
	}

	private GradientDrawable rounded(final int fill, final int stroke, final int radiusDp, final int strokeDp) {
		final GradientDrawable drawable = new GradientDrawable();
		drawable.setColor(fill);
		drawable.setCornerRadius(px(radiusDp));
		if (strokeDp > 0) {
			drawable.setStroke(px(strokeDp), stroke);
		}
		return drawable;
	}

	/** The key the picker was opened for, so the overlay can hand the choice back without keeping a reference. */
	static String label(final RtsKeyBinding binding) {
		return RtsIcons.iconOf(binding);
	}
}
