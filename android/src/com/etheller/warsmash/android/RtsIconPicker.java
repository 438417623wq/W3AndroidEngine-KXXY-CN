package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.etheller.warsmash.input.touch.RtsKeyBinding;

/**
 * The grid of built-in pictures, shown over the editor. Each cell draws the icon itself, so what is picked is what the
 * key will show; picking one closes the picker and leaves the key highlighted.
 */
final class RtsIconPicker extends LinearLayout {
	private static final int CARD = 0xFF141C1F;
	private static final int ACCENT = 0xFF2FD8CB;
	private static final int TEXT = 0xFFE8F1F2;
	private static final int TEXT_DIM = 0xFF8FA3A8;
	private static final int COLUMNS = 5;

	private final float density;

	RtsIconPicker(final Context context, final String chosen, final Sink sink) {
		super(context);
		this.density = context.getResources().getDisplayMetrics().density;
		setOrientation(VERTICAL);
		setPadding(px(12), px(10), px(12), px(12));
		setBackground(rounded(CARD, 0x772FD8CB, 18, 1));

		final LinearLayout header = new LinearLayout(context);
		header.setOrientation(HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		final TextView title = new TextView(context);
		title.setText("选择图标");
		title.setTextColor(TEXT);
		title.setTextSize(13);
		header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final TextView close = new TextView(context);
		close.setText("关闭");
		close.setTextSize(12);
		close.setTextColor(ACCENT);
		close.setPadding(px(10), px(6), px(10), px(6));
		close.setOnClickListener(v -> sink.onClosed());
		header.addView(close);
		addView(header);

		final ScrollView scroll = new ScrollView(context);
		final LinearLayout grid = new LinearLayout(context);
		grid.setOrientation(VERTICAL);
		LinearLayout line = null;
		for (int i = 0; i < RtsIcons.ALL.size(); i++) {
			if ((i % COLUMNS) == 0) {
				line = new LinearLayout(context);
				line.setOrientation(HORIZONTAL);
				grid.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
						ViewGroup.LayoutParams.WRAP_CONTENT));
			}
			final RtsIcons.Icon icon = RtsIcons.ALL.get(i);
			final IconCell cell = new IconCell(context, icon, icon.id.equals(chosen));
			cell.setOnClickListener(v -> sink.onPicked(icon.id));
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, px(64), 1f);
			params.setMargins(px(2), px(3), px(2), px(3));
			line.addView(cell, params);
		}
		scroll.addView(grid, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(220)));
	}

	interface Sink {
		void onPicked(String icon);

		void onClosed();
	}

	/** One cell: the picture over its name, so an icon can be recognised without learning what it is called. */
	private final class IconCell extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RtsIcons.Icon icon;
		private final boolean chosen;

		IconCell(final Context context, final RtsIcons.Icon icon, final boolean chosen) {
			super(context);
			this.icon = icon;
			this.chosen = chosen;
		}

		@Override
		protected void onDraw(final Canvas canvas) {
			final GradientDrawable background = new GradientDrawable();
			background.setColor(this.chosen ? 0x332FD8CB : 0x22000000);
			background.setCornerRadius(px(10));
			background.setStroke(px(1), this.chosen ? ACCENT : 0x33FFFFFF);
			background.setBounds(0, 0, getWidth(), getHeight());
			background.draw(canvas);
			RtsIcons.draw(canvas, this.paint, this.icon.id, getWidth() / 2f, getHeight() * 0.36f,
					getWidth() * 0.42f, this.chosen ? ACCENT : TEXT);
			this.paint.setStyle(Paint.Style.FILL);
			this.paint.setTextAlign(Paint.Align.CENTER);
			this.paint.setTextSize(px(9));
			this.paint.setColor(TEXT_DIM);
			canvas.drawText(this.icon.label, getWidth() / 2f, getHeight() - px(6), this.paint);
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
