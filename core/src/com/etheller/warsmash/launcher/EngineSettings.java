package com.etheller.warsmash.launcher;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.etheller.warsmash.datasources.GameLanguage;
import com.etheller.warsmash.datasources.GraphicsSettings;
import com.etheller.warsmash.input.touch.ArenaSetting;
import com.etheller.warsmash.input.touch.ArenaSettings;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.PenButton;
import com.etheller.warsmash.input.touch.TouchHudLayout;
import com.etheller.warsmash.input.touch.TouchLayout;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.input.touch.TouchStyle;

/**
 * The engine's own settings as the launcher's Options page changes them, kept where the engine reads them: the Options
 * menu values in Options.dat of the current profile (the file and format of GameOptions, below Gdx.files.local), and
 * the touch thresholds and the in-game graphics in the [Touch] and [Graphics] sections of warsmash.ini, the game
 * language in [Language] and the player's content folder in [CustomContent].
 */
public class EngineSettings {
	private static final String TOUCH = "Touch";
	/** The sections the launcher writes, which a new configuration for other game data keeps. */
	private static final String[] OWN_SECTIONS = { TOUCH, GraphicsSettings.SECTION, CustomContent.SECTION,
			CustomMods.SECTION, GameLanguage.SECTION };

	private final File options;
	private final File ini;
	private final Map<String, Integer> values = new LinkedHashMap<>();

	/**
	 * @param saves   the engine's Save folder
	 * @param profile the current profile, whose Options.dat the engine reads
	 * @param ini     the engine configuration
	 */
	public EngineSettings(final File saves, final String profile, final File ini) {
		this.options = new File(Profiles.folder(saves, profile), "Options.dat");
		this.ini = ini;
		read();
	}

	private void read() {
		if (!this.options.isFile()) {
			return;
		}
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(this.options)))) {
			final int count = in.readInt();
			for (int i = 0; i < count; i++) {
				final String key = in.readUTF();
				this.values.put(key, in.readInt());
			}
		}
		catch (final IOException e) {
			LauncherLog.w("Unable to read " + this.options, e);
		}
	}

	/** Whether the engine runs on a phone or tablet, where some defaults spare the GPU. */
	public boolean mobile() {
		return false;
	}

	/** Defaults are the engine's own, for a value the player never set. */
	public int number(final String key, final int fallback) {
		final Integer value = this.values.get(key);
		return value == null ? fallback : value;
	}

	public boolean flag(final String key, final boolean fallback) {
		final Integer value = this.values.get(key);
		return value == null ? fallback : value != 0;
	}

	public void setNumber(final String key, final int value) {
		this.values.put(key, value);
		save();
	}

	public void setFlag(final String key, final boolean value) {
		setNumber(key, value ? 1 : 0);
	}

	/** Written beside the file first, as the engine does, so that a full disk cannot take the old settings. */
	private void save() {
		final File partial = partialOf(this.options);
		try {
			this.options.getParentFile().mkdirs();
			try (DataOutputStream out = new DataOutputStream(
					new BufferedOutputStream(new FileOutputStream(partial)))) {
				out.writeInt(this.values.size());
				for (final Map.Entry<String, Integer> entry : this.values.entrySet()) {
					out.writeUTF(entry.getKey());
					out.writeInt(entry.getValue());
				}
			}
			replace(partial, this.options);
		}
		catch (final IOException e) {
			LauncherLog.e("Unable to write " + this.options, e);
			partial.delete();
		}
	}

	/** A [Touch] value of warsmash.ini, or the fallback when the file leaves it out. */
	public String touch(final String key, final String fallback) {
		return iniValue(TOUCH, key, fallback);
	}

	/** Sets a [Touch] value of warsmash.ini, adding the section if the file has none. */
	public void setTouch(final String key, final String value) {
		setIniValue(TOUCH, key, value);
	}

	/** @param platformScheme what the platform plays with when the file names no scheme */
	public ControlScheme controlScheme(final ControlScheme platformScheme) {
		final String named = touch("ControlScheme", "");
		if (named.isEmpty() && "Off".equalsIgnoreCase(touch("TouchControls", ""))) {
			return ControlScheme.MOUSE_KEYBOARD;
		}
		final ControlScheme scheme = ControlScheme.parse(named, platformScheme);
		if (ControlScheme.isLegacyMoba(named)) {
			setControlScheme(scheme);
		}
		return scheme;
	}

	public void setControlScheme(final ControlScheme scheme) {
		setTouch("ControlScheme", scheme.iniValue);
	}

	public TouchLayout touchLayout() {
		return TouchLayout.parse(touch("TouchLayout", ""), TouchLayout.DEFAULT, experimentalControls());
	}

	/** Whether the controls still in testing are offered ([Touch] ExperimentalControls). */
	public boolean experimentalControls() {
		return "On".equalsIgnoreCase(touch("ExperimentalControls", ""));
	}

	/** Turning them off puts a player of an experimental scheme back on Smart, so the game never starts on a hidden one. */
	public void setExperimentalControls(final boolean on) {
		setTouch("ExperimentalControls", on ? "On" : "Off");
		if (!on) {
			final TouchLayout stored = TouchLayout.parse(touch("TouchLayout", ""), TouchLayout.CLASSIC, true);
			if (stored.experimental) {
				setTouchLayout(TouchLayout.SMART);
			}
		}
	}

	public void setTouchLayout(final TouchLayout layout) {
		setTouch("TouchLayout", layout.iniValue);
	}

	/** How a touch becomes an order ([Touch] TouchStyle); the four-scheme fork keeps this beside the layout. */
	public TouchStyle touchStyle() {
		// TouchScheme is the name the older builds wrote it under, and DoubleTap is what they meant when neither key
		// was there: an update keeps the way a touch gives an order unless the player changes it.
		final String style = touch("TouchStyle", "");
		return TouchStyle.parse(style.isEmpty() ? touch("TouchScheme", "") : style, TouchStyle.DOUBLE_TAP);
	}

	public void setTouchStyle(final TouchStyle style) {
		setTouch("TouchStyle", style.iniValue);
	}

	/** What the pen's side button does ([Touch] PenButton). */
	public PenButton penButton() {
		return PenButton.parse(touch("PenButton", ""), PenButton.SHIFT);
	}

	public void setPenButton(final PenButton penButton) {
		setTouch("PenButton", penButton.iniValue);
	}

	/** Whether the Hero Arena scheme shows the multiboards ([Touch] ArenaMultiboard); off when the file leaves it out. */
	public boolean arenaMultiboard() {
		return "On".equalsIgnoreCase(touch("ArenaMultiboard", ""));
	}

	public void setArenaMultiboard(final boolean shown) {
		setArena(ArenaSetting.MULTIBOARD, shown ? 1 : 0);
	}

	/** The Hero Arena scheme's settings as stored, with the scheme's own behaviour for those never set. */
	public ArenaSettings arenaSettings() {
		return ArenaSettings.parse(key -> touch(key, ""));
	}

	public int arena(final ArenaSetting setting) {
		return setting.parse(touch(setting.key, ""));
	}

	public void setArena(final ArenaSetting setting, final int value) {
		setTouch(setting.key, setting.format(value));
	}

	/** How long a finger rests before moving it draws a selection box, in milliseconds. */
	public long boxHoldMs() {
		try {
			return Long.parseLong(touch("BoxHoldMs", "").trim());
		}
		catch (final NumberFormatException e) {
			return TouchSettings.DEFAULT_BOX_HOLD_MS;
		}
	}

	/** The game interface's size in percent, from 100 to the most the engine draws; steps of {@link TouchSettings#HUD_STEP_PERCENT}. */
	public int hudScalePercent() {
		int percent;
		try {
			percent = Math.round(Float.parseFloat(touch("HudScale", "1").trim()) * 100);
		}
		catch (final NumberFormatException e) {
			percent = TouchSettings.MIN_HUD_PERCENT;
		}
		return Math.max(TouchSettings.MIN_HUD_PERCENT, Math.min(Math.round(TouchSettings.MAX_HUD_SCALE * 100), percent));
	}

	public void setHudScalePercent(final int percent) {
		setTouch("HudScale", Float.toString(percent / 100f));
	}

	/** Where the touch buttons of the game interface sit, as the editor left them. */
	public TouchHudLayout touchHudLayout() {
		return TouchHudLayout.parse(touch("HudLayout", ""));
	}

	/** Stores the layout for the next game and puts it in force in this process. */
	public void setTouchHudLayout(final TouchHudLayout layout) {
		setTouch("HudLayout", layout.toIni());
		TouchHudLayout.install(layout);
	}

	/** How far from a unit a tap still takes it, in dp; 0 turns the tap magnet off. */
	public int magnetTapDp() {
		int dp;
		try {
			dp = Math.round(Float.parseFloat(touch("MagnetTapDp", "").trim()));
		}
		catch (final NumberFormatException e) {
			dp = Math.round(TouchSettings.DEFAULT_MAGNET_TAP_DP);
		}
		return Math.max(0, Math.min(TouchSettings.MAX_MAGNET_TAP_DP, dp));
	}

	public void setMagnetTapDp(final int dp) {
		setTouch("MagnetTapDp", Integer.toString(dp));
	}

	/** A [Graphics] value of warsmash.ini, or the fallback when the file leaves it out. */
	public String graphics(final String key, final String fallback) {
		return iniValue(GraphicsSettings.SECTION, key, fallback);
	}

	public void setGraphics(final String key, final String value) {
		setIniValue(GraphicsSettings.SECTION, key, value);
	}

	/** The game language warsmash.ini chooses, empty when it leaves the choice to the data. */
	public String language() {
		return GameLanguage.canonical(iniValue(GameLanguage.SECTION, GameLanguage.KEY_LOCALE, ""));
	}

	public void setLanguage(final String locale) {
		setIniValue(GameLanguage.SECTION, GameLanguage.KEY_LOCALE, GameLanguage.canonical(locale));
	}

	/** The player's content folder, or null when none is chosen. */
	public File customFolder() {
		return CustomContent.parse(iniValue(CustomContent.SECTION, CustomContent.KEY_FOLDER, ""));
	}

	/** Names the content folder in warsmash.ini; null leaves none. */
	public void setCustomFolder(final File folder) {
		setIniValue(CustomContent.SECTION, CustomContent.KEY_FOLDER, folder == null ? "" : folder.getAbsolutePath());
	}

	/** Whether external MPQ/MIX mod packs are enabled in warsmash.ini [Mods]. */
	public boolean modsEnabled() {
		final String raw = iniValue(CustomMods.SECTION, CustomMods.KEY_ENABLED, "0").trim();
		return "1".equals(raw) || "true".equalsIgnoreCase(raw);
	}

	public void setModsEnabled(final boolean enabled) {
		setIniValue(CustomMods.SECTION, CustomMods.KEY_ENABLED, enabled ? "1" : "0");
	}

	/** Load order of external mod pack filenames. */
	public List<String> modsOrder() {
		return CustomMods.parseNameList(iniValue(CustomMods.SECTION, CustomMods.KEY_ORDER, ""));
	}

	public void setModsOrder(final List<String> names) {
		setIniValue(CustomMods.SECTION, CustomMods.KEY_ORDER, CustomMods.joinNameList(names));
	}

	/** Enabled external mod pack filenames. */
	public List<String> modsActive() {
		return CustomMods.parseNameList(iniValue(CustomMods.SECTION, CustomMods.KEY_ACTIVE, ""));
	}

	public void setModsActive(final List<String> names) {
		setIniValue(CustomMods.SECTION, CustomMods.KEY_ACTIVE, CustomMods.joinNameList(names));
	}

	/** External mod pack filenames configured to override map-imported resources (priority > 16). */
	public List<String> modsOverrideMap() {
		return CustomMods.parseNameList(iniValue(CustomMods.SECTION, CustomMods.KEY_OVERRIDE, ""));
	}

	public void setModsOverrideMap(final List<String> names) {
		setIniValue(CustomMods.SECTION, CustomMods.KEY_OVERRIDE, CustomMods.joinNameList(names));
	}

	private String iniValue(final String name, final String key, final String fallback) {
		String section = null;
		for (final String line : iniLines()) {
			final String trimmed = line.trim();
			if (trimmed.startsWith("[")) {
				section = trimmed;
			}
			else if (isSection(section, name) && trimmed.startsWith(key + "=")) {
				return trimmed.substring(key.length() + 1).trim();
			}
		}
		return fallback;
	}

	private void setIniValue(final String name, final String key, final String value) {
		final List<String> lines = iniLines();
		int section = -1;
		int end = lines.size();
		for (int i = 0; i < lines.size(); i++) {
			final String trimmed = lines.get(i).trim();
			if (trimmed.startsWith("[")) {
				if (section >= 0) {
					end = i;
					break;
				}
				if (isSection(trimmed, name)) {
					section = i;
				}
			}
		}
		final String entry = key + "=" + value;
		if (section < 0) {
			lines.add("");
			lines.add("[" + name + "]");
			lines.add(entry);
		}
		else {
			boolean replaced = false;
			for (int i = section + 1; i < end; i++) {
				if (lines.get(i).trim().startsWith(key + "=")) {
					lines.set(i, entry);
					replaced = true;
				}
			}
			if (!replaced) {
				int at = end;
				while ((at > (section + 1)) && lines.get(at - 1).trim().isEmpty()) {
					at--;
				}
				lines.add(at, entry);
			}
		}
		final File partial = partialOf(this.ini);
		try {
			Files.write(partial.toPath(), lines, StandardCharsets.UTF_8);
			replace(partial, this.ini);
		}
		catch (final IOException e) {
			LauncherLog.e("Unable to write " + this.ini, e);
			partial.delete();
		}
	}

	/**
	 * A name of its own for every write: the engine and other launcher pages write beside the same files, and a shared
	 * temporary name lets two writers overwrite each other's half-written data before the rename.
	 */
	static File partialOf(final File target) {
		return new File(target.getAbsoluteFile().getParentFile(),
				target.getName() + "." + Thread.currentThread().getId() + "." + System.nanoTime() + ".part");
	}

	/** File.renameTo does not replace an existing file on Windows, which would lose every change after the first. */
	private static void replace(final File partial, final File target) throws IOException {
		Files.move(partial.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}

	private static boolean isSection(final String header, final String name) {
		return (header != null) && header.toLowerCase(Locale.ROOT).equals("[" + name.toLowerCase(Locale.ROOT) + "]");
	}

	private static boolean isOwnSection(final String header) {
		for (final String name : OWN_SECTIONS) {
			if (isSection(header, name)) {
				return true;
			}
		}
		return false;
	}

	private List<String> iniLines() {
		try {
			return new ArrayList<>(Files.readAllLines(this.ini.toPath(), StandardCharsets.UTF_8));
		}
		catch (final IOException e) {
			LauncherLog.w("Unable to read " + this.ini, e);
			return new ArrayList<>();
		}
	}

	/** The [Touch] and [Graphics] sections of an engine configuration, so that a new configuration can keep them. */
	public static String ownSections(final File ini) {
		if (!ini.isFile()) {
			return "";
		}
		final StringBuilder section = new StringBuilder();
		boolean inside = false;
		try {
			for (final String line : Files.readAllLines(ini.toPath(), StandardCharsets.UTF_8)) {
				final String trimmed = line.trim();
				if (trimmed.startsWith("[")) {
					inside = isOwnSection(trimmed);
				}
				if (inside && !trimmed.isEmpty()) {
					section.append(line).append('\n');
				}
			}
		}
		catch (final IOException e) {
			LauncherLog.w("Unable to read " + ini, e);
			return "";
		}
		return section.toString();
	}
}
