package com.etheller.warsmash.android;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.etheller.warsmash.launcher.CustomCampaigns;
import com.etheller.warsmash.launcher.CustomContent;

/** Match the library's case-insensitive names, including names cleaned up by the importer. */
final class ImportBatch<T> {
	static final class Item<T> {
		final T source;
		final String name;
		final boolean campaign, conflict;

		Item(final T source, final String name, final boolean campaign, final boolean conflict) {
			this.source = source;
			this.name = name;
			this.campaign = campaign;
			this.conflict = conflict;
		}

		String mapPath() { return "Maps\\Custom\\" + this.name; }
	}

	final File root;
	final List<Item<T>> items = new ArrayList<>();
	final List<String> conflicts = new ArrayList<>();
	final List<String> maps = new ArrayList<>();
	final List<String> campaigns = new ArrayList<>();
	private final Map<String, String> names = new HashMap<>();
	private final Set<String> written = new HashSet<>();
	int skipped;
	int failed;
	String firstError;

	ImportBatch(final File root) {
		this.root = root;
		for (final File file : CustomContent.importedMaps(root)) { remember(file.getName()); }
		for (final File file : CustomCampaigns.list(root)) { remember(file.getName()); }
	}

	private String remember(final String name) {
		return this.names.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
	}

	void add(final T source, final String displayName) {
		final boolean campaign = CustomCampaigns.isCampaignName(displayName);
		final String clean = campaign ? CustomCampaigns.campaignFileName(displayName) : CustomContent.mapFileName(displayName);
		final String existing = clean == null ? null : remember(clean);
		if (existing != null) { this.conflicts.add(existing); }
		this.items.add(new Item<>(source, existing != null ? existing : clean != null ? clean : displayName,
				campaign, existing != null));
	}

	/** Recheck before copying. A failed first copy does not block a later valid file of the same name. */
	boolean skip(final Item<T> item, final boolean replace) {
		if (replace && item.conflict) { return false; }
		return this.written.contains(item.name) || (item.campaign ? CustomCampaigns.wouldReplace(this.root, item.name)
				: CustomContent.wouldReplace(this.root, item.name));
	}

	int completed() {
		return this.maps.size() + this.campaigns.size() + this.failed + this.skipped;
	}

	void imported(final Item<T> item) {
		this.written.add(item.name);
		if (item.campaign) { this.campaigns.add(item.name); }
		else { this.maps.add(item.mapPath()); }
	}

	void failed(final String message) {
		if (this.failed++ == 0) { this.firstError = message; }
	}
}
