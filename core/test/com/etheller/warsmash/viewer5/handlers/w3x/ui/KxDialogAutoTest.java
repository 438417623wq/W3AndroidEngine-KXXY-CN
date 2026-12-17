package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog.CScriptDialogButton;

class KxDialogAutoTest {
	@Test void eachGameReadsItsOwnAnswerAndNormalPlayHasNone() {
		String key = "warsmash.dialogAuto";
		String saved = System.getProperty(key);
		List<CScriptDialogButton> buttons = Arrays.asList(new CScriptDialogButton(null, null, "first", 0),
				new CScriptDialogButton(null, null, "常规模式", 0), new CScriptDialogButton(null, null, "last", 0));
		try {
			String[] choices = { "first", "last", "1", "常规", "99", "missing" };
			int[] expected = { 0, 2, 1, 1, 2, 0 };
			for (int i = 0; i < choices.length; i++) {
				System.setProperty(key, choices[i]);
				MeleeUIMessages test = new MeleeUIMessages(null);
				System.clearProperty(key);
				assertSame(buttons.get(expected[i]), test.autoAnswer(buttons));
				assertNull(new MeleeUIMessages(null).autoAnswer(buttons));
			}
		}
		finally {
			if (saved == null) System.clearProperty(key);
			else System.setProperty(key, saved);
		}
	}
}
