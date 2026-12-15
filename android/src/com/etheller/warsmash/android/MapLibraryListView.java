package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.ListView;

/** Native scrolling list inside the launcher's existing dark-gold map frame. */
final class MapLibraryListView extends ListView {
	MapLibraryListView(final Context context) {
		super(context);
		setDivider(null);
		setCacheColorHint(Color.TRANSPARENT);
		// setSelector(int) accepts a drawable resource ID, not an ARGB color. Transparent is 0,
		// which throws Resources.NotFoundException before the custom-game page can open.
		setSelector(new ColorDrawable(Color.TRANSPARENT));
		setOverScrollMode(View.OVER_SCROLL_NEVER);
	}
}
