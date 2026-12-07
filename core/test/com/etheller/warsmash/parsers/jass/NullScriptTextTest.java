package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;

/**
 * A script string that was never assigned reaches the engine as null. The text and sound natives take it as an empty
 * text and path, as the original does, instead of ending the script thread.
 */
class NullScriptTextTest {
	@Test
	void nullTextShowsAsEmptyText() {
		final GameUI gameUI = TestObjects.allocate(GameUI.class);
		assertEquals("", gameUI.getDisplayedTrigStr(null));
		assertEquals("", gameUI.getDisplayedTrigStr(""));
		assertEquals("Hello", gameUI.getDisplayedTrigStr("Hello"));
	}

	@Test
	void nullSoundPathIsNotAKeyOfTheSoundFileCache() {
		final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
		TestObjects.set(viewer, "scriptSoundFiles", new ConcurrentHashMap<>());
		assertNull(viewer.cachedScriptSoundFile(null));
	}
}
