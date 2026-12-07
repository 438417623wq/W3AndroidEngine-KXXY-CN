package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class SkinArtRevisionTest {
	@Test
	void theRevisionIsSteadyForOneSetOfArtAndDiffersBetweenSkins() {
		assertEquals(SkinArt.revision(false), SkinArt.revision(false));
		assertEquals(SkinArt.revision(true), SkinArt.revision(true));
		assertNotEquals(SkinArt.revision(false), SkinArt.revision(true));
	}

	@Test
	void onlyTheReforgedSkinHasTheReadyMarks_theWinAndLossMarks() {
		assertEquals("webui" + BS + "ranked" + BS + "pm_icon_victory.png", path(true, SkinArt.READY_YES));
		assertEquals("webui" + BS + "ranked" + BS + "pm_icon_defeat.png", path(true, SkinArt.READY_NO));
		assertNull(path(false, SkinArt.READY_YES));
		assertNull(path(false, SkinArt.READY_NO));
	}

	@Test
	void aComputersPortraitIsTheRandomRacePictureOfEachSkin() {
		assertEquals("webui" + BS + "scorescreen" + BS + "random-hd.png", path(true, SkinArt.PORTRAIT_RANDOM));
		assertEquals("webui" + BS + "scorescreen" + BS + "random-hd2.png", path(false, SkinArt.PORTRAIT_RANDOM));
	}

	@Test
	void aClosedSeatShowsTheCancelButtonOfEachSkinsGraphics() {
		final String button = "ReplaceableTextures" + BS + "CommandButtons" + BS + "BTNCancel";
		assertEquals("_hd.w3mod" + BS + button, path(true, SkinArt.SLOT_CLOSED));
		assertEquals(button, path(false, SkinArt.SLOT_CLOSED));
	}

	private static final String BS = String.valueOf((char) 92);

	private static String path(final boolean reforged, final String name) {
		for (final SkinArt.Item item : SkinArt.items(reforged)) {
			if (item.name.equals(name)) {
				return item.path;
			}
		}
		return null;
	}
}
