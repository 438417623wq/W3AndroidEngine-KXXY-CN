package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.TouchLayout;

/** The editor of the touch layout is offered in the game's Options for the Hero Arena stick only. */
class GameOptionsLayoutEditorTest {
	@Test
	void onlyHeroArenaOffersTheEditor() {
		for (final TouchLayout layout : TouchLayout.values()) {
			assertEquals(layout == TouchLayout.HERO_ARENA, GameOptionsDialog.offersLayoutEditor(layout));
		}
	}

	@Test
	void onlyHeroArenaOffersTheMultiboardChoice() {
		for (final TouchLayout layout : TouchLayout.values()) {
			assertEquals(layout == TouchLayout.HERO_ARENA, GameOptionsDialog.offersMultiboardChoice(layout));
		}
	}
}
