package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ArenaTavernSideTest {
	private static final List<String> FORCES = Arrays.asList("The Sentinel", "The Scourge");

	@Test
	void aTavernNamedAfterASideBelongsToIt() {
		assertEquals(0, ArenaShopWindow.sideOfName(FORCES, "Agility (Sentinel - 1)"));
		assertEquals(1, ArenaShopWindow.sideOfName(FORCES, "Strength (Scourge - 2)"));
	}

	@Test
	void aTavernNamingNoSideOrBothBelongsToNone() {
		assertEquals(-1, ArenaShopWindow.sideOfName(FORCES, "Tavern"));
		assertEquals(-1, ArenaShopWindow.sideOfName(FORCES, "Sentinel and Scourge Tavern"));
		assertEquals(-1, ArenaShopWindow.sideOfName(FORCES, null));
	}
}
