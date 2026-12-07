package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.ImageUtils;

/**
 * A menu button on the bare game view needs a backing exactly where its skin's background lets the view through: the
 * Night Elf and Undead backgrounds are fully transparent, the Human one is partly so, the Orc and Forsaken ones solid.
 */
public class MenuButtonsBackingTest {
	private static ByteBuffer pixels(final int alpha, final int count) {
		final ByteBuffer buffer = ByteBuffer.allocate(count * 4);
		for (int i = 0; i < count; i++) {
			buffer.put(new byte[] { 26, 9, 0, (byte) alpha });
		}
		buffer.flip();
		return buffer;
	}

	@Test
	public void transparentBackgroundNeedsBacking() {
		assertFalse(MenuButtons.isSolid(ImageUtils.meanOpacity(pixels(0, 16), 16)));
	}

	@Test
	public void partlyTranslucentBackgroundNeedsBacking() {
		assertFalse(MenuButtons.isSolid(ImageUtils.meanOpacity(pixels(210, 16), 16)));
	}

	@Test
	public void solidBackgroundNeedsNone() {
		assertTrue(MenuButtons.isSolid(ImageUtils.meanOpacity(pixels(255, 16), 16)));
	}

	@Test
	public void meanOpacityIsTheMeanAlpha() {
		assertEquals(0.5f, ImageUtils.meanOpacity(pixels(128, 8), 8), 0.01f);
		assertEquals(1f, ImageUtils.meanOpacity(ByteBuffer.allocate(0), 0), 0f);
	}
}
