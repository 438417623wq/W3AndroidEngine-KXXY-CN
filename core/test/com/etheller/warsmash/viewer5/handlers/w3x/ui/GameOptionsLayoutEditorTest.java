package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.TouchLayout;
import com.etheller.warsmash.input.touch.ControlScheme;

/** The editor of the touch layout is offered in the game's Options for the Hero Arena stick only. */
class GameOptionsLayoutEditorTest {
	@Test
	void onlyHeroArenaOffersTheEditor() {
		for (final ControlScheme scheme : ControlScheme.values()) {
			for (final TouchLayout layout : TouchLayout.values()) {
				assertEquals((scheme == ControlScheme.TOUCH) && (layout == TouchLayout.HERO_ARENA),
						GameOptionsDialog.offersLayoutEditor(scheme, layout), scheme + " / " + layout);
			}
		}
	}

	@Test
	void onlyHeroArenaOffersTheMultiboardChoice() {
		for (final ControlScheme scheme : ControlScheme.values()) {
			for (final TouchLayout layout : TouchLayout.values()) {
				assertEquals((scheme == ControlScheme.TOUCH) && (layout == TouchLayout.HERO_ARENA),
						GameOptionsDialog.offersMultiboardChoice(scheme, layout), scheme + " / " + layout);
			}
		}
	}
}
