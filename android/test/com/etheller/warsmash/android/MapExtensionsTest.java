package com.etheller.warsmash.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import android.content.SharedPreferences;

import com.etheller.warsmash.launcher.CustomMods;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

public class MapExtensionsTest {
	private final Map<String, Boolean> saved = new HashMap<>();

	private SharedPreferences preferences() {
		return (SharedPreferences) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { SharedPreferences.class, SharedPreferences.Editor.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getBoolean":
						return this.saved.getOrDefault(args[0], (Boolean) args[1]);
					case "edit":
						return proxy;
					case "putBoolean":
						this.saved.put((String) args[0], (Boolean) args[1]);
						return proxy;
					case "apply":
						return null;
					default:
						throw new AssertionError(method);
					}
				});
	}

	@Test public void switchesAreOffUntilChosenAndSurviveReopeningIndependently() {
		new KxFeatures(preferences(), preferences()).set(KxFeatures.Section.CONTENT, true);
		assertFalse(MapExtensions.compatEnabled(preferences()));
		assertFalse(MapExtensions.modsEnabled(preferences()));
		MapExtensions.setCompatEnabled(preferences(), true);
		assertTrue(MapExtensions.compatEnabled(preferences()));
		assertFalse(MapExtensions.modsEnabled(preferences()));
		MapExtensions.setModsEnabled(preferences(), true);
		assertTrue(MapExtensions.modsEnabled(preferences()));
		assertTrue(MapExtensions.compatEnabled(preferences()));
		MapExtensions.setCompatEnabled(preferences(), false);
		assertFalse(MapExtensions.compatEnabled(preferences()));
		assertTrue(MapExtensions.modsEnabled(preferences()));
	}

	@Test public void oldAutoEnabledIniDoesNotMountPacksOrLoseTheSelection() {
		final DataTable ini = new DataTable(StringBundle.EMPTY);
		MapExtensions.applyMods(preferences(), ini);
		assertFalse(CustomMods.isEnabled(ini));
		final Element mods = new Element(CustomMods.SECTION, ini);
		ini.put(CustomMods.SECTION, mods);
		mods.setField(CustomMods.KEY_ENABLED, "1");
		mods.setField(CustomMods.KEY_ORDER, "a.mpq|b.mix");
		mods.setField(CustomMods.KEY_ACTIVE, "b.mix");
		mods.setField(CustomMods.KEY_OVERRIDE, "b.mix");
		MapExtensions.applyMods(preferences(), ini);
		assertFalse(CustomMods.isEnabled(ini));
		MapExtensions.setModsEnabled(preferences(), true);
		MapExtensions.applyMods(preferences(), ini);
		assertFalse(CustomMods.isEnabled(ini));
		new KxFeatures(preferences(), preferences()).set(KxFeatures.Section.CONTENT, true);
		MapExtensions.applyMods(preferences(), ini);
		assertTrue(CustomMods.isEnabled(ini));
		MapExtensions.setModsEnabled(preferences(), false);
		MapExtensions.applyMods(preferences(), ini);
		assertFalse(CustomMods.isEnabled(ini));
		assertEquals("a.mpq|b.mix", mods.getField(CustomMods.KEY_ORDER));
		assertEquals("b.mix", mods.getField(CustomMods.KEY_ACTIVE));
		assertEquals("b.mix", mods.getField(CustomMods.KEY_OVERRIDE));
	}
}
