package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RpgHealthBarPaletteTest {
	@Test
	void returnsConfiguredColorsAtHealthStops() {
		assertEquals(0xFFFF0000, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0f));
		assertEquals(0xFFFFFF00, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0.5f));
		assertEquals(0xFF00FF00, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 1f));
	}

	@Test
	void interpolatesAndClampsHealthFraction() {
		assertEquals(0xFFFF8000, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0.25f));
		assertEquals(0xFFFF0000, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, -1f));
		assertEquals(0xFF00FF00, RpgHealthBarPalette.colorAt(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 2f));
	}

	@Test
	void classifiesOnlyTheDrivenUnitAsOwnAndUsesAttackRelationsForOthers() {
		assertEquals(RpgHealthBarPalette.OWN,
				RpgHealthBarPalette.groupForOwner(2, 2, true, false, false, false));
		assertEquals(RpgHealthBarPalette.NEUTRAL,
				RpgHealthBarPalette.groupForOwner(3, 2, false, false, false, true));
		assertEquals(RpgHealthBarPalette.NEUTRAL,
				RpgHealthBarPalette.groupForOwner(14, 2, false, true, false, false));
		assertEquals(RpgHealthBarPalette.ENEMY,
				RpgHealthBarPalette.groupForOwner(14, 2, false, true, true, false));
		assertEquals(RpgHealthBarPalette.ENEMY,
				RpgHealthBarPalette.groupForOwner(5, 2, false, false, false, false));
	}

	@Test
	void targetPanelGroupHasDefaultCrimsonPaletteAndInterpolates() {
		assertEquals(4, RpgHealthBarPalette.GROUP_COUNT);
		final int[] defaults = RpgHealthBarPalette.DEFAULTS[RpgHealthBarPalette.TARGET_PANEL];
		assertEquals(defaults[RpgHealthBarPalette.LOW],
				RpgHealthBarPalette.colorAt(defaults[0], defaults[1], defaults[2], 0f));
		assertEquals(defaults[RpgHealthBarPalette.MID],
				RpgHealthBarPalette.colorAt(defaults[0], defaults[1], defaults[2], 0.5f));
		assertEquals(defaults[RpgHealthBarPalette.HIGH],
				RpgHealthBarPalette.colorAt(defaults[0], defaults[1], defaults[2], 1f));
	}
}
