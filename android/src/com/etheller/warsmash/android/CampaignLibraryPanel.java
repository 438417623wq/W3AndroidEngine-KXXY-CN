package com.etheller.warsmash.android;

import java.util.List;

import android.view.View;
import android.widget.FrameLayout;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog.Entry;

/** The campaign keeps its picture, title, scene and mission navigation. */
final class CampaignLibraryPanel extends LibraryPanel<Entry> {
	private final CampaignPage page;
	private final Entry chosen;
	private final List<Entry> entries;

	CampaignLibraryPanel(final CampaignPage page, final State state, final FrameLayout panel, final float width,
			final float height, final float inset, final float rowH, final Entry chosen) {
		super(page.activity, state, panel, width, height, inset, rowH,
				chosen == null ? null : chosen.getCustomFile().getName(), true);
		this.page = page;
		this.chosen = chosen;
		this.entries = this.activity.campaigns.custom;
		show();
	}

	@Override void collect(final List<Entry> lines) {
		for (final Entry entry : this.entries) {
			if (matches(path(entry), label(entry))) { lines.add(entry); }
		}
	}

	@Override String path(final Entry entry) { return entry.getCustomFile().getName(); }
	@Override String label(final Entry entry) { return entry.getData().getName(); }
	@Override View row(final Entry entry, final float width, final float height) {
		return this.page.chooseRow(entry, this.chosen, width);
	}
	@Override void open(final Entry entry) { this.page.choose(entry); }
}
