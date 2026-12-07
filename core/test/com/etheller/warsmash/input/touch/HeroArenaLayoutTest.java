package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.launcher.EngineSettings;

class HeroArenaLayoutTest {
	@Test
	void theArenaIsOfferedOnlyWithTheExperimentalControlsOn() {
		assertArrayEquals(new TouchLayout[] { TouchLayout.CLASSIC, TouchLayout.DOUBLE_TAP, TouchLayout.SMART },
				TouchLayout.selectable(false));
		assertArrayEquals(TouchLayout.values(), TouchLayout.selectable(true));
		assertTrue(TouchLayout.HERO_ARENA.experimental);
		assertFalse(TouchLayout.SMART.experimental);
	}

	@Test
	void theIndexInTheListDoesNotDependOnTheOrdinal() {
		final TouchLayout[] shown = TouchLayout.selectable(false);
		assertEquals(2, TouchLayout.indexOf(shown, TouchLayout.SMART));
		assertEquals(0, TouchLayout.indexOf(shown, TouchLayout.HERO_ARENA), "a hidden scheme falls back to the first");
		assertEquals(3, TouchLayout.indexOf(TouchLayout.selectable(true), TouchLayout.HERO_ARENA));
	}

	@Test
	void aHiddenSchemeInTheFileIsReadAsSmartAndShownOnesAsTheyAre() {
		assertEquals(TouchLayout.SMART, TouchLayout.parse("HeroArena", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.SMART, TouchLayout.parse("HeroArena", TouchLayout.CLASSIC, false));
		assertEquals(TouchLayout.HERO_ARENA, TouchLayout.parse("heroarena", TouchLayout.CLASSIC, true));
		assertEquals(TouchLayout.CLASSIC, TouchLayout.parse("Classic", TouchLayout.SMART, false));
	}

	@Test
	void theArenaGivesOrdersByATapLikeSmart() {
		assertTrue(TouchLayout.HERO_ARENA.tapOrders());
		assertTrue(TouchLayout.SMART.tapOrders());
		assertFalse(TouchLayout.DOUBLE_TAP.tapOrders());
		assertFalse(TouchLayout.CLASSIC.tapOrders());
		assertTrue(TouchLayout.HERO_ARENA.oneFingerCamera());
	}

	@Test
	void theSettingsFileKeepsTheToggleAndTurnsOffTheSchemeWithIt(@TempDir final File folder) throws IOException {
		final File ini = new File(folder, "warsmash.ini");
		Files.write(ini.toPath(), "[Touch]\nTouchLayout=HeroArena\n".getBytes(StandardCharsets.UTF_8));
		final EngineSettings engine = new EngineSettings(folder, "p", ini);
		assertFalse(engine.experimentalControls());
		assertEquals(TouchLayout.SMART, engine.touchLayout());
		engine.setExperimentalControls(true);
		assertEquals(TouchLayout.HERO_ARENA, engine.touchLayout());
		assertEquals(TouchLayout.HERO_ARENA, new EngineSettings(folder, "p", ini).touchLayout());
		engine.setExperimentalControls(false);
		assertEquals("Smart", engine.touch("TouchLayout", ""));
		assertEquals(TouchLayout.SMART, new EngineSettings(folder, "p", ini).touchLayout());
	}
}
