package com.etheller.warsmash.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;
import com.etheller.warsmash.android.KxFeatures.Group;
import com.etheller.warsmash.android.KxFeatures.Item;
import com.etheller.warsmash.android.KxFeatures.Section;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.launcher.KxRuntime;

import android.content.SharedPreferences;

import com.etheller.warsmash.launcher.CustomMods;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

public class KxFeaturesTest {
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

	private KxFeatures features() { return new KxFeatures(preferences(), preferences()); }

	@Test public void everyGroupIsReachableAndEveryPreferenceDistinct() {
		java.util.Set<String> ids = new java.util.HashSet<>();
		for (Group g : Group.values()) {
			int count = 0;
			for (Item i : Item.values()) if (i.group == g) {
				assertTrue(ids.add(i.key));
				count++;
			}
			assertTrue(count > 0 && count <= 8);
		}
		assertEquals(Item.values().length, ids.size());
		assertEquals(4, Section.values().length);
	}

	@Test public void modeFallbackDoesNotChangeSavedChoice() {
		KxFeatures k = features();
		for (ControlScheme sc : ControlScheme.values()) assertEquals(sc, k.resolve(sc));
		k.set(Item.RPG, false);
		assertEquals(ControlScheme.TOUCH, features().resolve(ControlScheme.RPG));
		assertEquals(ControlScheme.CUSTOM, features().resolve(ControlScheme.CUSTOM));
		k.set(Section.INPUT, false);
		assertEquals(ControlScheme.TOUCH, features().resolve(ControlScheme.CUSTOM));
		assertEquals(ControlScheme.MOUSE_KEYBOARD, k.resolve(ControlScheme.MOUSE_KEYBOARD));
		assertTrue(k.enabled(Item.HALL_BALL));
		k.set(Section.INPUT, true);
		assertFalse(features().permits(ControlScheme.RPG));
		assertTrue(features().permits(ControlScheme.CUSTOM));
	}

	@Test public void masterAndSectionMasksSurviveReopen() {
		KxFeatures k = features();
		k.set(Item.CAST, false);
		k.set(Item.MAP_STAR, false);
		k.set(Section.HALL, false);
		k.setMaster(false);
		for (Item item : Item.values()) assertFalse(features().enabled(item));
		k.setMaster(true);
		assertFalse(features().enabled(Item.CAST));
		assertTrue(features().enabled(Item.CAM_STAR));
		assertFalse(features().enabled(Item.MAP_STAR));
		assertFalse(features().enabled(Item.TUNNEL));
		assertTrue(features().chosen(Item.TUNNEL));
	}

	@Test public void dependenciesSuspendWithoutErasingValues() {
		KxFeatures k = features();
		k.set(Item.BALL, false);
		assertFalse(k.enabled(Item.TUCK));
		assertTrue(k.enabled(Item.KEYS));
		k.set(Item.BALL, true);
		assertTrue(k.enabled(Item.TUCK));
		k.set(Item.RPG, false);
		assertFalse(k.enabled(Item.CAST));
		assertTrue(k.enabled(Item.SHOP));
		k.set(Item.LOL, false);
		assertFalse(k.enabled(Item.SHOP));
		k.set(Item.TUNNEL, false);
		assertFalse(k.enabled(Item.HALL_BALL));
		assertFalse(k.enabled(Item.STATUS));
	}

	@Test public void compatibilityAndModsUseExistingKeysAndOnlyFilterLoadedCopy() {
		KxFeatures k = features();
		assertFalse(k.enabled(Item.MODS));
		assertFalse(k.enabled(Item.COMPAT));
		MapExtensions.setCompatEnabled(preferences(), true);
		MapExtensions.setModsEnabled(preferences(), true);
		k.set(Section.CONTENT, false);
		assertFalse(MapExtensions.modsEnabled(preferences()));
		assertFalse(MapExtensions.compatEnabled(preferences()));
		k.set(Section.CONTENT, true);
		assertTrue(MapExtensions.compatEnabled(preferences()));
		assertTrue(MapExtensions.modsEnabled(preferences()));
		k.set(Item.ASI, false);
		k.set(Item.OVERRIDE, false);
		DataTable ini = new DataTable(StringBundle.EMPTY);
		Element m = new Element(CustomMods.SECTION, ini);
		ini.put(CustomMods.SECTION, m);
		m.setField(CustomMods.KEY_ACTIVE, "icons.ASI|a.mpq|b.mix");
		m.setField(CustomMods.KEY_ORDER, "icons.ASI|b.mix|a.mpq");
		m.setField(CustomMods.KEY_OVERRIDE, "a.mpq");
		MapExtensions.applyMods(preferences(), ini);
		assertEquals("a.mpq|b.mix", m.getField(CustomMods.KEY_ACTIVE));
		assertEquals("icons.ASI|b.mix|a.mpq", m.getField(CustomMods.KEY_ORDER));
		assertEquals("", m.getField(CustomMods.KEY_OVERRIDE));
	}

	@Test public void gameSnapshotDoesNotOverwritePerModeLayoutOrCamera() {
		KxFeatures k = features();
		RtsOverlayState state = RtsOverlayState.get();
		float zoom = state.savedViewZoom();
		boolean bars = state.savedHealthBars(ControlScheme.RPG);
		try {
			state.setViewZoom(1.7f);
			state.setHealthBars(ControlScheme.RPG, true);
			k.set(Section.INPUT, false);
			k.installRuntime();
			assertFalse(state.healthBars(ControlScheme.RPG));
			assertTrue(state.savedHealthBars(ControlScheme.RPG));
			assertEquals(1f, state.viewZoom(), 0f);
			state.zoomBy(1.5f);
			assertEquals(1.7f, state.savedViewZoom(), 0f);
			assertFalse(KxRuntime.LOOT.enabled());
			assertTrue(KxRuntime.COLOR_WRAP.enabled());
			k.set(Section.INPUT, true);
			k.installRuntime();
			assertTrue(state.healthBars(ControlScheme.RPG));
			assertEquals(1.7f, state.viewZoom(), 0f);
			assertTrue(KxRuntime.LOOT.enabled());
		}
		finally {
			KxRuntime.install(java.util.EnumSet.allOf(KxRuntime.class));
			state.setViewZoom(zoom);
			state.setHealthBars(ControlScheme.RPG, bars);
		}
	}
}
