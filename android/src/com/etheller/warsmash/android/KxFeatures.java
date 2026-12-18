package com.etheller.warsmash.android;

import android.content.Context;
import android.content.SharedPreferences;
import com.etheller.warsmash.android.hall.HallManager;
import com.etheller.warsmash.datasources.GameLanguage;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.PenButton;
import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.LauncherKeys;
import com.etheller.warsmash.launcher.LauncherLanguage;
import com.etheller.warsmash.launcher.ScenePlacement;
import com.etheller.warsmash.launcher.KxRuntime;

/** Parent switches mask saved choices without overwriting the individual settings. */
public final class KxFeatures {
	enum Section {
		INPUT("悬浮球与按键"),
		LIBRARY("地图与战役"),
		CONTENT("兼容与模组"),
		HALL("联机大厅"),
		LAUNCHER("启动器与测试"),
		BUG("Bug");
		final String title;
		Section(String title) { this.title = title; }
	}
	enum Group {
		SCHEME(Section.INPUT, "悬浮球与操作方案"),
		KEYS(Section.INPUT, "按键与布局"),
		RPG_LAYOUT(Section.INPUT, "RPG 布局与编辑"),
		CAMERA(Section.INPUT, "镜头与轮盘"),
		BATTLE(Section.INPUT, "战斗与交互"),
		HUD(Section.INPUT, "显示与反馈"),
		MAPS(Section.LIBRARY, "自定义地图库"),
		CAMPAIGNS(Section.LIBRARY, "自定义战役库"),
		TEXT(Section.LIBRARY, "剧情与文字"),
		COMPAT(Section.CONTENT, "地图兼容"),
		MODS(Section.CONTENT, "外置资源包"),
		ROOM(Section.HALL, "大厅与房间"),
		NETWORK(Section.HALL, "连接与测速"),
		DOT(Section.HALL, "大厅悬浮球"),
		APPEARANCE(Section.LAUNCHER, "启动器外观与语言"),
		RESUME(Section.LAUNCHER, "后台恢复"),
		IMPORT(Section.LAUNCHER, "游戏数据导入"),
		MAP_TEST(Section.LAUNCHER, "地图测试"),
		UNIT_MODEL_REPLACEMENT(Section.BUG, "单位变身和建筑升级后模型消失"),
		OPENING_FRAME(Section.BUG, "开局短暂只显示建筑地基和黑影"),
		LOADING_PREVIEW(Section.BUG, "加载界面地图预览空白"),
		CAMPAIGN_RETURN(Section.BUG, "大量自定义战役返回主菜单卡顿闪退"),
		CUSTOM_MAP_LOADING(Section.BUG, "大量自定义游戏地图加载卡顿及闪退");
		final Section section;
		final String title;
		Group(Section section, String title) { this.section = section; this.title = title; }
	}
	enum Item {
		BALL(Group.SCHEME, "显示操作悬浮球"),
		TUCK(Group.SCHEME, "自动贴边"),
		RTS(Group.SCHEME, "RTS触控"),
		RPG(Group.SCHEME, "RPG专用"),
		LOL(Group.SCHEME, "LOL模式"),
		AUTO(Group.SCHEME, "智能左右键"),
		KEYS(Group.KEYS, "虚拟按键层"),
		GROUP_KEYS(Group.KEYS, "编队快捷键"),
		EDITOR(Group.KEYS, "按键编辑器"),
		RPG_EDITOR(Group.RPG_LAYOUT, "RPG 新版布局编辑器"),
		RPG_SINGLE(Group.RPG_LAYOUT, "单个按键独立编辑"),
		RPG_SIZE(Group.RPG_LAYOUT, "独立缩放与透明度"),
		RPG_LOCK(Group.RPG_LAYOUT, "按键锁定与隐藏"),
		RPG_LAYERS(Group.RPG_LAYOUT, "图层管理"),
		RPG_HISTORY(Group.RPG_LAYOUT, "撤销与重做"),
		RPG_PREVIEW(Group.RPG_LAYOUT, "实战布局预览"),
		RPG_ICONS(Group.RPG_LAYOUT, "新版三个攻击图标"),
		LOL_EDITOR(Group.KEYS, "LOL八键布局编辑"),
		TRANSFER(Group.KEYS, "方案导入导出"),
		PEN(Group.KEYS, "手写笔右键"),
		ZOOM(Group.CAMERA, "自定义视野缩放"),
		PAN(Group.CAMERA, "自定义滑屏速度"),
		FOLLOW(Group.CAMERA, "开局锁定跟随", RtsOverlaySettings.KEY_RPG_DEFAULT_CAM_LOCK, true),
		INVERT(Group.CAMERA, "反转镜头拖动"),
		STICK(Group.CAMERA, "自定义轮盘大小"),
		DEADZONE(Group.CAMERA, "自定义轮盘死区"),
		PRECISE(Group.BATTLE, "精准锁敌", RtsOverlaySettings.KEY_RPG_PRECISE_ATTACK, true),
		HOLD(Group.BATTLE, "长按连续普攻"),
		CAST(Group.BATTLE, "快捷施法", RtsOverlaySettings.KEY_RPG_QUICK_CAST, true),
		SOUND(Group.BATTLE, "空挥音效"),
		LOOT(Group.BATTLE, "附近拾取"),
		SHOP(Group.BATTLE, "附近商店面板"),
		ATTACK(Group.BATTLE, "自动普攻", RtsOverlaySettings.KEY_RPG_AUTO_ATTACK, true),
		CHASE(Group.BATTLE, "自动追击", RtsOverlaySettings.KEY_RPG_AUTO_CHASE, true),
		BARS(Group.HUD, "自定义血条"),
		DAMAGE(Group.HUD, "伤害飘字"),
		STATS(Group.HUD, "紧凑属性栏", RtsOverlaySettings.KEY_RPG_COMPACT_STATS, false),
		RANGE(Group.HUD, "范围指示圈", RtsOverlaySettings.KEY_RPG_RANGE_INDICATORS, true),
		BUZZ(Group.HUD, "按键震动"),
		HAPTIC(Group.HUD, "悬浮球震动"),
		MAP_SEARCH(Group.MAPS, "地图搜索"),
		MAP_STAR(Group.MAPS, "地图收藏"),
		MAP_MANAGE(Group.MAPS, "批量管理地图"),
		CAM_SEARCH(Group.CAMPAIGNS, "战役搜索"),
		CAM_STAR(Group.CAMPAIGNS, "战役收藏"),
		CAM_MANAGE(Group.CAMPAIGNS, "批量管理战役"),
		COLOR_WRAP(Group.TEXT, "混色中文连续换行"),
		EXACT_WRAP(Group.TEXT, "容纳刚好满行的文字"),
		COMPAT(Group.COMPAT, "地图兼容(Compat)", LauncherKeys.KEY_MAP_COMPAT, false),
		ICONS(Group.COMPAT, "导入图标兼容"),
		MODS(Group.MODS, "加载外置资源包", LauncherKeys.KEY_EXTERNAL_MODS, false),
		MANAGER(Group.MODS, "导入与管理资源包"),
		OVERRIDE(Group.MODS, "允许覆写地图资源"),
		ASI(Group.MODS, "ASI资源包支持"),
		TUNNEL(Group.ROOM, "虚拟局域网"),
		INVITE(Group.ROOM, "复制与分享房间码"),
		BENCHMARK(Group.NETWORK, "节点测速"),
		LATENCY(Group.NETWORK, "低延迟模式"),
		QUALITY(Group.NETWORK, "连接质量显示"),
		HALL_BALL(Group.DOT, "显示大厅悬浮球"),
		STATUS(Group.DOT, "显示房间状态"),
		GOLD_THEME(Group.APPEARANCE, "深色鎏金主题"),
		FULL_SCENE(Group.APPEARANCE, "全屏背景"),
		DIALOG_AUTO(Group.MAP_TEST, "允许自动应答参数");
		final Group group;
		final String title, key;
		final boolean initial;
		Item(Group group, String title) { this(group, title, null, true); }
		Item(Group group, String title, String key, boolean initial) {
			this.group = group;
			this.title = title;
			this.key = key == null ? "kx.item." + name() : key;
			this.initial = initial;
		}
		boolean overlay() { return group.section == Section.INPUT && !key.startsWith("kx."); }
	}

	private static final String MASTER = "kx.enabled";
	private static final String RESUME_MODE = "kx.resumeMode";
	private final Context context;
	private final SharedPreferences prefs, overlay;
	private EngineSettings engine;

	KxFeatures(Context context) {
		this.context = context;
		prefs = context.getSharedPreferences(LauncherKeys.PREFERENCES, Context.MODE_PRIVATE);
		overlay = context.getSharedPreferences(RtsOverlaySettings.NAME, Context.MODE_PRIVATE);
	}
	KxFeatures(SharedPreferences prefs, SharedPreferences overlay) {
		this.context = null;
		this.prefs = prefs;
		this.overlay = overlay;
	}
	private EngineSettings engine() {
		if (engine == null) engine = new EngineSettings(context);
		return engine;
	}
	boolean master() { return prefs.getBoolean(MASTER, true); }
	boolean chosen(Section section) { return prefs.getBoolean("kx.section." + section.name(), section != Section.CONTENT); }
	String launcherLanguage() {
		String code = GameLanguage.canonical(prefs.getString(LauncherLanguage.KEY, null));
		return LauncherLanguage.index(code) >= 0 ? code : "zhCN";
	}
	KxResume resumeMode() {
		if (!enabled(Section.LAUNCHER)) return KxResume.UPSTREAM;
		String saved = prefs.getString(RESUME_MODE, null);
		for (KxResume mode : KxResume.values()) if (mode.name().equals(saved)) return mode;
		return KxResume.SMART;
	}
	void setResumeMode(KxResume mode) { prefs.edit().putString(RESUME_MODE, mode.name()).apply(); }
	boolean enabled(Section section) { return master() && chosen(section); }
	boolean enabled(Item item) { return enabled(item.group.section) && available(item) && chosen(item); }
	boolean chosen(Item item) {
		switch (item) {
		case LATENCY: return HallManager.get(context).isLowLatency();
		case INVERT: return engine().flag("invertScreenDrag", false);
		case BUZZ: return engine().flag("mobileHaptics", true);
		case PEN: return engine().penButton() == PenButton.RIGHT_CLICK;
		default: return (item.overlay() ? overlay : prefs).getBoolean(item.key, item.initial);
		}
	}
	boolean available(Item item) {
		switch (item) {
		case TUCK: case HAPTIC: return chosen(Item.BALL);
		case GROUP_KEYS: return chosen(Item.KEYS) && chosen(Item.RTS);
		case LOL_EDITOR: return chosen(Item.LOL);
		case RPG_ICONS: return chosen(Item.RPG);
		case RPG_EDITOR: return chosen(Item.RPG) && chosen(Item.EDITOR);
		case RPG_SINGLE: case RPG_SIZE: case RPG_LOCK: case RPG_LAYERS: case RPG_HISTORY: case RPG_PREVIEW:
			return enabled(Item.RPG_EDITOR);
		case STATS: case CAST: return chosen(Item.RPG);
		case FOLLOW: case STICK: case DEADZONE: case RANGE: case INVERT: case BUZZ:
			return chosen(Item.RPG) || chosen(Item.LOL);
		case ASI: case OVERRIDE: return chosen(Item.MODS);
		case STATUS: return chosen(Item.TUNNEL) && chosen(Item.HALL_BALL);
		default:
			if (item.group == Group.BATTLE) return chosen(Item.RPG) || chosen(Item.LOL);
			return item.group.section != Section.HALL || item == Item.TUNNEL || chosen(Item.TUNNEL);
		}
	}
	void setMaster(boolean value) { prefs.edit().putBoolean(MASTER, value).apply(); }
	void set(Section section, boolean value) { prefs.edit().putBoolean("kx.section." + section.name(), value).apply(); }
	boolean set(Item item, boolean value) {
		switch (item) {
		case LATENCY: return HallManager.get(context).setLowLatency(value);
		case INVERT: engine().setFlag("invertScreenDrag", value); break;
		case BUZZ: engine().setFlag("mobileHaptics", value); break;
		case PEN:
			if (value) prefs.edit().putString("kx.oldPen", engine().penButton().iniValue).apply();
			engine().setPenButton(value ? PenButton.RIGHT_CLICK : PenButton.parse(prefs.getString("kx.oldPen", "Shift"), PenButton.SHIFT));
			break;
		default: (item.overlay() ? overlay : prefs).edit().putBoolean(item.key, value).apply();
		}
		return true;
	}
	ScenePlacement placement(final String scene, final LauncherBoard board, final float aspect) {
		return enabled(Item.FULL_SCENE) ? ScenePlacement.fullBoard(scene, board, aspect) : ScenePlacement.onBoard(scene, board, aspect);
	}

	/** Only explicit test launches supply an answer. The Android process can host the next game too. */
	void configureMapTest(final boolean fromLauncher, final String file,
			final String answer) {
		if (!fromLauncher && enabled(Item.DIALOG_AUTO) && file != null && !file.trim().isEmpty()
				&& answer != null && !answer.trim().isEmpty()) {
			System.setProperty("warsmash.dialogAuto", answer.trim());
		}
		else {
			System.clearProperty("warsmash.dialogAuto");
		}
	}

	void installRuntime() {
		java.util.EnumSet<KxRuntime> features = java.util.EnumSet.noneOf(KxRuntime.class);
		for (KxRuntime feature : KxRuntime.values()) {
			if (enabled(Item.valueOf(feature.name()))) features.add(feature);
		}
		KxRuntime.install(features);
	}

	boolean permits(ControlScheme scheme) {
		switch (scheme) {
		case RTS: return enabled(Item.RTS);
		case RPG: return enabled(Item.RPG);
		case CUSTOM: return enabled(Item.LOL);
		case AUTO_LR: return enabled(Item.AUTO);
		default: return true;
		}
	}
	ControlScheme resolve(ControlScheme scheme) { return permits(scheme) ? scheme : ControlScheme.TOUCH; }
	boolean[] choices() {
		boolean[] result = new boolean[ControlScheme.values().length];
		for (ControlScheme scheme : ControlScheme.values()) result[scheme.ordinal()] = permits(scheme);
		return result;
	}
	public static boolean hall(Context c) { return new KxFeatures(c).enabled(Item.TUNNEL); }
	public static boolean quality(Context c) { return new KxFeatures(c).enabled(Item.QUALITY); }
	public static boolean status(Context c) { return new KxFeatures(c).enabled(Item.STATUS); }
}
