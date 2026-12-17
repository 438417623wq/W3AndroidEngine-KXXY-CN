package com.etheller.warsmash.android;

import android.content.SharedPreferences;

import com.etheller.warsmash.launcher.CustomMods;
import com.etheller.warsmash.launcher.LauncherKeys;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;

/** Both switches are opt-in, including when upgrading an installation with imported packs. */
final class MapExtensions {
	private MapExtensions() {
	}

	static boolean compatEnabled(final SharedPreferences preferences) {
		return new KxFeatures(preferences, preferences).enabled(KxFeatures.Item.COMPAT);
	}

	static void setCompatEnabled(final SharedPreferences preferences, final boolean enabled) {
		preferences.edit().putBoolean(LauncherKeys.KEY_MAP_COMPAT, enabled).apply();
	}

	static boolean modsEnabled(final SharedPreferences preferences) {
		return new KxFeatures(preferences, preferences).enabled(KxFeatures.Item.MODS);
	}

	static void setModsEnabled(final SharedPreferences preferences, final boolean enabled) {
		preferences.edit().putBoolean(LauncherKeys.KEY_EXTERNAL_MODS, enabled).apply();
	}

	/** Override only the in-memory master flag. Keep the pack list, order and overrides in the original INI. */
	static void applyMods(final SharedPreferences preferences, final DataTable ini) {
		final Element mods = ini.get(CustomMods.SECTION);
		if (mods != null) {
			final KxFeatures settings = new KxFeatures(preferences, preferences);
			final boolean active = settings.enabled(KxFeatures.Item.MODS);
			mods.setField(CustomMods.KEY_ENABLED, active ? "1" : "0");
			if (active && !settings.enabled(KxFeatures.Item.OVERRIDE)) {
				mods.setField(CustomMods.KEY_OVERRIDE, "");
			}
			if (active && !settings.enabled(KxFeatures.Item.ASI)) {
				final java.util.List<String> files = new java.util.ArrayList<>(CustomMods.parseNameList(mods.getField(CustomMods.KEY_ACTIVE)));
				files.removeIf(name -> name.toLowerCase(java.util.Locale.ROOT).endsWith(".asi"));
				mods.setField(CustomMods.KEY_ACTIVE, CustomMods.joinNameList(files));
			}
		}
	}
}
