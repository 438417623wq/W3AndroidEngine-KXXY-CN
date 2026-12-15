package com.etheller.warsmash.android;

import android.app.Instrumentation;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

/** Runs against the real Android framework in an isolated test APK; needs no game data. */
public final class MapLibraryListRegression extends Instrumentation {
	@Override public void onCreate(final Bundle arguments) {
		super.onCreate(arguments);
		start();
	}

	@Override public void onStart() {
		final Bundle result = new Bundle();
		final Throwable[] failure = new Throwable[1];
		runOnMainSync(() -> {
			try {
				final Context context = new ContextThemeWrapper(getTargetContext(),
						android.R.style.Theme_Material_NoActionBar);
				boolean reproduced = false;
				try {
					new ListView(context).setSelector(Color.TRANSPARENT);
				}
				catch (final Resources.NotFoundException expected) {
					reproduced = true;
					result.putString("originalCrash", expected.toString());
				}
				check(reproduced, "Original selector call must reproduce resource lookup crash");
				for (final int count : new int[] { 0, 1, 1000 }) {
					final MapLibraryListView list = new MapLibraryListView(context);
					check(list.getSelector() instanceof ColorDrawable, "Selector must be a drawable");
					check(((ColorDrawable) list.getSelector()).getColor() == Color.TRANSPARENT, "Selector must be transparent");
					final Rows rows = new Rows(context, count);
					list.setAdapter(rows);
					list.setEmptyView(new TextView(context));
					layout(list);
					check(list.getCount() == count, "Map count mismatch");
					if (count > 0) {
						list.setSelection(count - 1);
						layout(list);
						check(list.getLastVisiblePosition() == count - 1, "Cannot scroll to final map");
						rows.count = 0;
						rows.notifyDataSetChanged();
						layout(list);
						check(list.getEmptyView().getVisibility() == View.VISIBLE, "Empty state missing");
						rows.count = count;
						rows.notifyDataSetChanged();
						layout(list);
						check(list.getVisibility() == View.VISIBLE, "List does not recover from empty state");
					}
				}
			}
			catch (final Throwable e) { failure[0] = e; }
		});
		if (failure[0] != null) {
			result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(failure[0]));
			finish(1, result);
		}
		else {
			result.putString("stream", "PASS: original crash reproduced; production list opens with 0, 1 and 1000 maps; scrolling and empty-list transitions passed.");
			finish(-1, result);
		}
	}

	private static void layout(final ListView list) {
		list.measure(View.MeasureSpec.makeMeasureSpec(420, View.MeasureSpec.EXACTLY),
				View.MeasureSpec.makeMeasureSpec(450, View.MeasureSpec.EXACTLY));
		list.layout(0, 0, 420, 450);
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) { throw new AssertionError(message); }
	}

	private static final class Rows extends BaseAdapter {
		final Context context;
		int count;
		Rows(final Context context, final int count) { this.context = context; this.count = count; }
		@Override public int getCount() { return this.count; }
		@Override public Object getItem(final int position) { return position; }
		@Override public long getItemId(final int position) { return position; }
		@Override public View getView(final int position, final View convertView, final ViewGroup parent) {
			final TextView row = convertView instanceof TextView ? (TextView) convertView : new TextView(this.context);
			row.setText("Map " + position);
			row.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, 96));
			return row;
		}
	}
}
