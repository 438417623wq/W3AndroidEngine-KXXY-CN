package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.etheller.warsmash.android.KxFeatures.Group;
import com.etheller.warsmash.android.KxFeatures.Item;
import com.etheller.warsmash.android.KxFeatures.Section;
import com.etheller.warsmash.android.hall.HallManager;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.lan.LanSessions;
import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.LauncherLanguage;

/** Inline expandable section. Use the same design units, typeface and checkbox artwork as OptionsPage. */
final class KxHub extends LauncherViews {
	private final Runnable manage;
	private boolean open;
	private Section selected = Section.INPUT;
	private Group detail;
	private FrameLayout root;
	private ScrollView scroll;
	private float w, h, unit, font, check;
	private KxFeatures model;

	KxHub(LauncherActivity activity, Runnable manage) {
		super(activity);
		this.manage = manage;
	}

	void attach(LinearLayout rows, ScrollView scroll, float viewport) {
		LauncherBoard board = activity.board;
		this.scroll = scroll;
		w = board.contentW - 2 * board.pageFrame;
		h = Math.max(viewport, board.rowH * 5.55f);
		unit = h / 6.5f;
		font = Math.min(board.body, unit * .32f);
		check = Math.min(board.control, unit * .51f);
		root = new FrameLayout(activity);
		rows.addView(root, new LinearLayout.LayoutParams(MATCH, px(h)));
		rebuild(open);
	}

	boolean back() {
		if (!open || root == null || !root.isAttachedToWindow()) return false;
		if (detail != null) detail = null;
		else open = false;
		rebuild(true);
		return true;
	}

	private TextView label(FrameLayout parent, String name, float size, int color, float x, float y, float width, float height) {
		TextView text = fitWidth(text(name, size, color), .73f);
		text.setGravity(Gravity.CENTER_VERTICAL);
		place(parent, text, x, y, width, height);
		return text;
	}

	private void toggle(FrameLayout parent, String title, boolean value, boolean allowed, float x, float y,
			float width, float height, Consumer<Boolean> action) {
		FrameLayout line = new FrameLayout(activity);
		place(parent, line, x, y, width, height);
		float gap = font * .45f;
		label(line, title, font * .92f, activity.art.text(), gap, 0, width - check - gap * 3, height);
		LauncherKit.CheckDrawable mark = new LauncherKit.CheckDrawable(activity.art);
		mark.setChecked(value);
		View box = new View(activity);
		box.setBackground(mark);
		place(line, box, width - check - gap, (height - check) / 2, check, check);
		line.setContentDescription(title + (value ? "，已勾选" : "，未勾选"));
		line.setEnabled(allowed);
		if (!allowed) line.setAlpha(.48f);
		else onTap(line, false, v -> action.accept(!value));
	}

	private void change(Section section, Item item, boolean value) {
		if (!value && (section == null || (section == Section.HALL && (item == null || item == Item.TUNNEL)))
				&& model.enabled(Item.TUNNEL) && HallManager.get(activity).state().active()) {
			Toast.makeText(activity, "请先退出联机大厅，再关闭大厅功能", Toast.LENGTH_SHORT).show();
			return;
		}
		boolean oldMods = model.enabled(Item.MODS);
		if (section == null) model.setMaster(value);
		else if (item == null) model.set(section, value);
		else if (!model.set(item, value)) {
			Toast.makeText(activity, "请先离开大厅和联机对局，再切换低延迟模式", Toast.LENGTH_SHORT).show();
			return;
		}
		if (oldMods != model.enabled(Item.MODS) || item == Item.ASI || item == Item.OVERRIDE) activity.reloadContent();
		if (section == null || section == Section.INPUT) {
			LanSessions.onControlSchemeChanged(new EngineSettings(activity).controlScheme(ControlScheme.TOUCH));
		}
		rebuild(false);
	}

	private String count(Section section, Group group) {
		if (!model.enabled(section)) return model.chosen(section) ? "已暂停" : "已关闭";
		if (group == Group.IMPORT || group == Group.RESUME) return "";
		int all = 0, enabled = 0;
		for (Item item : Item.values()) {
			if (item.group.section != section || (group != null && group != item.group)) continue;
			all++;
			if (model.enabled(item)) enabled++;
		}
		return enabled + " / " + all + (group == null ? " 项启用" : "");
	}

	private void rebuild(boolean align) {
		model = new KxFeatures(activity);
		root.removeAllViews();
		root.getLayoutParams().height = px(open ? h : unit);
		root.requestLayout();
		float gap = unit * .12f, power = Math.max(w * .19f, font * 7.1f);
		FrameLayout header = new FrameLayout(activity);
		GradientDrawable gold = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0xff52361f, 0xff241812 });
		gold.setCornerRadius(px(gap));
		gold.setStroke(Math.max(1, px(2)), ModernUiKit.BORDER_GOLD);
		header.setBackground(gold);
		place(root, header, 0, 0, w, unit);
		int n = 0, switchable = 0;
		for (Section s : Section.values()) {
			if (s == Section.BUG) continue;
			switchable++;
			if (model.chosen(s)) n++;
		}
		String caption = open ? "◆  自定义内容  ›  开心小元  ▾" : "◆  开心小元  ▸";
		TextView title = label(header, caption, font * 1.12f, ModernUiKit.TEXT_GOLD, gap * 2, 0, w * .48f - gap * 2, unit);
		int sections = Section.values().length;
		TextView summary = label(header, model.master() ? "已开启 " + n + " / " + switchable + " 个板块" : "已暂停 · 保留设置", font * .82f,
				ModernUiKit.TEXT_MUTED, w * .49f, 0, w * .49f - power, unit);
		summary.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
		onTap(title, false, v -> { open = !open; rebuild(true); });
		summary.setOnClickListener(v -> title.performClick());
		toggle(header, "总开关", model.master(), true, w - power, 0, power, unit, v -> change(null, null, v));
		if (align) {
			final FrameLayout owner = root;
			owner.post(() -> {
				if (root == owner && owner.isAttachedToWindow()) scroll.scrollTo(0, Math.max(0, owner.getTop() - (open ? 0 : px(unit * 2))));
			});
		}
		if (!open) return;
		float left = w * .285f, x = left + gap * 1.7f, right = w - x;
		float tabH = (h - unit) / sections - gap;
		for (Section s : Section.values()) {
			FrameLayout tab = new FrameLayout(activity);
			tab.setBackground(ModernUiKit.cardDrawable(px(gap), Math.max(1, px(2))));
			tab.setSelected(s == selected);
			place(root, tab, 0, unit + gap + s.ordinal() * (tabH + gap), left, tabH);
			if (s == Section.BUG) {
				label(tab, s.title, font, ModernUiKit.TEXT_PRIMARY, gap * 2, 0, left - 4 * gap, tabH);
			} else {
				label(tab, s.title, font, ModernUiKit.TEXT_PRIMARY, gap * 2, tabH * .09f, left - 4 * gap, tabH * .47f);
				label(tab, count(s, null), font * .78f, ModernUiKit.TEXT_MUTED, gap * 2, tabH * .53f, left - 4 * gap, tabH * .36f);
			}
			if (s == selected) {
				View bar = new View(activity);
				bar.setBackgroundColor(ModernUiKit.BORDER_GOLD_BRIGHT);
				place(tab, bar, gap * .45f, tabH * .22f, gap * .35f, tabH * .56f);
			}
			onTap(tab, false, v -> { selected = s; detail = null; rebuild(true); });
		}
		float top = unit + gap, head = unit * .83f;
		TextView sub = label(root, detail == null ? selected.title : "‹ 返回   " + detail.title, font, activity.art.gold(),
				x, top, right - power, head);
		if (detail != null) onTap(sub, false, v -> back());
		if (selected == Section.BUG) {
			for (Group group : Group.values()) {
				if (group.section != selected) continue;
				top += head;
				divider(x, top, right);
				label(root, group.title, font * .95f, activity.art.text(), x, top, right, head);
			}
			return;
		}
		toggle(root, "板块开关", model.chosen(selected), model.master(), w - power, top, power, head, v -> change(selected, null, v));
		top += head;
		if (detail == null) overview(x, top, right);
		else details(x, top, right);
	}

	private void divider(float x, float y, float width) {
		View line = new View(activity);
		line.setBackgroundColor(ModernUiKit.DIVIDER);
		place(root, line, x, y, width, 2);
	}

	private void overview(float x, float top, float width) {
		List<Group> groups = new ArrayList<>();
		for (Group group : Group.values()) if (group.section == selected) groups.add(group);
		float row = (h - top) / Math.max(3, groups.size());
		for (Group group : groups) {
			divider(x, top, width);
			FrameLayout line = new FrameLayout(activity);
			place(root, line, x, top, width, row);
			StringBuilder summary = new StringBuilder();
			if (group == Group.IMPORT) summary.append("导入 ZIP、选择文件夹");
			if (group == Group.RESUME) summary.append(model.resumeMode().title);
			for (Item item : Item.values()) if (item.group == group) {
				if (summary.length() > 0) summary.append("、");
				summary.append(item.title);
				if (summary.length() >= 16) break;
			}
			label(line, group.title, font * .95f, activity.art.gold(), 0, row * .05f, width * .76f, row * .5f);
			label(line, summary.toString(), font * .73f, ModernUiKit.TEXT_MUTED, 0, row * .51f, width * .78f, row * .4f);
			label(line, count(selected, group) + "   › ", font * .84f, activity.art.text(), width * .78f, 0, width * .22f, row)
					.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
			onTap(line, false, v -> { detail = group; rebuild(true); });
			top += row;
		}
	}

	private void details(float x, float top, float width) {
		List<Item> items = new ArrayList<>();
		for (Item item : Item.values()) if (item.group == detail) items.add(item);
		float row = (h - top - unit * (detail == Group.RPG_LAYOUT ? .91f : .63f)) / Math.max(3, (items.size() + 1) / 2);
		boolean on = model.enabled(selected);
		for (int i = 0; i < items.size(); i++) {
			Item item = items.get(i);
			float y = top + row * (i / 2);
			if (i % 2 == 0) divider(x, y, width);
			toggle(root, item.title, model.chosen(item), on && model.available(item), x + (i % 2) * width / 2, y,
					width / 2, row, v -> change(selected, item, v));
		}
		String hint = "关闭板块会保留勾选，重新开启即可恢复。";
		if (detail == Group.RPG_LAYOUT) {
			View launch = button("进入 RPG 布局编辑器", unit * .78f, font * .9f,
					v -> activity.startActivity(new android.content.Intent(activity, RpgEditorActivity.class)));
			boolean allowed = model.enabled(Item.RPG_EDITOR);
			launch.setEnabled(allowed);
			launch.setAlpha(allowed ? 1f : .45f);
			place(root, launch, x, h - unit * .83f, width, unit * .78f);
			return;
		}
		if (detail == Group.APPEARANCE) {
			String[] names = LauncherLanguage.names();
			int current = LauncherLanguage.index(LauncherLanguage.current());
			View language = button("启动器语言 · " + names[current] + "  ▾", row * .86f, font * .9f,
					v -> activity.dialogs.showChoices(v, names, current, font, null, null,
							i -> activity.optionsPage.chooseLauncherLanguage(LauncherLanguage.codes()[i])));
			language.setEnabled(on);
			place(root, language, x, top + row, width, row * .86f);
			hint = "外观返回首页后生效。启动器语言不影响游戏语言。";
		}
		if (detail == Group.RESUME) {
			KxResume current = model.resumeMode();
			for (KxResume mode : KxResume.values()) {
				float y = top + mode.ordinal() * row;
				divider(x, y, width);
				FrameLayout line = new FrameLayout(activity);
				place(root, line, x, y, width, row);
				label(line, mode.title, font, activity.art.gold(), 0, 0, width * .68f, row * .55f);
				label(line, mode.description, font * .75f, ModernUiKit.TEXT_MUTED, 0, row * .5f, width, row * .45f);
				if (mode == current) label(line, "已选用", font * .8f, activity.art.gold(), width * .75f, 0,
						width * .25f, row * .55f).setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
				if (on) onTap(line, false, v -> { model.setResumeMode(mode); rebuild(false); });
				else line.setAlpha(.48f);
			}
			hint = "下次进入对局生效。系统内存不足时仍会释放纹理。";
		}
		if (detail == Group.MAP_TEST) hint = "仅限带 loadfile 和 dialogauto 的地图直启，普通对局仍由玩家选择。";
		if (detail == Group.IMPORT) {
			View zip = button(getString(R.string.kx_import_zip), row * .86f, font * .9f, v -> activity.openGameData(true));
			View folder = button(getString(R.string.launcher_other_source), row * .86f, font * .9f, v -> activity.openGameData());
			zip.setEnabled(on);
			folder.setEnabled(on);
			place(root, zip, x, top + row, width * .48f, row * .86f);
			place(root, folder, x + width * .51f, top + row, width * .48f, row * .86f);
			hint = getString(R.string.data_folder_import_file_tip);
		}
		if (selected == Section.INPUT) hint = "对局设置下次进入游戏生效，停用当前方案将使用原生触控。";
		if (detail == Group.COMPAT) hint = "地图启动或技能异常时可尝试开启兼容，下次载入地图生效。";
		if (detail == Group.MODS) {
			float y = top + row * 2;
			int total = 0, active = 0;
			for (com.etheller.warsmash.launcher.CustomMods.ModEntry entry : activity.customContent.listMods()) {
				total++;
				if (entry.enabled) active++;
			}
			boolean allowed = model.enabled(Item.MANAGER);
			View add = button("导入资源包", row * .86f, font * .9f, v -> activity.customContent.chooseMod());
			View list = button(getString(R.string.options_mods_manage, active, total), row * .86f, font * .9f, v -> manage.run());
			add.setEnabled(allowed);
			list.setEnabled(allowed);
			place(root, add, x, y, width * .48f, row * .86f);
			place(root, list, x + width * .51f, y, width * .48f, row * .86f);
			hint = model.enabled(Item.MODS) ? "下次载入地图时按优先级加载已勾选的资源包。" : "已停止加载，保留资源包、勾选及顺序。";
		}
		if (!on) hint = "已暂停，开启总开关和板块开关后即可调整。";
		label(root, hint, font * .76f, ModernUiKit.TEXT_MUTED, x, h - unit * .62f, width, unit * .62f);
	}
}
