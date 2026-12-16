package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ArenaSettingsTest {
	private static ArenaSettings of(final String... keyValues) {
		final Map<String, String> stored = new HashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			stored.put(keyValues[i], keyValues[i + 1]);
		}
		return ArenaSettings.parse(key -> stored.getOrDefault(key, ""));
	}

	@Test
	void aFileThatSaysNothingKeepsTheSchemesOwnBehaviour() {
		final ArenaSettings defaults = ArenaSettings.DEFAULTS;
		for (final ArenaSetting setting : ArenaSetting.values()) {
			assertEquals(setting.fallback, defaults.value(setting), setting.key);
		}
		assertTrue(defaults.on(ArenaSetting.MINION_FOLLOW));
		assertTrue(defaults.on(ArenaSetting.CAMERA_FOLLOW));
		assertFalse(defaults.on(ArenaSetting.MULTIBOARD));
		assertEquals(1f, defaults.followScale(), 0f);
		assertEquals(0.15f, defaults.cameraSeconds(), 0f);
		assertEquals(1f, defaults.attackReachScale(), 0f);
		assertEquals(320, defaults.doubleTapMs());
		assertEquals(0.12f, defaults.stickDeadZone(), 0f);
	}

	@Test
	void checksReadOnAndOffInAnyCaseAndNumbersAsWholeValues() {
		final ArenaSettings settings = of("ArenaMinionFollow", "off", "ArenaMultiboard", "ON", "ArenaDoubleTapMs", "400",
				"ArenaStickDeadZone", "20");
		assertFalse(settings.on(ArenaSetting.MINION_FOLLOW));
		assertTrue(settings.on(ArenaSetting.MULTIBOARD));
		assertEquals(400, settings.value(ArenaSetting.DOUBLE_TAP_MS));
		assertEquals(0.2f, settings.stickDeadZone(), 1e-6f);
	}

	@Test
	void unreadableTextIsTheFallback() {
		final ArenaSettings settings = of("ArenaCameraFollow", "maybe", "ArenaFollowDistance", "far");
		assertTrue(settings.on(ArenaSetting.CAMERA_FOLLOW));
		assertEquals(100, settings.value(ArenaSetting.FOLLOW_DISTANCE));
	}

	@Test
	void numbersAreClampedAndPutOnTheirStep() {
		assertEquals(200, of("ArenaDoubleTapMs", "10").value(ArenaSetting.DOUBLE_TAP_MS));
		assertEquals(500, of("ArenaDoubleTapMs", "9000").value(ArenaSetting.DOUBLE_TAP_MS));
		assertEquals(340, of("ArenaDoubleTapMs", "333").value(ArenaSetting.DOUBLE_TAP_MS));
		assertEquals(0, of("ArenaStickDeadZone", "-5").value(ArenaSetting.STICK_DEAD_ZONE));
		assertEquals(30, of("ArenaStickDeadZone", "99").value(ArenaSetting.STICK_DEAD_ZONE));
		assertEquals(150, of("ArenaCameraSmoothMs", "149").value(ArenaSetting.CAMERA_SMOOTH_MS));
	}

	@Test
	void withChangesOneSettingAndLeavesTheOriginal() {
		final ArenaSettings before = ArenaSettings.DEFAULTS;
		final ArenaSettings after = before.with(ArenaSetting.DENY_BUTTON, 0).with(ArenaSetting.FOLLOW_DISTANCE, 1000);
		assertTrue(before.on(ArenaSetting.DENY_BUTTON));
		assertFalse(after.on(ArenaSetting.DENY_BUTTON));
		assertEquals(200, after.value(ArenaSetting.FOLLOW_DISTANCE));
		assertEquals(2f, after.followScale(), 0f);
		assertNotEquals(before, after);
		assertEquals(before, after.with(ArenaSetting.DENY_BUTTON, 5).with(ArenaSetting.FOLLOW_DISTANCE, 100));
	}

	@Test
	void aSettingIsActiveOnlyWhileItsMasterIsOn() {
		final ArenaSettings settings = ArenaSettings.DEFAULTS;
		assertTrue(settings.active(ArenaSetting.FOLLOW_CLONES));
		assertFalse(settings.with(ArenaSetting.MINION_FOLLOW, 0).active(ArenaSetting.FOLLOW_CLONES));
		assertFalse(settings.with(ArenaSetting.FOLLOW_CLONES, 0).active(ArenaSetting.FOLLOW_CLONES));
		assertTrue(settings.with(ArenaSetting.MINION_FOLLOW, 0).active(ArenaSetting.CAMERA_FOLLOW));
	}

	@Test
	void aSettingThatIsOffIsOffAfterTheRoundTripThroughTheFile() {
		ArenaSettings settings = ArenaSettings.DEFAULTS;
		final Map<String, String> stored = new HashMap<>();
		settings = settings.with(ArenaSetting.TARGET_MARKER, 0).with(ArenaSetting.ATTACK_REACH_PCT, 150);
		for (final ArenaSetting setting : ArenaSetting.values()) {
			stored.put(setting.key, setting.format(settings.value(setting)));
		}
		assertEquals(settings, ArenaSettings.parse(key -> stored.getOrDefault(key, "")));
	}
}
