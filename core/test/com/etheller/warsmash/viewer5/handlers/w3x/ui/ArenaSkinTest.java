package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Set;

import org.junit.jupiter.api.Test;

class ArenaSkinTest {
	private static final String FORSAKEN = "UI\\Widgets\\EscMenu\\Forsaken\\FK-Slider-Knob.dds";
	private static final String NIGHT_ELF = "UI\\Widgets\\EscMenu\\NightElf\\NightElf-Slider-Knob.dds";

	private static String knob(final Set<String> data, final boolean reforged) {
		return ArenaSkin.firstLoaded(data::contains, ArenaSkin.knobPaths(reforged)) == null ? null
				: ArenaSkin.firstLoaded(path -> data.contains(path) ? path : null, ArenaSkin.knobPaths(reforged));
	}

	@Test
	void dataWithTheForsakenKnobShowsIt() {
		final Set<String> reforgedData = Set.of(FORSAKEN, NIGHT_ELF);
		assertEquals(FORSAKEN, knob(reforgedData, true));
		assertEquals(FORSAKEN, knob(reforgedData, false));
	}

	@Test
	void dataOfOlderVersionsStillShowsAKnob() {
		final Set<String> olderData = Set.of(NIGHT_ELF);
		assertEquals(NIGHT_ELF, knob(olderData, true));
		assertEquals(NIGHT_ELF, knob(olderData, false));
		assertNotNull(knob(olderData, false));
	}
}
