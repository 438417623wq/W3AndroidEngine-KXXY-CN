package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MapLibraryTest {
	@Test
	void searchesChineseNamesAndFileNamesWithoutColorEscapes() {
		assertTrue(MapLibrary.matches("|cffff0000守卫剑阁|r", "Maps\\Custom\\JianGe-v2.w3x", " 守卫剑阁 "));
		assertTrue(MapLibrary.matches("守卫剑阁", "Maps/Custom/JianGe-v2.w3x", "jiange-V2"));
		assertFalse(MapLibrary.matches("守卫剑阁", "Maps/Custom/JianGe-v2.w3x", "ffff0000"));
		assertFalse(MapLibrary.matches("守卫剑阁", "Maps/Custom/JianGe-v2.w3x", "Custom"));
		assertTrue(MapLibrary.matches(null, "Maps/Custom/a.w3x", ""));
	}

	@Test
	void favoritesIdentifyFilesAndLibraryRatherThanMapTitle() {
		assertEquals(MapLibrary.favoriteKey("folder-a", "Maps/Custom/A.w3x"),
				MapLibrary.favoriteKey("folder-a", "maps\\custom\\a.w3x"));
		assertNotEquals(MapLibrary.favoriteKey("folder-a", "Maps/Custom/A.w3x"),
				MapLibrary.favoriteKey("folder-b", "Maps/Custom/A.w3x"));
		assertNotEquals(MapLibrary.favoriteKey("folder-a", "Maps/Custom/A.w3x"),
				MapLibrary.favoriteKey("folder-a", "Maps/Custom/B.w3x"));
	}
}
