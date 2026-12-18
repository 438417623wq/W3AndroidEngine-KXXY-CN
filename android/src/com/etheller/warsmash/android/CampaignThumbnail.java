package com.etheller.warsmash.android;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog.Entry;

/** Only visible rows own bitmaps. Scrolling or leaving the page cancels queued archive reads. */
final class CampaignThumbnail extends ImageView implements ViewTreeObserver.OnScrollChangedListener {
	private final LauncherActivity host;
	private final Entry entry;
	private final int mission;
	private final Rect area = new Rect();
	private volatile Object pending;
	private boolean loaded;
	private View[] fallback;

	CampaignThumbnail(LauncherActivity host, Entry entry, int mission) {
		super(host);
		this.host = host;
		this.entry = entry;
		this.mission = mission;
		setScaleType(ScaleType.FIT_CENTER);
	}

	void fallback(ViewGroup row) {
		fallback = new View[row.getChildCount()];
		for (int i = 0; i < fallback.length; i++) fallback[i] = row.getChildAt(i);
	}

	@Override protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		getViewTreeObserver().addOnScrollChangedListener(this);
		post(this::onScrollChanged);
	}

	@Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
		super.onLayout(changed, l, t, r, b);
		if (changed) post(this::onScrollChanged);
	}

	@Override protected void onDetachedFromWindow() {
		getViewTreeObserver().removeOnScrollChangedListener(this);
		release();
		super.onDetachedFromWindow();
	}

	private void release() {
		pending = null;
		if (loaded) {
			loaded = false;
			setImageDrawable(null);
			for (View view : fallback) view.setVisibility(VISIBLE);
		}
	}

	@Override public void onScrollChanged() {
		if (!isAttachedToWindow() || !getGlobalVisibleRect(area)) {
			release();
			return;
		}
		if (loaded || pending != null) return;
		GameCatalog source = host.catalog;
		String key = entry.getCustomFile().getAbsolutePath() + "#" + mission;
		Bitmap cached = source.thumbnails.get(key);
		if (cached != null) {
			show(cached);
			return;
		}
		Object token = new Object();
		pending = token;
		source.thumbnail(entry, mission, () -> pending == token, image -> {
			if (pending != token || host.catalog != source) return;
			pending = null;
			loaded = true;
			if (image != null) {
				Bitmap bitmap = GameCatalog.bitmap(image);
				source.thumbnails.put(key, bitmap);
				show(bitmap);
			}
		});
	}

	private void show(Bitmap bitmap) {
		loaded = true;
		setImageBitmap(bitmap);
		for (View view : fallback) view.setVisibility(INVISIBLE);
	}
}
