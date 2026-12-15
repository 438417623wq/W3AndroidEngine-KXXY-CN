package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import android.view.View;
import android.widget.FrameLayout;

import com.etheller.warsmash.launcher.MapListCache;
import com.etheller.warsmash.launcher.MapSections;

final class MapLibraryPanel extends LibraryPanel<MapSections.Line> {
	private final CustomGamePage page;
	private final List<GameCatalog.MapEntry> maps;
	private final List<MapListCache.Skipped> skipped;
	private final Consumer<String> select;

	MapLibraryPanel(final CustomGamePage page, final State state, final FrameLayout panel, final float width,
			final float height, final float inset, final float rowH, final List<GameCatalog.MapEntry> maps,
			final String chosen, final Consumer<String> select) {
		super(page.activity, state, panel, width, height, inset, rowH, chosen, false);
		this.page = page;
		this.maps = maps;
		this.skipped = this.activity.catalog.skippedMaps();
		this.select = select;
		show();
	}

	@Override void collect(final List<MapSections.Line> lines) {
		final List<GameCatalog.MapEntry> visible = new ArrayList<>();
		for (final GameCatalog.MapEntry map : this.maps) {
			if (matches(map.path, map.name)) { visible.add(map); }
		}
		final List<MapListCache.Skipped> broken = new ArrayList<>();
		for (final MapListCache.Skipped map : this.skipped) {
			if (matches(map.path, "")) { broken.add(map); }
		}
		lines.addAll(MapSections.lines(visible, broken));
	}

	@Override String path(final MapSections.Line line) {
		return line.heading != null ? null : line.map != null ? line.map.path : line.skipped.path;
	}

	@Override String label(final MapSections.Line line) {
		return line.heading != null ? line.heading : line.map != null ? line.map.label : MapSections.fileName(line.skipped.path);
	}

	@Override View row(final MapSections.Line line, final float width, final float height) {
		return line.map != null ? this.page.mapRow(line.map, width, height) : this.page.skippedRow(line.skipped, width, height);
	}

	@Override void open(final MapSections.Line line) {
		if (line.map != null) {
			choose(line.map.path);
			this.select.accept(line.map.path);
		}
	}
}
