package com.etheller.warsmash.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;
import com.etheller.warsmash.WarsmashGdxMultiScreenGame.BackgroundTextures;
import com.etheller.warsmash.android.KxFeatures.Group;
import com.etheller.warsmash.android.KxFeatures.Item;
import com.etheller.warsmash.android.KxFeatures.Section;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.launcher.KxRuntime;
import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.LauncherLanguage;

import android.content.SharedPreferences;

import com.etheller.warsmash.launcher.CustomMods;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

public class KxFeaturesTest {
	@Test public void rpgEditorOptionsAndCampaignBug() {
		KxFeatures k = features();
		int count = 0;
		for (Item item : Item.values()) if (item.group == Group.RPG_LAYOUT) {
			assertTrue(k.enabled(item));
			count++;
		}
		assertEquals(8, count);
		k.set(Item.RPG_SINGLE, false);
		k.set(Item.RPG_EDITOR, false);
		assertFalse(features().enabled(Item.RPG_LOCK));
		assertTrue(features().enabled(Item.RPG_ICONS));
		k.set(Item.RPG_EDITOR, true);
		assertFalse(features().enabled(Item.RPG_SINGLE));
		assertTrue(features().enabled(Item.RPG_LOCK));
		k.set(Item.RPG, false);
		assertFalse(features().enabled(Item.RPG_ICONS));
		assertTrue(features().enabled(Item.LOL_EDITOR));
		assertEquals(Section.BUG, Group.CAMPAIGN_RETURN.section);
		assertEquals(Section.BUG, Group.CUSTOM_MAP_LOADING.section);
	}

	private final Map<String, Object> saved = new HashMap<>();

	private SharedPreferences preferences() {
		return (SharedPreferences) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { SharedPreferences.class, SharedPreferences.Editor.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getBoolean":
					case "getString":
						return this.saved.getOrDefault(args[0], args[1]);
					case "edit":
						return proxy;
					case "putBoolean":
					case "putString":
						this.saved.put((String) args[0], args[1]);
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
			if (g == Group.IMPORT || g == Group.RESUME || g.section == Section.BUG) assertEquals(0, count);
			else assertTrue(count > 0 && count <= 8);
		}
		assertEquals(Item.values().length, ids.size());
		for (Section section : Section.values()) {
			assertTrue(java.util.Arrays.stream(Group.values()).anyMatch(g -> g.section == section));
		}
	}

	@Test public void launcherDefaultsAndIndependentSwitchesSurviveReopen() {
		KxFeatures k = features();
		for (Item item : new Item[] { Item.GOLD_THEME, Item.FULL_SCENE, Item.DIALOG_AUTO }) {
			assertEquals(Section.LAUNCHER, item.group.section);
			assertTrue(k.enabled(item));
		}
		k.set(Item.DIALOG_AUTO, false);
		k.set(Section.LAUNCHER, false);
		assertFalse(features().enabled(Item.FULL_SCENE));
		assertTrue(features().enabled(Item.MAP_MANAGE));
		k.set(Section.LAUNCHER, true);
		assertFalse(features().enabled(Item.DIALOG_AUTO));
		assertTrue(features().enabled(Item.GOLD_THEME));
	}

	@Test public void chineseDefaultDoesNotReplaceAnExplicitLanguage() {
		assertEquals("zhCN", features().launcherLanguage());
		for (String code : LauncherLanguage.codes()) {
			preferences().edit().putString(LauncherLanguage.KEY, code).apply();
			assertEquals(code, features().launcherLanguage());
		}
		preferences().edit().putString(LauncherLanguage.KEY, "unknown").apply();
		assertEquals("zhCN", features().launcherLanguage());
	}

	@Test public void resumeChoiceSurvivesReopeningAndParentSwitches() {
		assertEquals(KxResume.SMART, features().resumeMode());
		for (KxResume mode : KxResume.values()) {
			features().setResumeMode(mode);
			features().set(Section.LAUNCHER, false);
			assertEquals(KxResume.UPSTREAM, features().resumeMode());
			features().set(Section.LAUNCHER, true);
			assertEquals(mode, features().resumeMode());
		}
	}

	@Test public void memoryPressureOverridesFastResume() {
		long threshold = 512L << 20, safe = threshold + (256L << 20);
		for (KxResume mode : KxResume.values()) {
			assertEquals(BackgroundTextures.RELEASE, mode.policy(true, false, safe, threshold));
			assertEquals(BackgroundTextures.RELEASE, mode.policy(false, false, threshold, threshold));
		}
		assertEquals(BackgroundTextures.RELEASE, KxResume.UPSTREAM.policy(false, false, safe, threshold));
		assertEquals(BackgroundTextures.RELEASE, KxResume.SMART.policy(false, true, safe, threshold));
		assertEquals(BackgroundTextures.RELEASE, KxResume.SMART.policy(false, false, safe - 1, threshold));
		assertEquals(BackgroundTextures.KEEP_RECENT, KxResume.SMART.policy(false, false, safe, threshold));
		assertEquals(BackgroundTextures.KEEP_ALL, KxResume.FAST.policy(false, false, safe - 1, threshold));
	}

	@Test public void backdropUsesTheWholeScreenWithoutScalingButtonsOutOfBounds() {
		for (int[] size : new int[][] { { 2400, 1080 }, { 2560, 1080 }, { 1920, 1080 }, { 2048, 1536 }, { 2160, 1080 } }) {
			LauncherBoard b = LauncherBoard.fullScreenDevice(size[0], size[1]);
			assertEquals(size[0], Math.round(b.width * b.scale));
			assertEquals(size[1], Math.round(b.height * b.scale));
			assertTrue(b.holderY + b.holderPitch * 6 + b.holderH <= b.height);
			assertTrue(b.contentX + b.contentW <= b.width);
			assertEquals(LauncherBoard.device(size[0], size[1]).scale, b.scale, 0f);
		}
	}

	@Test public void fullSceneCoversBothBoardsAndRailCanBeRestored() {
		for (boolean tablet : new boolean[] { false, true }) {
			LauncherBoard board = new LauncherBoard(tablet);
			KxFeatures k = features();
			k.set(Item.FULL_SCENE, true);
			for (String scene : new String[] { "mainmenu", "mainmenu_tft", "roc_human" }) {
				float[] visible = k.placement(scene, board, 16f / 9)
						.visible(0, 0, board.width, board.height)[1];
				org.junit.Assert.assertArrayEquals(new float[] { 0, 0, board.width, board.height }, visible, .01f);
			}
			k.set(Item.FULL_SCENE, false);
			assertTrue(k.placement("mainmenu", board, 1).x > 0);
		}
	}

	@Test public void onlyExplicitDirectMapTestsMayAnswerAndNormalStartsResetTheProperty() {
		KxFeatures k = features();
		String key = "warsmash.dialogAuto";
		String saved = System.getProperty(key);
		try {
			k.configureMapTest(false, "map.w3x", "常规");
			assertEquals("常规", System.getProperty(key));
			k.configureMapTest(true, "map.w3x", "last");
			org.junit.Assert.assertNull(System.getProperty(key));
			k.configureMapTest(false, null, "first");
			org.junit.Assert.assertNull(System.getProperty(key));
			k.configureMapTest(false, "map.w3x", "  ");
			org.junit.Assert.assertNull(System.getProperty(key));
			k.set(Item.DIALOG_AUTO, false);
			k.configureMapTest(false, "map.w3x", "1");
			org.junit.Assert.assertNull(System.getProperty(key));
		}
		finally {
			if (saved == null) System.clearProperty(key);
			else System.setProperty(key, saved);
		}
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
		assertFalse(k.chosen(Section.CONTENT));
		assertFalse(k.enabled(Item.ICONS));
		assertFalse(k.enabled(Item.MANAGER));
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
