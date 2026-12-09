package com.etheller.warsmash.android;

import static com.etheller.warsmash.launcher.LauncherKeys.KEY_MAP;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.InputType;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.launcher.MapLibrary;
import com.etheller.warsmash.launcher.MapListCache;
import com.etheller.warsmash.launcher.MapSections;
import com.etheller.warsmash.launcher.UserMapFiles;

/** Search, favorites and deletion inside the existing custom-game list frame. */
final class MapLibraryPanel extends LauncherViews {
	private static final String FAVORITES = "mapLibraryFavoritesV1";

	static final class State {
		String query = "";
		boolean favoritesOnly;
		boolean managing;
		boolean busy;
		String scope;
		final Set<String> selected = new LinkedHashSet<>();
	}

	private final State state;
	private final CustomGamePage page;
	private final List<GameCatalog.MapEntry> maps;
	private final List<MapListCache.Skipped> skipped;
	private final Consumer<String> choose;
	private final File root;
	private final String scope;
	private final float width, rowH;
	private final Set<String> favorites;
	private final List<MapSections.Line> lines = new ArrayList<>();
	private final ListView list;
	private final FrameLayout actions;
	private final TextView all, starred, search, empty, summary;
	private final MapAdapter adapter = new MapAdapter();
	private String chosen;

	boolean isBusy() {
		return this.state.busy;
	}

	MapLibraryPanel(final CustomGamePage page, final State state, final FrameLayout panel,
			final float width, final float height, final float inset, final float rowH,
			final List<GameCatalog.MapEntry> maps, final String chosen, final Consumer<String> choose) {
		super(page.activity);
		this.page = page;
		this.state = state;
		this.maps = maps;
		this.skipped = this.activity.catalog.skippedMaps();
		this.chosen = chosen;
		this.choose = choose;
		this.root = this.activity.customContent.folder();
		this.scope = GameCatalog.dataKey(this.activity.ini) + "\n" + (this.root == null ? "" : this.root.getAbsolutePath());
		if (!this.scope.equals(this.state.scope)) {
			this.state.selected.clear();
			this.state.scope = this.scope;
		}
		this.favorites = new HashSet<>(this.activity.preferences.getStringSet(FAVORITES, Collections.emptySet()));
		this.width = width;
		this.rowH = rowH;
		final float gap = 6;
		final float tabW = (width - (2 * gap)) / 3;
		this.all = control(getString(R.string.map_library_all), v -> switchTab(false));
		this.starred = control(getString(R.string.map_library_favorites), v -> switchTab(true));
		this.search = control(getString(R.string.map_library_search), v -> showSearch());
		place(panel, this.all, inset, inset, tabW, rowH);
		place(panel, this.starred, inset + tabW + gap, inset, tabW, rowH);
		place(panel, this.search, inset + (2 * (tabW + gap)), inset, tabW, rowH);
		this.actions = new FrameLayout(this.activity);
		place(panel, this.actions, inset, inset + rowH + gap, width, rowH);
		this.summary = text("", this.activity.board.tablet ? 24 : 20, this.activity.art.text2());
		final float noteH = rowH * 0.4f;
		final float noteY = inset + (2 * rowH) + (2 * gap);
		place(panel, this.summary, inset, noteY, width, noteH);
		final float listY = noteY + noteH;
		final float listH = height - inset - listY;
		this.list = new MapLibraryListView(this.activity);
		this.list.setAdapter(this.adapter);
		place(panel, this.list, inset, listY, width, listH);
		this.empty = lines("", this.activity.board.body, this.activity.art.text2(), 4);
		place(panel, this.empty, inset + 8, listY + 12, width - 16, listH - 24);
		this.list.setEmptyView(this.empty);
		refresh();
		for (int i = 0; i < this.lines.size(); i++) {
			if ((this.lines.get(i).map != null) && this.lines.get(i).map.path.equals(chosen)) {
				this.list.setSelection(i);
				break;
			}
		}
	}

	private TextView control(final String label, final View.OnClickListener click) {
		final TextView button = ModernUiKit.menuButton(this.activity, label,
				(this.activity.board.tablet ? 28 : 24) * this.activity.scale, this.activity.art.font(),
				px(8), Math.max(1, px(2)), false, px(6), null);
		onTap(button, false, click);
		return button;
	}

	private String key(final String path) {
		return MapLibrary.favoriteKey(this.scope, path);
	}

	private void switchTab(final boolean favoritesOnly) {
		if (this.state.busy) {
			return;
		}
		this.state.favoritesOnly = favoritesOnly;
		this.state.selected.clear();
		refresh();
		this.list.setSelection(0);
	}

	private void refresh() {
		final List<GameCatalog.MapEntry> visible = new ArrayList<>();
		for (final GameCatalog.MapEntry map : this.maps) {
			if ((!this.state.favoritesOnly || this.favorites.contains(key(map.path)))
					&& MapLibrary.matches(map.name, map.path, this.state.query)) {
				visible.add(map);
			}
		}
		final List<MapListCache.Skipped> broken = new ArrayList<>();
		for (final MapListCache.Skipped map : this.skipped) {
			if ((!this.state.favoritesOnly || this.favorites.contains(key(map.path)))
					&& MapLibrary.matches("", map.path, this.state.query)) {
				broken.add(map);
			}
		}
		this.lines.clear();
		this.lines.addAll(MapSections.lines(visible, broken));
		this.all.setSelected(!this.state.favoritesOnly);
		this.starred.setSelected(this.state.favoritesOnly);
		this.search.setSelected(!this.state.query.isEmpty());
		this.search.setContentDescription(getString(R.string.map_library_search_hint) + " " + this.state.query);
		this.summary.setText(this.state.busy ? getString(R.string.map_library_working)
				: this.state.managing ? getString(R.string.map_library_selected, this.state.selected.size())
				: this.state.query.isEmpty() ? getString(R.string.map_library_count, visible.size() + broken.size())
				: getString(R.string.map_library_results, visible.size() + broken.size(), this.state.query));
		this.empty.setText(getString(!this.state.query.isEmpty() ? R.string.map_library_no_results
				: this.state.favoritesOnly ? R.string.map_library_no_favorites : R.string.game_no_maps));
		this.actions.removeAllViews();
		final String[] labels = this.state.managing
				? new String[] { getString(R.string.map_library_select_all), getString(R.string.map_library_delete),
						getString(R.string.map_library_done) }
				: new String[] { getString(R.string.game_import_map), getString(R.string.map_library_manage) };
		final float gap = 6;
		final float actionW = (this.width - ((labels.length - 1) * gap)) / labels.length;
		for (int i = 0; i < labels.length; i++) {
			final int at = i;
			final TextView button = control(labels[i], v -> action(at));
			button.setEnabled(!this.state.busy && (!this.state.managing || i != 1 || !this.state.selected.isEmpty()));
			place(this.actions, button, i * (actionW + gap), 0, actionW, this.rowH);
		}
		this.all.setEnabled(!this.state.busy);
		this.starred.setEnabled(!this.state.busy);
		this.search.setEnabled(!this.state.busy);
		this.adapter.notifyDataSetChanged();
	}

	private void action(final int at) {
		if (!this.state.managing) {
			if (at == 0) {
				this.activity.customContent.chooseMap();
			}
			else {
				this.state.managing = true;
				refresh();
			}
		}
		else if (at == 0) {
			selectAll();
		}
		else if (at == 1) {
			askDelete();
		}
		else {
			this.state.managing = false;
			this.state.selected.clear();
			refresh();
		}
	}

	private void toggleSelection(final String path) {
		if (this.state.busy) {
			return;
		}
		if (UserMapFiles.resolve(this.root, path) == null) {
			this.activity.dialogs.showMessage(getString(R.string.map_library_manage),
					getString(R.string.map_library_read_only));
			return;
		}
		if (!this.state.selected.remove(path)) {
			this.state.selected.add(path);
		}
		refresh();
	}

	private void selectAll() {
		final List<String> paths = new ArrayList<>();
		for (final MapSections.Line line : this.lines) {
			if (line.heading == null) {
				paths.add(line.map != null ? line.map.path : line.skipped.path);
			}
		}
		this.state.busy = true;
		refresh();
		final int generation = this.activity.generation;
		new Thread(() -> {
			final Set<String> available = new LinkedHashSet<>();
			for (final String path : paths) {
				if (UserMapFiles.resolve(this.root, path) != null) {
					available.add(path);
				}
			}
			this.activity.runOnUiThread(() -> {
				this.state.busy = false;
				if (generation != this.activity.generation || this.activity.isDestroyed()) {
					refreshCurrentPage();
					return;
				}
				if (this.state.selected.equals(available)) {
					this.state.selected.clear();
				}
				else {
					this.state.selected.clear();
					this.state.selected.addAll(available);
				}
				refresh();
			});
		}, "MapSelection").start();
	}

	private void showSearch() {
		final boolean t = this.activity.board.tablet;
		final float w = t ? 1200 : 900, h = t ? 500 : 390, inset = t ? 60 : 40;
		final FrameLayout box = this.activity.dialogs.dialogBox(w, h);
		if (box == null) {
			return;
		}
		place(box, text(getString(R.string.map_library_search), this.activity.board.title, this.activity.art.gold()),
				inset, inset, w - (2 * inset), -1);
		final EditText field = nameField(t ? 36 : 28);
		field.setHint(getString(R.string.map_library_search_hint));
		field.setContentDescription(getString(R.string.map_library_search_hint));
		field.setInputType(InputType.TYPE_CLASS_TEXT);
		field.setFilters(new InputFilter[] { new InputFilter.LengthFilter(128) });
		field.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
		field.setText(this.state.query);
		field.setSelection(field.length());
		place(box, field, inset, t ? 150 : 110, w - (2 * inset), t ? 110 : 96);
		final Runnable apply = () -> {
			this.state.query = field.getText().toString().trim();
			this.state.selected.clear();
			this.activity.dialogs.closeDialog();
			refresh();
			this.list.setSelection(0);
		};
		final float gap = 16, buttonW = (w - (2 * inset) - gap) / 2;
		place(box, button(getString(R.string.map_library_clear), this.activity.board.buttonH,
				this.activity.board.buttonText, v -> { field.setText(""); apply.run(); }), inset,
				h - inset - this.activity.board.buttonH, buttonW, this.activity.board.buttonH);
		place(box, button(getString(R.string.map_library_search), this.activity.board.buttonH,
				this.activity.board.buttonText, v -> apply.run()), inset + buttonW + gap,
				h - inset - this.activity.board.buttonH, buttonW, this.activity.board.buttonH);
		field.setOnEditorActionListener((v, id, event) -> {
			if (id == EditorInfo.IME_ACTION_SEARCH) { apply.run(); return true; }
			return false;
		});
		this.activity.dialogs.typeInDialog(field);
		this.activity.dialogs.showKeyboard(field);
	}

	private void askDelete() {
		final List<String> paths = new ArrayList<>(this.state.selected);
		if (paths.isEmpty()) {
			return;
		}
		this.state.busy = true;
		refresh();
		final int generation = this.activity.generation;
		new Thread(() -> {
			long bytes = 0;
			for (final String path : paths) {
				final File file = UserMapFiles.resolve(this.root, path);
				if (file != null) { bytes += file.length(); }
			}
			final String size = Formatter.formatShortFileSize(this.activity, bytes);
			this.activity.runOnUiThread(() -> {
				this.state.busy = false;
				if (this.activity.isDestroyed() || generation != this.activity.generation) { refreshCurrentPage(); return; }
				refresh();
				final StringBuilder names = new StringBuilder();
				for (int i = 0; i < Math.min(3, paths.size()); i++) {
					names.append(MapSections.fileName(paths.get(i))).append('\n');
				}
				if (paths.size() > 3) { names.append("…\n"); }
				this.activity.dialogs.showQuestion(getString(R.string.map_library_delete_question, paths.size(), size),
						names + getString(R.string.map_library_delete_warning),
						new CharSequence[] { getString(R.string.game_no), getString(R.string.map_library_delete) },
						new Runnable[] { null, () -> delete(paths) }, null, 7, true);
			});
		}, "MapDeletePreview").start();
	}

	private void refreshCurrentPage() {
		if (!this.activity.isDestroyed() && this.activity.shown == LauncherActivity.PAGE_CUSTOM) {
			this.page.showCustom();
		}
	}

	private void delete(final List<String> paths) {
		this.state.busy = true;
		refresh();
		new Thread(() -> {
			final Set<String> deleted = new HashSet<>();
			for (final String path : paths) {
				if (UserMapFiles.delete(this.root, path)) { deleted.add(path); }
			}
			if (!deleted.isEmpty()) {
				FolderDataSource.dropIndex(new File(this.root, "Maps"));
			}
			this.activity.runOnUiThread(() -> {
				this.state.busy = false;
				final Set<String> saved = new HashSet<>(this.activity.preferences.getStringSet(FAVORITES, Collections.emptySet()));
				for (final String path : deleted) { saved.remove(key(path)); }
				final android.content.SharedPreferences.Editor edit = this.activity.preferences.edit().putStringSet(FAVORITES, saved);
				final String current = this.activity.preferences.getString(KEY_MAP, "");
				for (final String path : deleted) {
					if (MapLibrary.pathKey(path).equals(MapLibrary.pathKey(current))) { edit.remove(KEY_MAP); }
				}
				edit.apply();
				this.state.selected.removeAll(deleted);
				if (this.activity.isDestroyed()) { return; }
				this.activity.reloadContent();
				if (this.activity.shown == LauncherActivity.PAGE_CUSTOM) {
					this.page.showCustom();
					this.activity.dialogs.showMessage(getString(R.string.map_library_manage),
							getString(R.string.map_library_deleted, deleted.size(), paths.size() - deleted.size()));
				}
			});
		}, "MapDelete").start();
	}

	private final class MapAdapter extends BaseAdapter {
		@Override public int getCount() { return lines.size(); }
		@Override public Object getItem(final int position) { return lines.get(position); }
		@Override public long getItemId(final int position) { return position; }
		@Override public int getViewTypeCount() { return 2; }
		@Override public int getItemViewType(final int position) { return lines.get(position).heading != null ? 0 : 1; }
		@Override public boolean isEnabled(final int position) { return lines.get(position).heading == null; }
		@Override public boolean areAllItemsEnabled() { return false; }

		@Override public View getView(final int position, final View recycled, final ViewGroup parent) {
			final MapSections.Line line = lines.get(position);
			if (line.heading != null) {
				final View heading = headingRow(line.heading, rowH);
				heading.setLayoutParams(new android.widget.AbsListView.LayoutParams(MATCH, px(rowH * 0.6f)));
				return heading;
			}
			final FrameLayout row = recycled instanceof FrameLayout ? (FrameLayout) recycled : new FrameLayout(activity);
			row.removeAllViews();
			row.setLayoutParams(new android.widget.AbsListView.LayoutParams(MATCH, px(rowH)));
			final String path = line.map != null ? line.map.path : line.skipped.path;
			final float actionW = rowH;
			final View content = line.map != null ? page.mapRow(line.map, width - actionW, rowH)
					: page.skippedRow(line.skipped, width - actionW, rowH);
			place(row, content, 0, 0, width - actionW, rowH);
			onTap(content, false, v -> {
				if (state.busy) { return; }
				if (state.managing) { toggleSelection(path); }
				else if (line.map != null) { chosen = path; choose.accept(path); adapter.notifyDataSetChanged(); }
			});
			content.setOnLongClickListener(v -> {
				if (!state.busy) { state.managing = true; toggleSelection(path); refresh(); }
				return true;
			});
			final TextView star = text(state.managing ? (state.selected.contains(path) ? "☑" : "☐")
					: favorites.contains(key(path)) ? "★" : "☆", activity.board.tablet ? 48 : 42,
					favorites.contains(key(path)) ? activity.art.gold() : activity.art.text2());
			star.setTypeface(Typeface.DEFAULT);
			star.setGravity(Gravity.CENTER);
			star.setEnabled(!state.busy);
			star.setContentDescription(state.managing ? getString(R.string.map_library_select_map, MapSections.fileName(path))
					: getString(favorites.contains(key(path)) ? R.string.map_library_unfavorite : R.string.map_library_favorite,
							LauncherKit.glueText(line.map != null ? line.map.label : MapSections.fileName(path))));
			onTap(star, false, v -> {
				if (state.managing) { toggleSelection(path); return; }
				if (!favorites.remove(key(path))) { favorites.add(key(path)); }
				activity.preferences.edit().putStringSet(FAVORITES, new HashSet<>(favorites)).apply();
				refresh();
			});
			if (line.map != null || state.managing || favorites.contains(key(path))) {
				place(row, star, width - actionW, 0, actionW, rowH);
			}
			markRow(row, state.managing ? state.selected.contains(path) : path.equals(chosen));
			return row;
		}
	}
}
