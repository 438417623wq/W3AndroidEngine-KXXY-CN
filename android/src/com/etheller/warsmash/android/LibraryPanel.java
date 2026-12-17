package com.etheller.warsmash.android;

import static com.etheller.warsmash.launcher.LauncherKeys.KEY_CAMPAIGN;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_CUSTOM_CAMPAIGN;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_MAP;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_MISSION;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import android.content.SharedPreferences;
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
import com.etheller.warsmash.launcher.LibraryRemoval;
import com.etheller.warsmash.launcher.MapSections;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog;

/** Shared library controls, filtered selection and confirmation for custom maps and campaigns. */
abstract class LibraryPanel<T> extends LauncherViews {
	static final class State {
		String query = "";
		boolean favoritesOnly, managing, busy;
		String scope;
		final MapLibrary.Selection selection = new MapLibrary.Selection();
		final Set<String> selected = this.selection.selected;

		void reset() {
			this.query = "";
			this.favoritesOnly = this.managing = false;
			this.selected.clear();
		}

		void leavePage() {
			this.managing = false;
			this.selected.clear();
		}
	}

	private final State state;
	private final boolean campaigns;
	private final boolean allowStars, allowSearch, allowManage;
	private final String scope, favoritesKey;
	private final float width, rowH;
	private final Set<String> favorites;
	private final List<T> lines = new ArrayList<>();
	private final ListView list;
	private final FrameLayout actions;
	private final TextView all, starred, search, empty, summary;
	private final LibraryAdapter adapter = new LibraryAdapter();
	private String chosen;
	private int visibleCount;

	final void choose(final String path) {
		this.chosen = path;
		this.adapter.notifyDataSetChanged();
	}

	boolean isBusy() { return this.state.busy; }

	LibraryPanel(final LauncherActivity activity, final State state, final FrameLayout panel, final float width,
			final float height, final float inset, final float rowH, final String chosen, final boolean campaigns) {
		super(activity);
		this.state = state;
		this.campaigns = campaigns;
		final KxFeatures features = new KxFeatures(activity);
		this.allowStars = features.enabled(campaigns ? KxFeatures.Item.CAM_STAR : KxFeatures.Item.MAP_STAR);
		this.allowSearch = features.enabled(campaigns ? KxFeatures.Item.CAM_SEARCH : KxFeatures.Item.MAP_SEARCH);
		this.allowManage = features.enabled(campaigns ? KxFeatures.Item.CAM_MANAGE : KxFeatures.Item.MAP_MANAGE);
		if (!this.allowStars) state.favoritesOnly = false;
		if (!this.allowSearch) state.query = "";
		if (!this.allowManage) state.leavePage();
		this.chosen = chosen;
		this.favoritesKey = campaigns ? "campaignLibraryFavoritesV1" : "mapLibraryFavoritesV1";
		final File root = activity.customContent.folder();
		this.scope = (campaigns ? "" : com.etheller.warsmash.launcher.CustomContent.gameSourcesKey(
				activity.ini.get("DataSources")) + "\n") + (root == null ? "" : root.getAbsolutePath());
		if (!this.scope.equals(state.scope)) {
			state.reset();
			state.scope = this.scope;
		}
		this.favorites = new HashSet<>(activity.preferences.getStringSet(this.favoritesKey, Collections.emptySet()));
		this.width = width;
		this.rowH = rowH;
		final float gap = 6;
		final int tabs = (this.allowStars ? 2 : 0) + (this.allowSearch ? 1 : 0);
		final float tabW = (width - ((tabs - 1) * gap)) / Math.max(1, tabs);
		final float actionY = inset + (tabs == 0 ? 0 : rowH + gap);
		this.all = control(getString(R.string.map_library_all), v -> switchTab(false));
		this.starred = control(getString(R.string.map_library_favorites), v -> switchTab(true));
		this.search = control(getString(R.string.map_library_search), v -> showSearch());
		if (this.allowStars) place(panel, this.all, inset, inset, tabW, rowH);
		if (this.allowStars) place(panel, this.starred, inset + tabW + gap, inset, tabW, rowH);
		if (this.allowSearch) place(panel, this.search, inset + (this.allowStars ? 2 * (tabW + gap) : 0), inset, tabW, rowH);
		this.actions = new FrameLayout(this.activity);
		place(panel, this.actions, inset, actionY, width, rowH);
		this.summary = text("", this.activity.board.tablet ? 24 : 20, this.activity.art.text2());
		final float noteH = rowH * 0.4f;
		final float noteY = actionY + rowH + gap;
		place(panel, this.summary, inset, noteY, width, noteH);
		final float listY = noteY + noteH;
		final float listH = height - inset - listY;
		this.list = new MapLibraryListView(this.activity);
		this.list.setAdapter(this.adapter);
		place(panel, this.list, inset, listY, width, listH);
		this.empty = lines("", this.activity.board.body, this.activity.art.text2(), 4);
		place(panel, this.empty, inset + 8, listY + 12, width - 16, listH - 24);
		this.list.setEmptyView(this.empty);
	}

	abstract void collect(List<T> lines);
	abstract String path(T line);
	abstract String label(T line);
	abstract View row(T line, float width, float height);
	abstract void open(T line);

	final void show() {
		refresh();
		for (int i = 0; this.chosen != null && i < this.lines.size(); i++) {
			if (this.chosen.equals(path(this.lines.get(i)))) {
				this.list.setSelection(i);
				break;
			}
		}
	}

	final boolean matches(final String path, final String name) {
		return (!this.state.favoritesOnly || this.favorites.contains(key(path)))
				&& MapLibrary.matches(name, path, this.state.query);
	}

	private TextView control(final String label, final View.OnClickListener click) {
		final TextView button = ModernUiKit.menuButton(this.activity, label,
				(this.activity.board.tablet ? 28 : 24) * this.activity.scale, this.activity.art.font(),
				px(8), Math.max(1, px(2)), false, px(6), null);
		onTap(button, false, click);
		return button;
	}

	private String key(final String path) {
		return this.campaigns ? this.scope + "\n" + path : MapLibrary.favoriteKey(this.scope, path);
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
		this.lines.clear();
		collect(this.lines);
		final List<String> paths = new ArrayList<>();
		for (final T line : this.lines) {
			final String path = path(line);
			if (path != null) { paths.add(path); }
		}
		this.visibleCount = paths.size();
		this.state.selection.show(paths);
		updateControls();
	}

	private String hint() {
		return getString(this.campaigns ? R.string.campaign_library_search_hint : R.string.map_library_search_hint);
	}

	private void updateControls() {
		this.all.setSelected(!this.state.favoritesOnly);
		this.starred.setSelected(this.state.favoritesOnly);
		this.search.setSelected(!this.state.query.isEmpty());
		this.search.setContentDescription(hint() + " " + this.state.query);
		this.summary.setText(this.state.busy ? getString(R.string.map_library_working)
				: this.state.managing ? getString(R.string.library_selected, this.state.selected.size(), this.visibleCount)
				: this.state.query.isEmpty() ? getString(this.campaigns ? R.string.campaign_library_count
						: R.string.map_library_count, this.visibleCount)
				: getString(this.campaigns ? R.string.campaign_library_results : R.string.map_library_results,
						this.visibleCount, this.state.query));
		this.empty.setText(getString(!this.state.query.isEmpty()
				? (this.campaigns ? R.string.campaign_library_no_results : R.string.map_library_no_results)
				: this.state.favoritesOnly ? (this.campaigns ? R.string.campaign_library_no_favorites : R.string.map_library_no_favorites)
				: (this.campaigns ? R.string.campaign_custom_none : R.string.game_no_maps)));
		this.actions.removeAllViews();
		String[] labels = !this.allowManage ? new String[] { getString(this.campaigns ? R.string.campaign_import : R.string.game_import_map) } : this.state.managing
				? new String[] { getString(this.state.selection.all() ? R.string.library_clear_selection : R.string.map_library_select_all),
						getString(R.string.library_export), getString(R.string.map_library_delete),
						getString(R.string.map_library_done) }
				: new String[] { getString(this.campaigns ? R.string.campaign_import : R.string.game_import_map), getString(R.string.map_library_manage) };
		if (!this.campaigns && !this.state.managing) {
			labels = java.util.Arrays.copyOf(labels, labels.length + 1);
			labels[labels.length - 1] = getString(R.string.game_get_maps);
		}
		final float gap = 6;
		final float actionW = (this.width - ((labels.length - 1) * gap)) / labels.length;
		for (int i = 0; i < labels.length; i++) {
			final int at = i;
			final TextView button = control(labels[i], v -> action(at));
			button.setEnabled(!this.state.busy && (!this.state.managing || (i == 0 ? this.visibleCount > 0
					: i == 3 || !this.state.selected.isEmpty())));
			if (this.campaigns && !this.state.managing && i == 0) {
				button.setOnLongClickListener(v -> { showHint(v, getString(R.string.campaign_import_tip)); return true; });
			}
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
			else if (!this.campaigns && at == (this.allowManage ? 2 : 1)) {
				this.activity.mapsPage.open();
			}
			else {
				this.state.managing = true;
				updateControls();
			}
		}
		else if (at == 0) {
			this.state.selection.toggleAll();
			updateControls();
		}
		else if (at == 1) {
			this.activity.customContent.chooseExport(this.state.selected, this.campaigns);
		}
		else if (at == 2) {
			askDelete();
		}
		else {
			this.state.managing = false;
			this.state.selected.clear();
			updateControls();
		}
	}

	private void toggleSelection(final String path) {
		if (this.state.busy) { return; }
		if (!this.state.selected.remove(path)) { this.state.selected.add(path); }
		updateControls();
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
		field.setHint(hint());
		field.setContentDescription(hint());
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
		if (this.state.busy || this.state.selected.isEmpty()) { return; }
		this.state.busy = true;
		updateControls();
		final int generation = this.activity.generation;
		this.activity.catalog.previewRemoval(new ArrayList<>(this.state.selected), this.campaigns, plans -> {
			this.state.busy = false;
			if (this.activity.isDestroyed()) { return; }
			if (generation != this.activity.generation) { refreshCurrentPage(); return; }
			updateControls();
			if (plans == null) {
				this.activity.dialogs.showMessage(getString(R.string.map_library_manage), getString(R.string.library_preview_failed));
				return;
			}
			long bytes = 0;
			int available = 0;
			final StringBuilder names = new StringBuilder();
			for (int i = 0; i < plans.size(); i++) {
				final LibraryRemoval plan = plans.get(i);
				if (!plan.canDelete()) { continue; }
				available++;
				bytes += plan.bytes;
				if (available <= 3) {
					names.append('\n').append(MapSections.fileName(plan.path));
				}
			}
			if (available == 0) {
				this.activity.dialogs.showMessage(getString(R.string.map_library_manage), getString(R.string.library_cannot_delete));
				return;
			}
			if (available > 3) { names.append(" …"); }
			final String size = Formatter.formatShortFileSize(this.activity, bytes);
			final String warning = this.campaigns ? getString(R.string.campaign_library_warning)
					: getString(R.string.library_map_warning);
			if (available < plans.size()) { names.append('\n').append(getString(R.string.library_locked, plans.size() - available)); }
			this.activity.dialogs.showQuestion(getString(this.campaigns ? R.string.campaign_library_question
					: R.string.map_library_delete_question, available, size), warning + names,
					new CharSequence[] { getString(R.string.game_no), getString(R.string.map_library_delete) },
					new Runnable[] { null, () -> {
						if (!this.state.busy && generation == this.activity.generation) { delete(plans); }
					} }, null, 7, true);
		});
	}

	private boolean onPage() {
		return this.activity.shown == (this.campaigns ? LauncherActivity.PAGE_CUSTOM_CAMPAIGNS : LauncherActivity.PAGE_CUSTOM);
	}

	private void refreshCurrentPage() {
		if (!this.activity.isDestroyed() && onPage()) { this.activity.showPage(this.activity.shown); }
	}

	private void delete(final List<LibraryRemoval> plans) {
		this.state.busy = true;
		updateControls();
		new Thread(() -> {
			final Set<String> deleted = new HashSet<>();
			final Set<File> changed = new HashSet<>();
			for (final LibraryRemoval plan : plans) {
				if (plan.deleteFile()) {
					deleted.add(plan.path);
					if (!this.campaigns) { changed.add(plan.indexRoot()); }
				}
			}
			for (final File root : changed) {
				FolderDataSource.dropIndex(root);
				FolderDataSource.dropIndex(new File(root, "Maps"));
			}
			this.activity.runOnUiThread(() -> finish(plans.size(), deleted));
		}, "LibraryDelete").start();
	}

	private void finish(final int count, final Set<String> deleted) {
		this.state.busy = false;
		final SharedPreferences prefs = this.activity.preferences;
		final Set<String> saved = new HashSet<>(prefs.getStringSet(this.favoritesKey, Collections.emptySet()));
		final int files = deleted.size();
		final SharedPreferences.Editor edit = prefs.edit();
		final String current = prefs.getString(this.campaigns ? KEY_CUSTOM_CAMPAIGN : KEY_MAP, "");
		for (final String path : deleted) {
			saved.remove(key(path));
			if (this.scope.equals(this.state.scope) && MapLibrary.pathKey(path).equals(MapLibrary.pathKey(current))) {
				if (!this.campaigns) { edit.remove(KEY_MAP); }
				else {
					edit.remove(KEY_CUSTOM_CAMPAIGN);
					if (prefs.getInt(KEY_CAMPAIGN, -1) == CampaignCatalog.CUSTOM_CAMPAIGN) {
						edit.remove(KEY_CAMPAIGN).remove(KEY_MISSION);
					}
				}
			}
		}
		edit.putStringSet(this.favoritesKey, saved).apply();
		this.state.selected.removeAll(deleted);
		if (this.activity.isDestroyed()) { return; }
		this.activity.reloadContent();
		if (onPage()) {
			refreshCurrentPage();
			this.activity.dialogs.showMessage(getString(R.string.map_library_manage), this.campaigns
					? getString(R.string.campaign_library_deleted, files, count - files)
					: getString(R.string.library_map_deleted, files, count - files));
		}
	}

	private final class LibraryAdapter extends BaseAdapter {
		@Override public int getCount() { return lines.size(); }
		@Override public Object getItem(final int position) { return lines.get(position); }
		@Override public long getItemId(final int position) { return position; }
		@Override public int getViewTypeCount() { return 2; }
		@Override public int getItemViewType(final int position) { return path(lines.get(position)) != null ? 0 : 1; }
		@Override public boolean isEnabled(final int position) { return path(lines.get(position)) != null; }
		@Override public boolean areAllItemsEnabled() { return false; }

		@Override public View getView(final int position, final View recycled, final ViewGroup parent) {
			final T line = lines.get(position);
			final String path = path(line);
			if (path == null) {
				final View heading = headingRow(label(line), rowH);
				heading.setLayoutParams(new android.widget.AbsListView.LayoutParams(MATCH, px(rowH * 0.6f)));
				return heading;
			}
			final FrameLayout row = recycled instanceof FrameLayout ? (FrameLayout) recycled : new FrameLayout(activity);
			row.removeAllViews();
			row.setLayoutParams(new android.widget.AbsListView.LayoutParams(MATCH, px(rowH)));
			final float actionW = allowStars || state.managing ? rowH : 0;
			final View content = row(line, width - actionW, rowH);
			place(row, content, 0, 0, width - actionW, rowH);
			onTap(content, false, v -> {
				if (state.busy) { return; }
				if (state.managing) { toggleSelection(path); }
				else { open(line); }
			});
			if (allowManage) content.setOnLongClickListener(v -> {
				if (!state.busy) { state.managing = true; toggleSelection(path); }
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
							LauncherKit.glueText(label(line))));
			onTap(star, false, v -> {
				if (state.managing) { toggleSelection(path); return; }
				if (state.busy) { return; }
				if (!favorites.remove(key(path))) { favorites.add(key(path)); }
				activity.preferences.edit().putStringSet(favoritesKey, new HashSet<>(favorites)).apply();
				refresh();
			});
			if (actionW > 0) place(row, star, width - actionW, 0, actionW, rowH);
			markRow(row, state.managing ? state.selected.contains(path) : path.equals(chosen));
			return row;
		}
	}
}
