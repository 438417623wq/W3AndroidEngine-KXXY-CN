package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** BlzFrameGetChild counts a button's children in the order of its definition, a replaced one keeping its place. */
class GlueButtonScriptChildrenTest {
	@Test
	void definitionFramesInOrder() {
		final GlueTextButtonFrame button = new GlueTextButtonFrame("Button", null);
		final UIFrame backdrop = new GlueButtonFrame("Backdrop", button);
		final UIFrame pushed = new GlueButtonFrame("Pushed", button);
		final UIFrame text = new GlueButtonFrame("Text", button);
		button.setControlBackdrop(backdrop);
		button.setControlPushedBackdrop(pushed);
		button.setButtonText(text);
		assertEquals(Arrays.asList(backdrop, pushed, text), button.getScriptChildren());

		final UIFrame newBackdrop = new GlueButtonFrame("NewBackdrop", button);
		button.setControlBackdrop(newBackdrop);
		assertEquals(Arrays.asList(newBackdrop, pushed, text), button.getScriptChildren());

		button.setControlPushedBackdrop(null);
		assertEquals(Arrays.asList(newBackdrop, text), button.getScriptChildren());
	}
}
