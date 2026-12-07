package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class SkinChoiceTest {
	@Test
	void withoutAChoiceTheSkinFollowsTheData() {
		assertEquals(SkinArt.REFORGED_SKIN, SkinChoice.resolve(null, true));
		assertEquals(SkinArt.CLASSIC_SKIN, SkinChoice.resolve(null, false));
		assertEquals(SkinArt.CLASSIC_SKIN, SkinChoice.resolve("", false));
	}

	@Test
	void aClassicChoiceWinsOverReforgedData() {
		assertEquals(SkinArt.CLASSIC_SKIN, SkinChoice.resolve(SkinArt.CLASSIC_SKIN, true));
		assertEquals(SkinArt.CLASSIC_SKIN, SkinChoice.resolve(SkinArt.CLASSIC_SKIN, false));
	}

	@Test
	void aReforgedChoiceNeedsTheReforgedInterfaceInTheData() {
		assertEquals(SkinArt.REFORGED_SKIN, SkinChoice.resolve(SkinArt.REFORGED_SKIN, true));
		assertEquals(SkinArt.CLASSIC_SKIN, SkinChoice.resolve(SkinArt.REFORGED_SKIN, false));
	}

	@Test
	void onlyTheTwoSkinsCountAsChosen() {
		assertTrue(SkinChoice.isChosen(SkinArt.CLASSIC_SKIN));
		assertTrue(SkinChoice.isChosen(SkinArt.REFORGED_SKIN));
		assertFalse(SkinChoice.isChosen(null));
		assertFalse(SkinChoice.isChosen("auto"));
	}
}
