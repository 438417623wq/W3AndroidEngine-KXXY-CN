package com.etheller.warsmash.android;

import static com.etheller.warsmash.launcher.LauncherKeys.KEY_ANIMATED;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_MUSIC;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_SKIN;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_UNLOCK_ASKED;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_UPDATE_CHECK;
import static com.etheller.warsmash.launcher.LauncherKeys.KEY_UPDATE_SKIPPED;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.etheller.warsmash.datasources.GameLanguage;
import com.etheller.warsmash.datasources.GraphicsSet;
import com.etheller.warsmash.datasources.GraphicsSettings;
import com.etheller.warsmash.input.touch.CapturedMouse;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.PenButton;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchHudEditor;
import com.etheller.warsmash.input.touch.TouchHudLayout.Element;
import com.etheller.warsmash.input.touch.TouchHudGeometry;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.input.touch.TouchLayout;
import com.etheller.warsmash.launcher.ControlTips;
import com.etheller.warsmash.launcher.CustomMods;
import com.etheller.warsmash.launcher.DataFolderCheck;
import com.etheller.warsmash.launcher.DataManifest;
import com.etheller.warsmash.launcher.GameCatalog;
import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.LauncherLanguage;
import com.etheller.warsmash.launcher.LauncherOptions;
import com.etheller.warsmash.launcher.ProblemReport;
import com.etheller.warsmash.launcher.SkinArt;

/** The launcher's own Options: its tabs of settings, most of them the engine's. */
final class OptionsPage extends LauncherViews {
	static final int TAB_GRAPHICS = 0;
	private static final int TAB_SOUND = 1;
	private static final int TAB_GAMEPLAY = 2;
	private static final int TAB_TOUCH = 3;
	static final int TAB_GAME_DATA = 4;
	private static final int TAB_ABOUT = 5;
	private static final int TAB_DEBUGGING = 6;


	int optionsTab = TAB_GRAPHICS;
	/** The campaigns the Debugging tab lists, handed over by the read that asked for the page to be shown again. */
	private List<GameCatalog.UnlockEntry> unlockEntries;
	private boolean makingReport;
	final HotkeyEditorPage hotkeys;

	private final AtomicBoolean readabilityWalking = new AtomicBoolean();
	private volatile TextView readabilityRow;
	private volatile File readabilityFolder;
	private volatile String readabilityFiles;

	OptionsPage(final LauncherActivity activity) {
		super(activity);
		this.hotkeys = new HotkeyEditorPage(activity, this);
	}

	void showOptions(final int tab) {
		this.optionsTab = tab;
		final LauncherBoard b = this.activity.board;
		final FrameLayout view = this.activity.homePage.shell(LauncherActivity.RAIL_OPTIONS);
		// Without a Back button the page reaches the bottom of the screen.
		final float fullH = b.contentH + b.fullExtra();
		final FrameLayout content = content(view, b.fullExtra());
		final float top = addTabs(content, new int[] { R.string.options_graphics, R.string.options_sound,
			R.string.options_gameplay, R.string.options_controls, R.string.options_game_data, R.string.options_about,
			R.string.options_debugging },
				tab, this::showOptions);
		final FrameLayout panel = framed(content, 0, top, b.contentW, fullH - top);
		final ScrollView scroll = new ScrollView(this.activity);
		scroll.setVerticalScrollBarEnabled(true);
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
		final LinearLayout rows = new LinearLayout(this.activity);
		rows.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(rows, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		place(panel, scroll, b.pageFrame, b.pageFrame, b.contentW - (2 * b.pageFrame),
				fullH - top - (2 * b.pageFrame));
		final EngineSettings engine = new EngineSettings(this.activity);
		switch (tab) {
		case TAB_SOUND:
			soundRows(rows, engine);
			break;
		case TAB_GAMEPLAY:
			gameplayRows(rows, engine);
			break;
		case TAB_TOUCH:
			touchRows(rows, engine);
			break;
		case TAB_GAME_DATA:
			gameDataRows(rows);
			break;
		case TAB_ABOUT:
			aboutRows(rows);
			break;
		case TAB_DEBUGGING:
			debuggingRows(rows);
			break;
		default:
			graphicsRows(rows, engine);
			break;
		}
		if (b.tablet) {
			// The tablet's panel is as high as its rows, as the design draws it; a longer tab scrolls.
			int rowsH = 0;
			for (int i = 0; i < rows.getChildCount(); i++) {
				final int h = rows.getChildAt(i).getLayoutParams().height;
				rowsH = (h < 0) || (rowsH < 0) ? -1 : rowsH + h;
			}
			if (rowsH >= 0) {
				final int panelH = Math.min(px(fullH - top), rowsH + px(2 * b.pageFrame));
				panel.getLayoutParams().height = panelH;
				scroll.getLayoutParams().height = panelH - px(2 * b.pageFrame);
			}
		}
		this.activity.setPage(view, LauncherActivity.PAGE_OPTIONS);
	}

	private void graphicsRows(final LinearLayout rows, final EngineSettings engine) {
		final boolean reforgedHere = SkinCache.hasReforged(this.activity);
		radioRow(rows, R.string.options_interface,
				new String[] { getString(R.string.launcher_classic),
					getString(reforgedHere ? R.string.launcher_reforged : R.string.options_reforged_locked) },
				new boolean[] { true, reforgedHere }, this.activity.cache.reforged() ? 1 : 0,
				choice -> chooseSkin(choice == 1), getString(R.string.options_reforged_locked_note));
		final GraphicsSet[] sets = GraphicsSet.values();
		final String[] setNames = new String[sets.length];
		final boolean[] setsHere = new boolean[sets.length];
		for (int i = 0; i < sets.length; i++) {
			setsHere[i] = SkinCache.hasGraphics(this.activity, sets[i]);
			setNames[i] = getString(stringId(LauncherOptions.GRAPHICS_SETS[i][setsHere[i] ? 0 : 1]));
		}
		// The game falls back to Classic when the data lacks the chosen package, and so does the row.
		final int setChoice = GraphicsSet.fromIniName(engine.graphics(GraphicsSettings.KEY_SET, "")).ordinal();
		radioRow(rows, R.string.options_ingame_graphics, setNames, setsHere, setsHere[setChoice] ? setChoice : 0,
				choice -> {
					engine.setGraphics(GraphicsSettings.KEY_SET, sets[choice].getIniName());
					if (engine.number("unitShadowMode", -1) < 0) {
						// The shadows row shows what the graphics set decides until the player chooses a mode.
						showOptions(TAB_GRAPHICS);
					}
				}, getString(R.string.options_graphics_locked_note), appliesTip(LauncherOptions.Applies.NEXT_GAME));
		final String[] sizeNames = new String[LauncherOptions.TEXTURE_SIZES.length];
		for (int i = 0; i < sizeNames.length; i++) {
			sizeNames[i] = getString(stringId(LauncherOptions.TEXTURE_SIZES[i]));
		}
		int textureSize;
		try {
			textureSize = Integer.parseInt(engine.graphics(GraphicsSettings.KEY_TEXTURE_SIZE, ""));
		}
		catch (final NumberFormatException e) {
			textureSize = AndroidLauncher.defaultTextureSize(this.activity);
		}
		// Sizes the device's memory cannot hold are greyed out; one already stored is lowered while playing, and says so.
		final int cap = GraphicsSettings.textureCap(AndroidLauncher.totalMemoryMb(this.activity), GraphicsSettings
				.compressionWanted(engine.graphics(GraphicsSettings.KEY_TEXTURE_COMPRESSION, ""), true));
		final boolean[] sizesHere = new boolean[sizeNames.length];
		for (int i = 0; i < sizesHere.length; i++) {
			sizesHere[i] = GraphicsSettings.limitToCap(GraphicsSettings.TEXTURE_SIZES[i], cap) == GraphicsSettings.TEXTURE_SIZES[i];
		}
		// What the game will use is the one shown as chosen, so a stored size above the cap does not leave the row unmarked.
		radioRow(rows, R.string.options_texture_size, sizeNames, cap > 0 ? sizesHere : null,
				LauncherOptions.textureSizeChoice(GraphicsSettings.limitToCap(textureSize, cap)),
				choice -> engine.setGraphics(GraphicsSettings.KEY_TEXTURE_SIZE,
						Integer.toString(GraphicsSettings.TEXTURE_SIZES[choice])),
				getString(R.string.options_texture_capped, cap),
				(cap > 0) && (GraphicsSettings.limitToCap(textureSize, cap) != textureSize)
						? getString(R.string.options_texture_limited,
								textureSize == 0 ? getString(R.string.options_texture_full)
										: Integer.toString(textureSize),
								cap) + "\n" + appliesTip(LauncherOptions.Applies.NEXT_GAME)
						: appliesTip(LauncherOptions.Applies.NEXT_GAME));
		final String[] scaleNames = new String[LauncherOptions.RENDER_SCALES.length];
		for (int i = 0; i < scaleNames.length; i++) {
			scaleNames[i] = getString(stringId(LauncherOptions.RENDER_SCALES[i]));
		}
		int scalePercent;
		try {
			scalePercent = Integer
					.parseInt(engine.graphics(GraphicsSettings.KEY_RENDER_SCALE, "100").replace("%", "").trim());
		}
		catch (final NumberFormatException e) {
			scalePercent = 100;
		}
		radioRow(rows, R.string.options_render_scale, scaleNames, null,
				GraphicsSettings.renderScaleChoice(scalePercent),
				choice -> engine.setGraphics(GraphicsSettings.KEY_RENDER_SCALE,
						Integer.toString(GraphicsSettings.RENDER_SCALES[choice])),
				null, appliesTip(LauncherOptions.Applies.LIVE));
		// Android always syncs to the screen, so the way to spare the device is to draw fewer frames.
		final String[] capNames = new String[LauncherOptions.FRAME_CAP_NAMES.length];
		for (int i = 0; i < capNames.length; i++) {
			capNames[i] = getString(stringId(LauncherOptions.FRAME_CAP_NAMES[i]));
		}
		radioRow(rows, R.string.options_frame_cap, capNames, null,
				LauncherOptions.frameCapChoice(engine.number(LauncherOptions.KEY_FRAME_CAP, 0)),
				choice -> engine.setNumber(LauncherOptions.KEY_FRAME_CAP, LauncherOptions.FRAME_CAPS[choice]), null,
				appliesTip(LauncherOptions.Applies.LIVE));
		checkRow(rows, R.string.options_animated, this.activity.preferences.getBoolean(KEY_ANIMATED, true),
				on -> this.activity.preferences.edit().putBoolean(KEY_ANIMATED, on).apply());
		engineRows(rows, engine, LauncherOptions.GRAPHICS);
	}

	/** Rows of engine settings as the shared table lists them. */
	private void engineRows(final LinearLayout rows, final EngineSettings engine,
			final List<LauncherOptions.Row> table) {
		for (final LauncherOptions.Row row : table) {
			final int label = stringId(row.label);
			final String tip = appliesTip(row.applies());
			switch (row.kind) {
			case CHECK:
				askedCheckRow(rows, getString(label), row.value(engine) != 0, on -> {
					row.set(engine, on ? 1 : 0);
					return true;
				}, tip);
				break;
			case RADIO: {
				final String[] choices = new String[row.choices.size()];
				for (int i = 0; i < choices.length; i++) {
					choices[i] = getString(stringId(row.choices.get(i)));
				}
				radioRow(rows, label, choices, null, row.value(engine), choice -> row.set(engine, choice), null, tip);
				break;
			}
			default:
				sliderRow(rows, label, row.value(engine), getString(stringId(row.choices.get(0))),
						getString(stringId(row.choices.get(1))), (value, done) -> {
							if (done) {
								row.set(engine, value);
							}
						}, null, tip);
				break;
			}
		}
	}

	/** The tip of a row's mark that says when its setting takes effect, null for a row that has no mark. */
	private String appliesTip(final LauncherOptions.Applies applies) {
		return applies.tip == null ? null : getString(stringId(applies.tip));
	}

	int stringId(final String name) {
		return this.activity.getResources().getIdentifier(name, "string", this.activity.getPackageName());
	}

	/** The engine's sound settings; their defaults are the engine's (music at 40, as Warcraft III has it). */
	private void soundRows(final LinearLayout rows, final EngineSettings engine) {
		engineRows(rows, engine, LauncherOptions.SOUND);
		checkRow(rows, R.string.options_menu_music, this.activity.preferences.getBoolean(KEY_MUSIC, true), on -> {
			this.activity.preferences.edit().putBoolean(KEY_MUSIC, on).apply();
			this.activity.updateMusic();
		});
	}

	private void gameplayRows(final LinearLayout rows, final EngineSettings engine) {
		engineRows(rows, engine, LauncherOptions.GAMEPLAY);
		infoRow(rows, R.string.options_profile, this.activity.profiles.current(), false);
		final View profileRow = rows.getChildAt(rows.getChildCount() - 1);
		onTap(profileRow, false, v -> this.activity.profilePage.showProfile());
		profileRow.setContentDescription(getString(R.string.options_profile));
	}

	/** The [Touch] keys of warsmash.ini with the engine's defaults and a sensible range around them. */
	private void touchRows(final LinearLayout rows, final EngineSettings engine) {
		final boolean mouseScheme = engine.controlScheme(ControlScheme.TOUCH) == ControlScheme.MOUSE_KEYBOARD;
		final String[] schemeTips = new String[ControlScheme.values().length];
		for (final ControlScheme scheme : ControlScheme.values()) {
			schemeTips[scheme.ordinal()] = ControlTips.tip(scheme, engine.touchLayout(), this::stringNamed);
		}
		radioRow(rows, R.string.options_control_scheme,
				new String[] { getString(R.string.options_scheme_mouse), getString(R.string.options_scheme_touch),
						getString(R.string.options_scheme_rts), getString(R.string.options_scheme_moba),
						getString(R.string.options_scheme_rpg), getString(R.string.options_scheme_auto_lr) },
				null, engine.controlScheme(ControlScheme.TOUCH).ordinal(),
				choice -> {
					engine.setControlScheme(ControlScheme.values()[choice]);
					// The in-game ball remembers its own choice; it must agree with the options or it would win.
					new RtsOverlaySettings(this.activity).setScheme(ControlScheme.values()[choice]);
					final TouchInputRouter router = TouchInputRouter.installedRouter();
					if (router != null) {
						router.setScheme(ControlScheme.values()[choice]);
					}
					com.etheller.warsmash.lan.LanSessions.onControlSchemeChanged(ControlScheme.values()[choice]);
					// The hotkey editor below the rows belongs to the keyboard and mouse scheme only.
					showOptions(TAB_TOUCH);
				}, null, null, schemeTips);
		holdTip(rows, R.string.options_control_scheme, getString(R.string.options_control_scheme_tip));
		if (engine.controlScheme(ControlScheme.TOUCH) == ControlScheme.MOBA) {
			final String[] priorities = { getString(R.string.options_moba_closest),
					getString(R.string.options_moba_health_percent), getString(R.string.options_moba_health) };
			radioRow(rows, R.string.options_moba_target, priorities, null,
					Math.max(0, Math.min(2, engine.number("targetPriority", 0))),
					choice -> engine.setNumber("targetPriority", choice));
			radioRow(rows, R.string.options_moba_creep, priorities, null,
					Math.max(0, Math.min(2, engine.number("creepPriority", 0))),
					choice -> engine.setNumber("creepPriority", choice));
			checkRow(rows, R.string.options_moba_haptics, engine.flag("mobileHaptics", true),
					on -> engine.setFlag("mobileHaptics", on));
			checkRow(rows, R.string.options_moba_invert, engine.flag("invertScreenDrag", false),
					on -> engine.setFlag("invertScreenDrag", on));
		}
		if (engine.controlScheme(ControlScheme.TOUCH) == ControlScheme.RPG) {
			final RtsOverlayState rpgState = RtsOverlayState.get();
			final RtsOverlaySettings overlaySettings = new RtsOverlaySettings(this.activity);
			overlaySettings.loadInto(rpgState);
			checkRow(rows, R.string.options_rpg_quick_cast, rpgState.rpgQuickCast(), on -> {
				rpgState.setRpgQuickCast(on);
				overlaySettings.saveFrom(rpgState);
			});
			checkRow(rows, R.string.options_rpg_compact_stats, rpgState.rpgCompactStats(), on -> {
				rpgState.setRpgCompactStats(on);
				overlaySettings.saveFrom(rpgState);
			});
			checkRow(rows, R.string.options_moba_haptics, engine.flag("mobileHaptics", true),
					on -> engine.setFlag("mobileHaptics", on));
			checkRow(rows, R.string.options_moba_invert, engine.flag("invertScreenDrag", false),
					on -> engine.setFlag("invertScreenDrag", on));
		}
		if (mouseScheme) {
			final String[] steps = new String[CapturedMouse.SENSITIVITY_STEPS];
			for (int i = 0; i < steps.length; i++) {
				steps[i] = Integer.toString(i + 1);
			}
			radioRow(rows, R.string.options_mouse_sensitivity, steps, null,
					CapturedMouse.parseSensitivityStep(engine.touch("MouseSensitivity", "")) - 1, choice -> {
						engine.setTouch("MouseSensitivity", Integer.toString(choice + 1));
						CapturedMouse.setSensitivityStep(choice + 1);
					});
			holdTip(rows, R.string.options_mouse_sensitivity, getString(R.string.options_mouse_sensitivity_tip));
		}
		// Upstream layouts configure native touch only; custom controllers keep their own settings.
		if (engine.controlScheme(ControlScheme.TOUCH).usesNativeTouchLayout()) {
			final TouchLayout[] layouts = TouchLayout.selectable(engine.experimentalControls());
			radioRow(rows, R.string.options_touch_layout,
					layoutTexts(layouts, ""),
					null, TouchLayout.indexOf(layouts, engine.touchLayout()), choice -> {
						final TouchLayout layout = layouts[choice];
						engine.setTouchLayout(layout);
						for (final ControlScheme scheme : ControlScheme.values()) {
							schemeTips[scheme.ordinal()] = ControlTips.tip(scheme, layout, this::stringNamed);
						}
						final TouchInputRouter router = TouchInputRouter.installedRouter();
						if (router != null) {
							router.setTouchLayout(layout);
						}
					}, null, null, layoutTexts(layouts, "_tip"));
			holdTip(rows, R.string.options_touch_layout, getString(R.string.options_touch_layout_tip));
			final int[] steps = ControlTips.boxHoldSteps();
			final int boxIndex = ControlTips.boxHoldIndex(engine.boxHoldMs());
			final TextView boxShown = text(getString(R.string.options_ms, steps[boxIndex]),
					this.activity.board.small, this.activity.art.text());
			sliderRow(rows, R.string.options_box_hold,
					Math.round((boxIndex * 100f) / (steps.length - 1)), null, null, (value, done) -> {
						final int next = Math.round((value * (steps.length - 1)) / 100f);
						boxShown.setText(getString(R.string.options_ms, steps[next]));
						if (done) {
							engine.setTouch("BoxHoldMs", Integer.toString(steps[next]));
							final TouchInputRouter router = TouchInputRouter.installedRouter();
							if (router != null) {
								router.setBoxHoldMs(steps[next]);
							}
						}
					}, boxShown);
			holdTip(rows, R.string.options_box_hold, getString(R.string.options_box_hold_tip));
		}
		touchRow(rows, R.string.options_tap_slop, engine, "TapSlopDp", 10, 4, 24, R.string.options_dp);
		holdTip(rows, R.string.options_tap_slop, getString(R.string.options_tap_slop_tip));
		touchRow(rows, R.string.options_long_press, engine, "LongPressMs", 300, 200, 800, R.string.options_ms);
		holdTip(rows, R.string.options_long_press, getString(R.string.options_long_press_tip));
		checkRow(rows, R.string.options_palm_on, !"Off".equalsIgnoreCase(engine.touch("PalmRejection", "")),
				on -> engine.setTouch("PalmRejection", on ? "Auto" : "Off"));
		holdTip(rows, R.string.options_palm_on, getString(R.string.options_palm_on_tip));
		touchRow(rows, R.string.options_palm, engine, "PalmTouchMajorDp", 96, 20, 400, R.string.options_dp);
		holdTip(rows, R.string.options_palm, getString(R.string.options_palm_tip));
		touchRow(rows, R.string.options_tap_reach, engine, "GhostTapRadiusDp", 48, 16, 96, R.string.options_dp);
		holdTip(rows, R.string.options_tap_reach, getString(R.string.options_tap_reach_tip));
		if (engine.controlScheme(ControlScheme.TOUCH).usesNativeTouchLayout()) {
			touchRow(rows, R.string.options_magnet_tap, engine, "MagnetTapDp", 20, 0, 48, R.string.options_dp);
			holdTip(rows, R.string.options_magnet_tap, getString(R.string.options_magnet_tap_tip));
		}
		hudScaleRow(rows, engine);
		holdTip(rows, R.string.options_hud_scale, getString(R.string.options_hud_scale_tip));
		if (!mouseScheme && TOUCH_BUTTONS_EDITOR_OFFERED) {
			touchButtonsRow(rows, engine);
			holdTip(rows, R.string.options_touch_buttons, getString(R.string.options_touch_buttons_tip));
		}
		checkRow(rows, R.string.options_pen_fingers, "Allow".equalsIgnoreCase(engine.touch("PenFingerPolicy", "")),
				on -> engine.setTouch("PenFingerPolicy", on ? "Allow" : "Ignore"));
		holdTip(rows, R.string.options_pen_fingers, getString(R.string.options_pen_fingers_tip));
		if (mouseScheme) {
			this.hotkeys.addTo(rows);
		}
	}

	/** The names (or tips) of every touch scheme, in the order of {@link TouchLayout#selectable}, so a new scheme appears here by itself. */
	private String[] layoutTexts(final TouchLayout[] all, final String suffix) {
		final String[] texts = new String[all.length];
		for (int i = 0; i < all.length; i++) {
			texts[i] = stringNamed("options_layout_" + all[i].textKey + suffix);
		}
		return texts;
	}

	/** The editor of all the touch buttons is kept but not shown yet; the game's Options offers the Hero Arena stick's. */
	private static final boolean TOUCH_BUTTONS_EDITOR_OFFERED = false;

	/** One button that opens the editor of the touch buttons: where they sit, how large they are and which side. */
	private void touchButtonsRow(final LinearLayout rows, final EngineSettings engine) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = labelledRow(rows, R.string.options_touch_buttons);
		final float buttonH = b.tablet ? 96 : 72;
		place(row, button(getString(R.string.options_touch_buttons_edit), buttonH, b.tablet ? 34 : 24,
				v -> showTouchButtonsEditor(engine)), controlX(0), (b.rowH - buttonH) / 2, b.tablet ? 420 : 280, buttonH);
	}

	/** The editor in a dialog: the picture of the screen with Mirror, Reset and Done under it; every change is kept at once. */
	private void showTouchButtonsEditor(final EngineSettings engine) {
		final LauncherBoard b = this.activity.board;
		final float w = b.width - (b.tablet ? 160 : 60);
		final float h = b.height - (b.tablet ? 120 : 40);
		final FrameLayout box = this.activity.dialogs.dialogBox(w, h);
		if (box == null) {
			return;
		}
		final float edge = b.tablet ? 56 : 36;
		final float buttonH = b.tablet ? 104 : 76;
		final float gap = b.tablet ? 28 : 18;
		final float aspect = (float) b.width / b.height;
		final float[] screen = new float[5];
		TouchHudGeometry.visible(aspect, engine.hudScalePercent() / 100f, screen);
		final TouchHudEditor editor = new TouchHudEditor(engine.touchHudLayout(), screen[0], screen[1], screen[2], screen[3],
				screen[4]);
		editor.restrictTo(Element.GROUPS, Element.SHIFT, Element.IDLE, Element.HEROES);
		final TouchLayoutView view = new TouchLayoutView(this.activity, editor, screen, this.activity.art.gold(),
				this.activity.art.text(), layout -> engine.setTouchHudLayout(layout));
		place(box, view, edge, edge, w - (2 * edge), h - (2 * edge) - buttonH - gap);
		final float buttonW = Math.min(b.tablet ? 460 : 320, (w - (2 * edge) - (2 * gap)) / 3);
		final float rowW = (3 * buttonW) + (2 * gap);
		final float y = h - edge - buttonH;
		final float x = (w - rowW) / 2;
		place(box, button(getString(R.string.options_touch_mirror), buttonH, b.tablet ? 36 : 26, v -> view.mirror()), x, y,
				buttonW, buttonH);
		place(box, button(getString(R.string.options_touch_reset), buttonH, b.tablet ? 36 : 26, v -> view.reset()),
				x + buttonW + gap, y, buttonW, buttonH);
		place(box, button(getString(R.string.options_touch_done), buttonH, b.tablet ? 36 : 26,
				v -> this.activity.dialogs.closeDialog()), x + (2 * (buttonW + gap)), y, buttonW, buttonH);
	}

	/** The game interface's size from 100 to 150 % in steps of 5; it takes effect with the next game. */
	private void hudScaleRow(final LinearLayout rows, final EngineSettings engine) {
		final int minPercent = TouchSettings.MIN_HUD_PERCENT;
		final int maxPercent = Math.round(TouchSettings.MAX_HUD_SCALE * 100);
		final int current = engine.hudScalePercent();
		final TextView shown = text(getString(R.string.options_percent, current), this.activity.board.small,
				this.activity.art.text());
		final int steps = (maxPercent - minPercent) / TouchSettings.HUD_STEP_PERCENT;
		sliderRow(rows, R.string.options_hud_scale, Math.round(((current - minPercent) * 100f) / (maxPercent - minPercent)),
				null, null, (value, done) -> {
					final int percent = minPercent + (Math.round((steps * value) / 100f) * TouchSettings.HUD_STEP_PERCENT);
					shown.setText(getString(R.string.options_percent, percent));
					if (done) {
						engine.setHudScalePercent(percent);
						final TouchInputRouter router = TouchInputRouter.installedRouter();
						if (router != null) {
							router.setHudScale(percent / 100f);
						}
					}
				}, shown);
	}

	private void touchRow(final LinearLayout rows, final int label, final EngineSettings engine, final String key,
			final int fallback, final int min, final int max, final int unit) {
		int current;
		try {
			current = Math.round(Float.parseFloat(engine.touch(key, Integer.toString(fallback))));
		}
		catch (final NumberFormatException e) {
			current = fallback;
		}
		current = Math.max(min, Math.min(max, current));
		final TextView shown = text(getString(unit, current), this.activity.board.small, this.activity.art.text());
		sliderRow(rows, label, Math.round(((current - min) * 100f) / (max - min)), null, null, (value, done) -> {
			final int next = min + Math.round(((max - min) * value) / 100f);
			shown.setText(getString(unit, next));
			if (done) {
				engine.setTouch(key, Integer.toString(next));
			}
		}, shown);
	}

	private void gameDataRows(final LinearLayout rows) {
		// A package made from an old game's MPQ files has no Reforged extraction and no menu recordings to report.
		final DataManifest manifest = this.activity.homePage.installedGame() ? null
				: DataManifest.read(new File(this.activity.homePage.dataFolder()));
		final boolean mpq = (manifest != null) && "mpq".equals(manifest.source);
		infoRow(rows, R.string.options_source,
				mpq ? getString(R.string.options_source_mpq, manifest.gameVersion)
						: getString(this.activity.homePage.installedGame() ? R.string.options_source_casc
								: R.string.options_source_folder),
				false);
		infoRow(rows, R.string.options_folder, this.activity.homePage.dataFolder(), true);
		final String version = this.activity.homePage.dataVersion();
		infoRow(rows, R.string.options_version, version.isEmpty() ? getString(R.string.options_version_unknown)
				: version.trim().replace("(", "").replace(")", ""), false);
		final DataFolderCheck.Kind kind = this.activity.homePage.installedGame() ? DataFolderCheck.Kind.CASC
				: DataFolderCheck.Kind.FOLDER;
		final File folder = new File(this.activity.homePage.dataFolder());
		final String locale = DataFolderCheck.locale(kind, folder);
		final List<String> languages = DataFolderCheck.locales(kind, folder);
		if (languages.size() > 1) {
			final String[] names = new String[languages.size()];
			for (int i = 0; i < names.length; i++) {
				names[i] = GameLanguage.displayName(languages.get(i));
			}
			final EngineSettings engine = new EngineSettings(this.activity);
			final String chosen = engine.language().isEmpty() ? locale : engine.language();
			radioRow(rows, R.string.options_language, names, null, Math.max(0, languages.indexOf(chosen)),
					choice -> chooseLanguage(engine, languages.get(choice)), null,
					getString(R.string.options_language_note));
		}
		else {
			infoRow(rows, R.string.options_locale, locale.isEmpty() ? getString(R.string.options_not_stated) : locale,
					false, getString(R.string.options_locale_note));
		}
		if (!this.activity.homePage.installedGame()) {
			final String files = DataFolderCheck.describe(kind, folder);
			final TextView shown = infoRow(rows, R.string.options_files, files, false);
			final DataFolderCheck.Readability known = DataFolderCheck.lastReadability(folder);
			if (known != null) {
				shown.setText(filesText(files, known));
			}
			else {
				walkReadability(shown, folder, files);
			}
			if (!mpq) {
				final String packer = DataFolderCheck.packerTool(folder);
				infoRow(rows, R.string.options_packer,
						packer.isEmpty() ? getString(R.string.options_not_stated) : packer, false);
			}
		}
		infoRow(rows, R.string.options_reforged_ui,
				getString(SkinCache.hasReforged(this.activity) ? R.string.options_found : R.string.options_missing),
				false);
		final boolean hd = SkinCache.hasGraphics(this.activity, GraphicsSet.REFORGED);
		final boolean de = SkinCache.hasGraphics(this.activity, GraphicsSet.DE);
		infoRow(rows, R.string.options_hd_graphics,
				getString(hd ? R.string.options_found : R.string.options_missing_classic), false);
		infoRow(rows, R.string.options_de_graphics,
				getString(de ? R.string.options_found : R.string.options_missing_classic), false);
		final int recordings = this.activity.art.recordings();
		if (!mpq) {
			infoRow(rows, R.string.options_backgrounds, recordings == 0
					? getString(R.string.options_backgrounds_missing)
					: getString(R.string.options_backgrounds_count, recordings, SkinArt.SCENES.length), false);
		}
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = row(rows);
		final float buttonW = b.tablet ? 480 : 300;
		final float buttonH = b.tablet ? 112 : 80;
		place(row, button(getString(R.string.options_change), buttonH, b.tablet ? 36 : 26,
				v -> this.activity.openGameData()),
				b.labelX, (b.rowH - buttonH) / 2, buttonW, buttonH);
		place(row, button(getString(R.string.options_recheck), buttonH, b.tablet ? 36 : 26, v -> recheck()),
				b.labelX + buttonW + (b.tablet ? 32 : 24), (b.rowH - buttonH) / 2, buttonW, buttonH);
		customContentRows(rows, buttonW, buttonH);
		modRows(rows, buttonW, buttonH);
		profileStorageRows(rows);
	}

	/**
	 * Whether the profiles are kept in the shared storage (where an uninstall leaves them), and where they are now.
	 * The choice takes effect when the app starts next.
	 */
	private void profileStorageRows(final LinearLayout rows) {
		final boolean wanted = ProfileStorageAndroid.wanted(this.activity);
		checkRow(rows, R.string.options_profiles_shared, wanted, on -> {
			ProfileStorageAndroid.setWanted(this.activity, on);
			showOptions(TAB_GAME_DATA);
		});
		final String state = ProfileStorageAndroid.state();
		final File shared = ProfileStorageAndroid.active();
		final boolean blocked = "noaccess".equals(state) || "unwritable".equals(state) || "failed".equals(state);
		final String where;
		if (shared != null) {
			where = shared.getAbsolutePath();
		}
		else if ("noaccess".equals(state)) {
			where = getString(R.string.options_profiles_noaccess);
		}
		else if ("unwritable".equals(state)) {
			where = getString(R.string.options_profiles_unwritable);
		}
		else if ("failed".equals(state)) {
			where = getString(R.string.options_profiles_failed);
		}
		else {
			where = getString(R.string.options_profiles_private);
		}
		final TextView shown = infoRow(rows, R.string.options_profiles_where,
				(wanted == (shared != null)) || blocked ? where
						: getString(R.string.options_profiles_restart, where),
				shared != null);
		if ("noaccess".equals(state) && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)) {
			final View row = rows.getChildAt(rows.getChildCount() - 1);
			onTap(row, false, v -> this.activity.startActivity(
					new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
							Uri.parse("package:" + this.activity.getPackageName()))));
			row.setContentDescription(shown.getText());
		}
	}

	/** The player's content folder: where it is and the buttons that choose or leave it. */
	private void customContentRows(final LinearLayout rows, final float buttonW, final float buttonH) {
		final LauncherBoard b = this.activity.board;
		final File custom = this.activity.customContent.folder();
		infoRow(rows, R.string.options_custom_folder,
				custom == null ? getString(R.string.options_custom_none) : custom.getAbsolutePath(), custom != null);
		final FrameLayout row = row(rows);
		// The name of the first button is long.
		final float chooseW = buttonW * 1.6f;
		place(row, button(getString(R.string.options_custom_choose), buttonH, b.tablet ? 32 : 22,
				v -> this.activity.customContent.chooseFolder()),
				b.labelX, (b.rowH - buttonH) / 2, chooseW, buttonH);
		if (custom != null) {
			place(row, button(getString(R.string.options_custom_clear), buttonH, b.tablet ? 36 : 26,
					v -> this.activity.customContent.clear()),
					b.labelX + chooseW + (b.tablet ? 32 : 24), (b.rowH - buttonH) / 2, buttonW, buttonH);
		}
	}

	/** Scheme B: master toggle, concise status line, Import button, and Manage Mods modal trigger. */
	private void modRows(final LinearLayout rows, final float buttonW, final float buttonH) {
		final LauncherBoard b = this.activity.board;
		final boolean enabled = this.activity.customContent.modsEnabled();
		final List<CustomMods.ModEntry> entries = this.activity.customContent.listMods();
		int activeCount = 0;
		int standardCount = 0;
		int overrideCount = 0;
		for (final CustomMods.ModEntry entry : entries) {
			if (entry.enabled) {
				activeCount++;
				if (entry.overrideMap) {
					overrideCount++;
				}
				else {
					standardCount++;
				}
			}
		}
		askedCheckRow(rows, getString(R.string.options_mods_enable), enabled, on -> {
			this.activity.customContent.setModsEnabled(on);
			showOptions(TAB_GAME_DATA);
			return true;
		}, getString(R.string.options_mods_enable_tip));
		final String status;
		if (!enabled) {
			status = getString(R.string.options_mods_status_off);
		}
		else if (entries.isEmpty()) {
			status = getString(R.string.options_mods_status_empty);
		}
		else {
			status = getString(R.string.options_mods_status_active, activeCount, entries.size(), standardCount,
					overrideCount);
		}
		infoRow(rows, R.string.options_mods_status, status, false);
		final FrameLayout row = row(rows);
		final float importW = buttonW * 1.45f;
		final float manageW = buttonW * 1.15f;
		place(row, button(getString(R.string.options_mods_import), buttonH, b.tablet ? 30 : 21,
				v -> this.activity.customContent.chooseMod()),
				b.labelX, (b.rowH - buttonH) / 2, importW, buttonH);
		final LauncherKit.GlueButton manageBtn = button(
				getString(R.string.options_mods_manage, activeCount, entries.size()), buttonH, b.tablet ? 30 : 21,
				v -> showModManagerDialog());
		place(row, manageBtn, b.labelX + importW + (b.tablet ? 32 : 24), (b.rowH - buttonH) / 2, manageW, buttonH);
	}

	/** Modal dialog for enabling/disabling individual .mpq / .mix packs, switching P10/P42 tier, ordering, and deletion. */
	private void showModManagerDialog() {
		final LauncherBoard b = this.activity.board;
		final boolean t = b.tablet;
		final float w = Math.min(b.width - (t ? 120 : 60), t ? 1780 : 1240);
		final float h = Math.min(b.height - (t ? 100 : 48), t ? 1140 : 720);
		final FrameLayout box = this.activity.dialogs.dialogBox(w, h);
		if (box == null) {
			return;
		}
		final float inset = t ? 64 : 44;
		final float titleH = t ? 60 : 44;
		final float hintH = t ? 58 : 44;
		final float footerH = t ? 108 : 78;
		final float gap = t ? 20 : 14;
		final float innerW = w - (2 * inset);

		final TextView title = text(getString(R.string.options_mods_dialog_title), t ? 42 : 30,
				this.activity.art.gold());
		place(box, title, inset, inset, innerW, titleH);

		final TextView hint = lines(getString(R.string.options_mods_dialog_hint), t ? 24 : 18,
				this.activity.art.text2(), 2);
		place(box, hint, inset, inset + titleH + (gap * 0.4f), innerW, hintH);

		final float listTop = inset + titleH + hintH + gap;
		final float listH = h - listTop - inset - footerH - gap;
		final ScrollView scroll = new ScrollView(this.activity);
		scroll.setVerticalScrollBarEnabled(true);
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
		final LinearLayout list = new LinearLayout(this.activity);
		list.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(list, new FrameLayout.LayoutParams(MATCH, ViewGroup.LayoutParams.WRAP_CONTENT));
		place(box, scroll, inset, listTop, innerW, Math.max(120, listH));

		populateModManagerRows(list, innerW);

		final float btnGap = t ? 28 : 18;
		final float btnW = Math.min(t ? 460 : 340, (innerW - btnGap) / 2);
		final float footerY = h - inset - footerH;
		place(box, button(getString(R.string.options_mods_import), footerH, t ? 32 : 22, v -> {
			this.activity.dialogs.closeDialog();
			this.activity.customContent.chooseMod();
		}), inset, footerY, btnW, footerH);
		place(box, button(getString(R.string.options_touch_done), footerH, t ? 32 : 22, v -> {
			this.activity.dialogs.closeDialog();
			showOptions(TAB_GAME_DATA);
		}), w - inset - btnW, footerY, btnW, footerH);
	}

	private void populateModManagerRows(final LinearLayout list, final float innerW) {
		list.removeAllViews();
		final LauncherBoard b = this.activity.board;
		final boolean t = b.tablet;
		final List<CustomMods.ModEntry> entries = this.activity.customContent.listMods();
		if (entries.isEmpty()) {
			final TextView empty = lines(getString(R.string.options_mods_empty), t ? 30 : 22,
					this.activity.art.text2(), 4);
			empty.setPadding(px(12), px(28), px(12), px(28));
			list.addView(empty, new LinearLayout.LayoutParams(MATCH, ViewGroup.LayoutParams.WRAP_CONTENT));
			return;
		}
		final float rowH = t ? 124 : 92;
		final float checkSize = t ? 56 : 42;
		final float ctrlH = t ? 76 : 56;
		final float ctrlText = t ? 24 : 18;
		final float ctrlGap = t ? 12 : 8;
		final float tierW = t ? 250 : 178;
		final float arrowW = t ? 74 : 54;
		final float deleteW = t ? 124 : 88;
		final float controlsTotalW = tierW + arrowW + arrowW + deleteW + (ctrlGap * 3);
		final float nameX = checkSize + (t ? 24 : 16);
		final float nameW = Math.max(t ? 240 : 160, innerW - nameX - controlsTotalW - (t ? 20 : 12));

		for (int i = 0; i < entries.size(); i++) {
			final int index = i;
			final CustomMods.ModEntry entry = entries.get(i);
			final FrameLayout item = new FrameLayout(this.activity);
			final GradientDrawable bg = new GradientDrawable();
			bg.setColor(entry.enabled ? Color.argb(0x28, 0xE6, 0xBE, 0x6A) : Color.argb(0x14, 0xFF, 0xFF, 0xFF));
			bg.setStroke(Math.max(1, px(1)), Color.argb(0x50, 0xA4, 0x87, 0x52));
			bg.setCornerRadius(px(8));
			item.setBackground(bg);

			final LauncherKit.CheckDrawable checkDrawable = new LauncherKit.CheckDrawable(this.activity.art);
			checkDrawable.setChecked(entry.enabled);
			final View checkBox = new View(this.activity);
			checkBox.setBackground(checkDrawable);
			place(item, checkBox, t ? 12 : 8, (rowH - checkSize) / 2, checkSize, checkSize);

			final TextView nameView = text(entry.name, t ? 28 : 21,
					entry.enabled ? this.activity.art.text() : this.activity.art.text2());
			nameView.setSingleLine(true);
			nameView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
			nameView.setGravity(Gravity.CENTER_VERTICAL);
			place(item, nameView, nameX, t ? 14 : 10, nameW, t ? 48 : 36);

			final String sizeLabel = Formatter.formatShortFileSize(this.activity, entry.sizeBytes);
			final TextView metaView = text(sizeLabel, t ? 22 : 16, this.activity.art.text2());
			metaView.setSingleLine(true);
			metaView.setGravity(Gravity.CENTER_VERTICAL);
			place(item, metaView, nameX, t ? 64 : 48, nameW, t ? 40 : 30);

			final View toggleZone = new View(this.activity);
			place(item, toggleZone, 0, 0, nameX + nameW, rowH);
			onTap(toggleZone, false, v -> {
				this.activity.customContent.toggleMod(entry.name);
				populateModManagerRows(list, innerW);
			});

			float x = innerW - controlsTotalW - (t ? 10 : 6);
			final float ctrlY = (rowH - ctrlH) / 2;

			final TextView tierBtn = ModernUiKit.menuButton(this.activity,
					getString(entry.overrideMap ? R.string.options_mods_tier_override
							: R.string.options_mods_tier_standard),
					ctrlText * this.activity.scale, this.activity.art.font(), px(8), Math.max(1, px(2)),
					entry.overrideMap, px(6), null);
			tierBtn.setSelected(entry.overrideMap);
			onTap(tierBtn, false, v -> {
				this.activity.customContent.toggleModOverride(entry.name);
				populateModManagerRows(list, innerW);
			});
			place(item, tierBtn, x, ctrlY, tierW, ctrlH);
			x += tierW + ctrlGap;

			final TextView upBtn = ModernUiKit.menuButton(this.activity, "↑", ctrlText * this.activity.scale,
					this.activity.art.font(), px(8), Math.max(1, px(2)), false, px(4), null);
			upBtn.setEnabled(index > 0);
			upBtn.setAlpha(index > 0 ? 1f : 0.35f);
			onTap(upBtn, false, v -> {
				if (index > 0) {
					this.activity.customContent.moveMod(entry.name, -1);
					populateModManagerRows(list, innerW);
				}
			});
			place(item, upBtn, x, ctrlY, arrowW, ctrlH);
			x += arrowW + ctrlGap;

			final TextView downBtn = ModernUiKit.menuButton(this.activity, "↓", ctrlText * this.activity.scale,
					this.activity.art.font(), px(8), Math.max(1, px(2)), false, px(4), null);
			downBtn.setEnabled(index < (entries.size() - 1));
			downBtn.setAlpha(index < (entries.size() - 1) ? 1f : 0.35f);
			onTap(downBtn, false, v -> {
				if (index < (entries.size() - 1)) {
					this.activity.customContent.moveMod(entry.name, 1);
					populateModManagerRows(list, innerW);
				}
			});
			place(item, downBtn, x, ctrlY, arrowW, ctrlH);
			x += arrowW + ctrlGap;

			final TextView delBtn = ModernUiKit.menuButton(this.activity, getString(R.string.options_mods_delete),
					ctrlText * this.activity.scale, this.activity.art.font(), px(8), Math.max(1, px(2)), false, px(4),
					null);
			onTap(delBtn, false, v -> {
				this.activity.dialogs.closeDialog();
				this.activity.dialogs.showQuestion(getString(R.string.options_mods_delete_question, entry.name),
						getString(R.string.options_mods_delete_warning),
						new CharSequence[] { this.activity.customPage.glueLabel("NO", getString(R.string.game_no)),
							this.activity.customPage.glueLabel("YES", getString(R.string.game_yes)) },
						new Runnable[] { this::showModManagerDialog, () -> {
							this.activity.customContent.deleteModNow(entry.name);
							showOptions(TAB_GAME_DATA);
							showModManagerDialog();
						} });
			});
			place(item, delBtn, x, ctrlY, deleteW, ctrlH);

			final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, px(rowH));
			lp.bottomMargin = px(t ? 14 : 10);
			list.addView(item, lp);
		}
	}

	private void aboutRows(final LinearLayout rows) {
		final LauncherBoard b = this.activity.board;
		infoRow(rows, R.string.options_launcher, this.activity.homePage.buildLine(), false);
		launcherLanguageRow(rows);
		infoRow(rows, R.string.options_engine, getString(R.string.options_engine_value), false);
		infoRow(rows, R.string.options_license, getString(R.string.options_license_value), false);
		final FrameLayout sourceRow = labelledRow(rows, R.string.options_source_code);
		final float sourceWidth = b.contentW - b.controlX - b.pageFrame - 24;
		place(sourceRow, new SourceLinks(this.activity).create(sourceWidth, b.rowH),
				controlX(0), 0, sourceWidth, b.rowH);
		infoRow(rows, R.string.options_art, getString(R.string.options_art_value), false);
		checkRow(rows, R.string.options_check_updates, this.activity.preferences.getBoolean(KEY_UPDATE_CHECK, true),
				on -> this.activity.preferences.edit().putBoolean(KEY_UPDATE_CHECK, on).apply());
		final String skipped = this.activity.preferences.getString(KEY_UPDATE_SKIPPED, "");
		if (!skipped.isEmpty()) {
			infoRow(rows, R.string.options_skipped_update, getString(R.string.options_skipped_update_value, skipped),
					false);
			final View skippedRow = rows.getChildAt(rows.getChildCount() - 1);
			onTap(skippedRow, false, v -> {
				this.activity.preferences.edit().remove(KEY_UPDATE_SKIPPED).apply();
				showOptions(TAB_ABOUT);
			});
			skippedRow.setContentDescription(getString(R.string.options_skipped_update));
		}
	}

	/** The launcher's own language; the game is played in the language of its data, which this leaves alone. */
	private void launcherLanguageRow(final LinearLayout rows) {
		final LauncherBoard b = this.activity.board;
		final String label = getString(R.string.options_launcher_language);
		final FrameLayout row = labelledRow(rows, label);
		tipMark(row, label, b.rowH, getString(R.string.options_launcher_language_tip));
		final float height = b.tablet ? 96 : 72;
		final View menu = dropdown(LauncherLanguage.names(), LauncherLanguage.index(LauncherLanguage.current()), true,
				height, b.body, choice -> chooseLauncherLanguage(LauncherLanguage.codes()[choice]));
		place(row, menu, controlX(0), (b.rowH - height) / 2, b.tablet ? 640 : 400, height);
	}

	/** The pages are made again in the chosen language, starting with this one. */
	private void chooseLauncherLanguage(final String code) {
		this.activity.preferences.edit().putString(LauncherLanguage.KEY, code).apply();
		LauncherLanguage.use(code);
		showOptions(TAB_ABOUT);
	}

	/**
	 * Keep session logs, then Report a Bug, which needs the logs: one zip for a GitHub issue, copied where the player
	 * finds it. Turning the logs on asks first; turning them off deletes them.
	 */
	private void debuggingRows(final LinearLayout rows) {
		final LauncherBoard b = this.activity.board;
		final boolean logsOn = AndroidSessionLog.enabled(this.activity);
		askedCheckRow(rows, getString(R.string.options_session_logs), logsOn, on -> {
			if (!on) {
				AndroidSessionLog.setEnabled(this.activity, false);
				showOptions(TAB_DEBUGGING);
				return false;
			}
			this.activity.dialogs.showQuestion(getString(R.string.session_logs_title),
					getString(R.string.session_logs_line),
					new CharSequence[] { glueLabel("CANCEL", getString(R.string.crash_logs_cancel)),
						getString(R.string.crash_logs_turn_on) },
					new Runnable[] { () -> showOptions(TAB_DEBUGGING), () -> {
						AndroidSessionLog.setEnabled(this.activity, true);
						showOptions(TAB_DEBUGGING);
					} }, null, 12, true);
			return false;
		}, getString(R.string.options_session_logs_tip));
		final EngineSettings engine = new EngineSettings(this.activity);
		checkRow(rows, R.string.options_experimental_controls, engine.experimentalControls(), on -> {
			engine.setExperimentalControls(on);
			final TouchInputRouter router = TouchInputRouter.installedRouter();
			if (router != null) {
				router.setTouchLayout(engine.touchLayout());
			}
		});
		holdTip(rows, R.string.options_experimental_controls, getString(R.string.options_experimental_controls_tip));
		final FrameLayout makeRow = labelledRow(rows, R.string.options_report);
		tipMark(makeRow, getString(R.string.options_report), b.rowH,
				getString(R.string.options_report_tip, CrashLogs.reportLocation(this.activity)));
		final float makeH = b.tablet ? 80 : 64;
		final float makeW = b.tablet ? 300 : 200;
		final View make = button(
				getString(this.makingReport ? R.string.options_report_making : R.string.options_report_make), makeH,
				b.tablet ? 32 : 24, v -> makeReport());
		make.setEnabled(logsOn && !this.makingReport);
		place(makeRow, make, controlX(0), (b.rowH - makeH) / 2, makeW, makeH);
		final TextView marks = text("", b.body, this.activity.art.text());
		marks.setGravity(Gravity.CENTER_VERTICAL);
		place(makeRow, marks, controlX(makeW + (b.tablet ? 24 : 16)), 0, b.tablet ? 200 : 140, b.rowH);
		showMarkedMoments(marks);
		final FrameLayout importedRow = labelledRow(rows, R.string.options_delete_imported);
		final float importedH = b.tablet ? 80 : 64;
		place(importedRow, button(getString(R.string.options_delete_imported_button), importedH, b.tablet ? 32 : 24,
				v -> this.activity.customContent.askDeleteImported()), controlX(0), (b.rowH - importedH) / 2,
				b.tablet ? 300 : 200, importedH);
		unlockRows(rows);
	}

	/** The moments marked with Capture a Bug in the latest game, as [n] with the number in red; nothing when none. */
	private void showMarkedMoments(final TextView shown) {
		this.activity.catalog.markedMoments(count -> {
			if ((count != null) && (count > 0)) {
				shown.setText(LauncherKit.glueText("[|cFFFF3B30" + count + "|r]"));
			}
		});
	}

	/** The phone's part is read off the main thread, the catalog adds the game's part, then the copy is made. */
	private void makeReport() {
		if (this.makingReport) {
			return;
		}
		this.makingReport = true;
		showOptions(TAB_DEBUGGING);
		new Thread(() -> {
			final ProblemReport.Request request;
			try {
				request = CrashLogs.reportRequest(this.activity);
			}
			catch (final RuntimeException e) {
				this.activity.runOnUiThread(() -> reportMade(null, null));
				return;
			}
			this.activity.runOnUiThread(() -> this.activity.catalog.problemReport(request,
					CrashLogs.privateFolder(this.activity), java.time.ZoneId.systemDefault(), this::reportWritten));
		}, "problem-report").start();
	}

	/** The zip is copied where the player finds it, off the main thread. */
	private void reportWritten(final ProblemReport.Result result) {
		if (result == null) {
			reportMade(null, null);
			return;
		}
		new Thread(() -> {
			String copy;
			try {
				copy = CrashLogs.publish(this.activity, result.file);
			}
			catch (final IOException | RuntimeException e) {
				android.util.Log.e("Warsmash", "Unable to copy the report for the player", e);
				copy = null;
			}
			final String shown = copy;
			this.activity.runOnUiThread(() -> reportMade(result, shown));
		}, "problem-report-copy").start();
	}

	/** @param copy where the player finds the report, or null when it could not be copied there */
	private void reportMade(final ProblemReport.Result result, final String copy) {
		this.makingReport = false;
		if (this.activity.shown == LauncherActivity.PAGE_OPTIONS && (this.optionsTab == TAB_DEBUGGING)) {
			showOptions(TAB_DEBUGGING);
		}
		if (result == null) {
			this.activity.dialogs.showMessage(getString(R.string.options_report),
					getString(R.string.options_report_failed));
			return;
		}
		final String size = String.format(java.util.Locale.ROOT, "%.1f MB", result.size / (double) (1 << 20));
		String line = copy != null ? getString(R.string.options_report_done, copy, size)
				: getString(R.string.options_report_not_copied, CrashLogs.reportLocation(this.activity));
		if (!result.leftOut.isEmpty()) {
			line += "\n" + getString(R.string.options_report_left_out, String.join("; ", result.leftOut));
		}
		final Runnable share = () -> {
			try {
				CrashLogs.share(this.activity, result.file, "Warsmash bug report");
			}
			catch (final RuntimeException e) {
				this.activity.dialogs.showMessage(getString(R.string.options_report),
						getString(R.string.options_report_failed));
			}
		};
		final Runnable copyText = () -> {
			final android.content.ClipboardManager clipboard = (android.content.ClipboardManager) this.activity
					.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
			if (clipboard != null) {
				clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Warsmash bug report", result.issueText));
				android.widget.Toast.makeText(this.activity, R.string.options_report_copied,
						android.widget.Toast.LENGTH_SHORT).show();
			}
		};
		this.activity.dialogs.showQuestion(getString(R.string.options_report), line,
				new CharSequence[] { glueLabel("OK", getString(R.string.options_report_ok)),
					getString(R.string.options_report_copy), getString(R.string.options_report_share) },
				new Runnable[] { () -> {
				}, copyText, share }, null, 12, true);
	}

	/**
	 * Campaigns the player opens by hand when the progress got stuck: one switch per campaign of the game data. Only a
	 * separate flag is kept, so the progress and the saves are the player's own whether the switch is on or off.
	 */
	private void unlockRows(final LinearLayout rows) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout heading = row(rows);
		final TextView title = text(getString(R.string.options_unlock_campaigns), b.body, this.activity.art.text2());
		title.setGravity(Gravity.CENTER_VERTICAL);
		place(heading, title, b.labelX, 0, b.contentW - (2 * b.pageFrame) - (2 * b.labelX), b.rowH);
		tipMark(heading, getString(R.string.options_unlock_campaigns), b.rowH,
				getString(R.string.options_unlock_note));
		// Showing the page makes it a new one, so the answer is for the generation that follows this build.
		final int generation = this.activity.generation + 1;
		final List<GameCatalog.UnlockEntry> listed = this.unlockEntries;
		this.unlockEntries = null;
		if ((listed == null) || listed.isEmpty()) {
			final TextView none = text(getString(R.string.options_unlock_none), b.body, LauncherKit.DISABLED);
			none.setGravity(Gravity.CENTER_VERTICAL);
			place(heading, none, controlX(0), 0, b.contentW - b.controlX - b.pageFrame - 24, b.rowH);
		}
		if (listed == null) {
			this.activity.catalog.unlockEntries(found -> {
				if ((found == null) || (generation != this.activity.generation)
						|| (this.activity.shown != LauncherActivity.PAGE_OPTIONS)
						|| (this.optionsTab != TAB_DEBUGGING)) {
					return;
				}
				this.unlockEntries = found;
				showOptions(TAB_DEBUGGING);
			});
			return;
		}
		for (final GameCatalog.UnlockEntry entry : listed) {
			askedCheckRow(rows, glueLabel(entry.name, entry.name).toString(), entry.unlocked, on -> {
				if (!on || this.activity.preferences.getBoolean(KEY_UNLOCK_ASKED, false)) {
					setUnlocked(entry, on);
					return false;
				}
				this.activity.dialogs.showQuestion(getString(R.string.unlock_title), getString(R.string.unlock_line),
						new CharSequence[] { glueLabel("CANCEL", getString(R.string.unlock_cancel)),
							getString(R.string.unlock_turn_on) },
						new Runnable[] { () -> showOptions(TAB_DEBUGGING), () -> {
							this.activity.preferences.edit().putBoolean(KEY_UNLOCK_ASKED, true).apply();
							setUnlocked(entry, true);
						} }, null, 12, true);
				return false;
			});
		}
	}

	/** Keeps the choice beside the profile, then lists again; the campaign pages read the progress anew. */
	private void setUnlocked(final GameCatalog.UnlockEntry entry, final boolean on) {
		final int generation = this.activity.generation;
		this.activity.catalog.setCampaignUnlocked(entry.section, on, kept -> {
			this.activity.campaigns = null;
			if ((generation == this.activity.generation) && (this.activity.shown == LauncherActivity.PAGE_OPTIONS)) {
				showOptions(TAB_DEBUGGING);
			}
		});
	}

	/** An option row: the gold label on the left, a line above every row but the first. */
	FrameLayout row(final LinearLayout rows) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = new FrameLayout(this.activity);
		if (rows.getChildCount() > 0) {
			final View line = new View(this.activity);
			line.setBackgroundColor(ModernUiKit.DIVIDER);
			row.addView(line, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, px(2))));
		}
		rows.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(b.rowH)));
		return row;
	}

	private FrameLayout labelledRow(final LinearLayout rows, final int label) {
		return labelledRow(rows, getString(label));
	}

	private FrameLayout labelledRow(final LinearLayout rows, final String label) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = row(rows);
		final TextView name = text(label, b.body, this.activity.art.gold());
		name.setGravity(Gravity.CENTER_VERTICAL);
		place(row, name, b.labelX, 0, b.controlX - b.pageFrame - b.labelX - 16, b.rowH);
		return row;
	}

	/** Control positions are given in content coordinates; the rows start inside the panel frame. */
	private float controlX(final float offset) {
		return (this.activity.board.controlX - this.activity.board.pageFrame) + offset;
	}

	private void checkRow(final LinearLayout rows, final int label, final boolean value,
			final Consumer<Boolean> changed) {
		askedCheckRow(rows, label, value, on -> {
			changed.accept(on);
			return true;
		});
	}

	/** @param changed gets the new value; false leaves the box as it was, for a change that waits for an answer */
	private void askedCheckRow(final LinearLayout rows, final int label, final boolean value,
			final Predicate<Boolean> changed) {
		askedCheckRow(rows, getString(label), value, changed);
	}

	private void askedCheckRow(final LinearLayout rows, final String label, final boolean value,
			final Predicate<Boolean> changed) {
		askedCheckRow(rows, label, value, changed, null);
	}

	private void askedCheckRow(final LinearLayout rows, final String label, final boolean value,
			final Predicate<Boolean> changed, final String tip) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = labelledRow(rows, label);
		final LauncherKit.CheckDrawable check = new LauncherKit.CheckDrawable(this.activity.art);
		check.setChecked(value);
		final View box = new View(this.activity);
		box.setBackground(check);
		place(row, box, controlX(0), (b.rowH - b.control) / 2, b.control, b.control);
		final boolean[] on = { value };
		// The whole row is the touch target.
		onTap(row, false, v -> {
			if (changed.test(!on[0])) {
				on[0] = !on[0];
				check.setChecked(on[0]);
			}
		});
		row.setContentDescription(label);
		tipMark(row, label, b.rowH, tip);
	}

	void radioRow(final LinearLayout rows, final int label, final String[] choices, final boolean[] enabled,
			final int selected, final IntConsumer changed) {
		radioRow(rows, label, choices, enabled, selected, changed, null);
	}

	/** @param lockedNote shown beside a greyed-out choice when it is tapped or held, to say why it cannot be chosen */
	private void radioRow(final LinearLayout rows, final int label, final String[] choices, final boolean[] enabled,
			final int selected, final IntConsumer changed, final String lockedNote) {
		radioRow(rows, label, choices, enabled, selected, changed, lockedNote, null);
	}

	/** @param tip what the row's mark shows, or null for a row that has nothing to explain */
	void radioRow(final LinearLayout rows, final int label, final String[] choices, final boolean[] enabled,
			final int selected, final IntConsumer changed, final String lockedNote, final String tip) {
		radioRow(rows, label, choices, enabled, selected, changed, lockedNote, tip, null);
	}

	/**
	 * @param choiceTips what holding each choice shows, for choices that each need their own explanation; read when a
	 *                   choice is held
	 */
	void radioRow(final LinearLayout rows, final int label, final String[] choices, final boolean[] enabled,
			final int selected, final IntConsumer changed, final String lockedNote, final String tip,
			final String[] choiceTips) {
		final LauncherBoard b = this.activity.board;
		final TextView[] names = new TextView[choices.length];
		final float[] nameWidths = new float[choices.length];
		for (int i = 0; i < choices.length; i++) {
			final boolean active = (enabled == null) || enabled[i];
			names[i] = text(choices[i], b.body, active ? this.activity.art.text() : LauncherKit.DISABLED);
			nameWidths[i] = names[i].getPaint().measureText(choices[i]) / this.activity.scale;
		}
		final LauncherBoard.RadioPlaces places = b.radioPlaces(nameWidths, b.contentW - (2 * b.pageFrame));
		final FrameLayout row = row(rows);
		row.getLayoutParams().height = px(places.height);
		final TextView rowName = text(getString(label), b.body, this.activity.art.gold());
		rowName.setGravity(Gravity.CENTER_VERTICAL);
		place(row, rowName, b.labelX, 0,
				(places.ownLine ? b.contentW - (2 * b.pageFrame) : b.controlX - b.pageFrame) - b.labelX - 16,
				places.labelH);
		tipMark(row, getString(label), places.labelH, tip);
		final LauncherKit.RadioDrawable[] marks = new LauncherKit.RadioDrawable[choices.length];
		final int[] current = { selected };
		for (int i = 0; i < choices.length; i++) {
			final int choice = i;
			final boolean active = (enabled == null) || enabled[i];
			final LinearLayout item = new LinearLayout(this.activity);
			item.setGravity(Gravity.CENTER_VERTICAL);
			marks[i] = new LauncherKit.RadioDrawable(this.activity.art);
			marks[i].set(i == selected, active);
			final View mark = new View(this.activity);
			mark.setBackground(marks[i]);
			item.addView(mark, new LinearLayout.LayoutParams(px(b.control), px(b.control)));
			final TextView name = names[i];
			// A name cut to share a narrow line ends in an ellipsis instead of running into the next choice.
			final LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0,
					ViewGroup.LayoutParams.WRAP_CONTENT, 1);
			nameParams.leftMargin = px(LauncherBoard.RADIO_NAME_GAP);
			item.addView(name, nameParams);
			item.setEnabled(active);
			// A disabled view takes no touches, so a locked choice stays enabled and only ignores the selection.
			if (!active && (lockedNote != null)) {
				item.setEnabled(true);
				onTap(item, false, v -> showHint(item, lockedNote));
				item.setOnLongClickListener(v -> {
					showHint(item, lockedNote);
					return true;
				});
			}
			if (active && (choiceTips != null) && (choiceTips[i] != null)) {
				item.setContentDescription(choices[i] + "\n" + choiceTips[i]);
				// Read when held: a row below can change what the tip says.
				item.setOnLongClickListener(v -> {
					showHint(item, choiceTips[choice]);
					return true;
				});
			}
			if (active) {
				onTap(item, false, v -> {
					if (current[0] == choice) {
						return;
					}
					marks[current[0]].set(false, true);
					current[0] = choice;
					marks[choice].set(true, true);
					changed.accept(choice);
				});
			}
			place(row, item, places.x[i], places.choicesY, places.w[i], b.rowH);
		}
	}

	/**
	 * Holding the row added last shows its tip below or above it, without a mark: for rows whose choices have tips of
	 * their own, and the rows beside them.
	 */
	void holdTip(final LinearLayout rows, final int label, final String tip) {
		final View row = rows.getChildAt(rows.getChildCount() - 1);
		row.setContentDescription(getString(label) + "\n" + tip);
		row.setOnLongClickListener(v -> {
			showHint(row, tip);
			return true;
		});
	}

	/**
	 * A small mark after the row's label that shows the tip when tapped; holding the row shows it too, for a row the
	 * mark is hidden behind a long label.
	 */
	private void tipMark(final FrameLayout row, final String label, final float cellH, final String tip) {
		if (tip == null) {
			return;
		}
		final LauncherBoard b = this.activity.board;
		final float size = Math.min(cellH, b.rowH) * 0.36f;
		final float labelW = text(label, b.body, 0).getPaint().measureText(label) / this.activity.scale;
		final float limit = Math.max(b.labelX, b.controlX - b.pageFrame - 16) - size - 8;
		final TextView mark = text("i", b.small, this.activity.art.text2());
		mark.setGravity(Gravity.CENTER);
		final GradientDrawable ring = new GradientDrawable();
		ring.setShape(GradientDrawable.OVAL);
		ring.setStroke(Math.max(1, px(2)), this.activity.art.text2());
		mark.setBackground(ring);
		mark.setContentDescription(tip);
		onTap(mark, false, v -> showHint(mark, tip));
		place(row, mark, Math.min(b.labelX + labelW + 14, limit), (cellH - size) / 2, size, size);
		row.setOnLongClickListener(v -> {
			showHint(mark, tip);
			return true;
		});
	}

	private void sliderRow(final LinearLayout rows, final int label, final int value, final String low,
			final String high, final LauncherKit.Slider.Listener changed) {
		sliderRow(rows, label, value, low, high, changed, null);
	}

	/** Low and High on either side of the slider, or the slider and its value shown after it. */
	private void sliderRow(final LinearLayout rows, final int label, final int value, final String low,
			final String high, final LauncherKit.Slider.Listener changed, final TextView shown) {
		sliderRow(rows, label, value, low, high, changed, shown, null);
	}

	/** @param tip what the row's mark shows, or null for a row that has nothing to explain */
	private void sliderRow(final LinearLayout rows, final int label, final int value, final String low,
			final String high, final LauncherKit.Slider.Listener changed, final TextView shown, final String tip) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = labelledRow(rows, label);
		tipMark(row, getString(label), b.rowH, tip);
		final float lowW = low != null ? (b.tablet ? 90 : 72) : 0;
		final float sliderW = b.tablet ? 720 : 380;
		if (low != null) {
			final TextView lowText = text(low, b.small, this.activity.art.text());
			lowText.setGravity(Gravity.CENTER_VERTICAL);
			place(row, lowText, controlX(0), 0, lowW, b.rowH);
		}
		final LauncherKit.Slider slider = new LauncherKit.Slider(this.activity, this.activity.art, px(b.control * 0.5f),
				px(b.control));
		slider.setValue(value);
		slider.setListener(changed);
		slider.setContentDescription(getString(label));
		place(row, slider, controlX(lowW), 0, sliderW, b.rowH);
		final TextView after = shown != null ? shown : text(high, b.small, this.activity.art.text());
		after.setGravity(Gravity.CENTER_VERTICAL);
		place(row, after, controlX(lowW + sliderW + (b.tablet ? 20 : 12)), 0, b.tablet ? 240 : 140, b.rowH);
	}

	/**
	 * Opening the page again while a walk runs must not start another; the row shown last gets the answer. When the
	 * folder changed meanwhile, the running walk ends and one for the new folder follows.
	 */
	private void walkReadability(final TextView row, final File folder, final String files) {
		this.readabilityRow = row;
		this.readabilityFolder = folder;
		this.readabilityFiles = files;
		if (!this.readabilityWalking.compareAndSet(false, true)) {
			return;
		}
		new Thread(() -> {
			try {
				File walked;
				do {
					walked = this.readabilityFolder;
					DataFolderCheck.Readability walkResult;
					try {
						walkResult = DataFolderCheck.readability(walked, Integer.MAX_VALUE, 0);
					}
					catch (final RuntimeException e) {
						// The row keeps the plain file count when the folder cannot be walked.
						walkResult = null;
					}
					final DataFolderCheck.Readability found = walkResult;
					final File done = walked;
					this.activity.runOnUiThread(() -> {
						if (done.equals(this.readabilityFolder)) {
							this.readabilityRow.setText(
									found == null ? this.readabilityFiles : filesText(this.readabilityFiles, found));
						}
					});
				}
				while (!walked.equals(this.readabilityFolder));
			}
			finally {
				this.readabilityWalking.set(false);
			}
		}, "DataFolderReadability").start();
	}

	private String filesText(final String files, final DataFolderCheck.Readability readability) {
		return readability.unreadable == 0 ? files
				: getString(R.string.options_files_unreadable, files, readability.unreadable);
	}

	private TextView infoRow(final LinearLayout rows, final int label, final String value, final boolean path) {
		return infoRow(rows, label, value, path, null);
	}

	private TextView infoRow(final LinearLayout rows, final int label, final String value, final boolean path,
			final String tip) {
		final LauncherBoard b = this.activity.board;
		final FrameLayout row = labelledRow(rows, label);
		tipMark(row, getString(label), b.rowH, tip);
		final TextView shown = text(value, b.body, this.activity.art.text());
		shown.setGravity(Gravity.CENTER_VERTICAL);
		// A long folder keeps its last parts visible.
		shown.setEllipsize(path ? TextUtils.TruncateAt.START : TextUtils.TruncateAt.END);
		place(row, shown, controlX(0), 0, b.contentW - b.controlX - b.pageFrame - 24, b.rowH);
		return shown;
	}

	/**
	 * The launcher reads its texts and the campaign lists in the game language, so the choice is read again from the
	 * configuration, with the glue strings made again when the language changed.
	 */
	private void chooseLanguage(final EngineSettings engine, final String language) {
		if (language.equals(engine.language())) {
			return;
		}
		engine.setLanguage(language);
		this.activity.reloadContent();
		this.activity.cache = SkinCache.forConfiguration(this.activity, this.activity.ini,
				this.activity.cache.reforged() ? SkinArt.REFORGED_SKIN : SkinArt.CLASSIC_SKIN);
		this.optionsTab = TAB_GAME_DATA;
		if (this.activity.cache.isCurrent()) {
			showOptions(TAB_GAME_DATA);
		}
		else {
			this.activity.afterPrep = LauncherActivity.PAGE_OPTIONS;
			this.activity.prepPage.showPrep();
		}
	}

	private void chooseSkin(final boolean reforged) {
		final String skin = reforged ? SkinArt.REFORGED_SKIN : SkinArt.CLASSIC_SKIN;
		this.activity.preferences.edit().putString(KEY_SKIN, skin).apply();
		this.activity.cache = SkinCache.forConfiguration(this.activity, this.activity.ini, skin);
		if (this.activity.cache.isCurrent()) {
			showOptions(TAB_GRAPHICS);
		}
		else {
			this.activity.afterPrep = LauncherActivity.PAGE_OPTIONS;
			this.activity.prepPage.showPrep();
		}
	}

	/** Re-check: the art is prepared again from the game data, as after a change of data. */
	private void recheck() {
		DataFolderCheck.forget(new File(this.activity.homePage.dataFolder()));
		this.activity.cache.invalidate();
		this.activity.afterPrep = LauncherActivity.PAGE_OPTIONS;
		this.optionsTab = TAB_GAME_DATA;
		this.activity.prepPage.showPrep();
	}
}
