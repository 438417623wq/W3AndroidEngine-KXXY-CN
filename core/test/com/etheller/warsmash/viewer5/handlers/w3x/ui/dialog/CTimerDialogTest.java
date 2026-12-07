package com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class CTimerDialogTest {
	@Test
	public void trailingSpacesAreDropped() {
		assertEquals("Wave 1", CTimerDialog.withoutTrailingSpaces("Wave 1     "));
		assertEquals("Wave 1", CTimerDialog.withoutTrailingSpaces("Wave 1"));
		assertEquals("", CTimerDialog.withoutTrailingSpaces("   "));
		assertEquals("", CTimerDialog.withoutTrailingSpaces(""));
		assertEquals("A B", CTimerDialog.withoutTrailingSpaces("A B "));
	}

	@Test
	public void colorResetStaysAfterTheName() {
		assertEquals("|cffff0000Wave|r", CTimerDialog.withoutTrailingSpaces("|cffff0000Wave   |r"));
		assertEquals("|cffff0000Wave|r", CTimerDialog.withoutTrailingSpaces("|cffff0000Wave|r"));
	}
}
