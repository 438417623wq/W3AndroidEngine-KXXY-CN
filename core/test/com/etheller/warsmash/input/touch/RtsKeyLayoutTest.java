package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;

class RtsKeyLayoutTest {
	@Test
	void defaultLayoutHasTheLeftRightKeyAndShift() {
		final RtsKeyLayout layout = RtsKeyLayout.defaultLayout();
		boolean hasToggle = false;
		boolean hasShift = false;
		for (final RtsKeyBinding key : layout.keys()) {
			assertTrue((key.x > 0) && (key.x < 1), "x stays on screen");
			assertTrue((key.y > 0) && (key.y < 1), "y stays on screen");
			assertTrue(key.sizeDp >= 20, "a key stays big enough to press");
			hasToggle |= RtsKeyBinding.TOGGLE_LR.equals(key.action);
			hasShift |= RtsKeyBinding.SHIFT.equals(key.action);
		}
		assertTrue(hasToggle);
		assertTrue(hasShift);
	}

	@Test
	void layoutSurvivesTheJsonRoundTrip() {
		final RtsKeyLayout layout = new RtsKeyLayout();
		layout.add(new RtsKeyBinding("a", "Q", RtsKeyBinding.KEY_PREFIX + "Q", 0.25f, 0.75f, 44, false));
		layout.add(new RtsKeyBinding("b", "L/R", RtsKeyBinding.TOGGLE_LR, 0.9f, 0.4f, 54, false));
		layout.add(new RtsKeyBinding("c", "Shift", RtsKeyBinding.SHIFT, 0.8f, 0.4f, 46, true));
		final RtsKeyLayout back = RtsKeyLayout.fromJson(layout.toJson(), RtsKeyLayout.defaultLayout());
		assertEquals(3, back.keys().size());
		final RtsKeyBinding a = back.byId("a");
		assertNotNull(a);
		assertEquals(0.25f, a.x, 0.0001f);
		assertEquals(0.75f, a.y, 0.0001f);
		assertEquals(44f, a.sizeDp, 0.0001f);
		assertEquals(RtsKeyBinding.KEY_PREFIX + "Q", a.action);
		assertTrue(back.byId("c").hold);
	}

	@Test
	void brokenTextFallsBackToTheGivenLayout() {
		final RtsKeyLayout fallback = RtsKeyLayout.defaultLayout();
		assertSame(fallback, RtsKeyLayout.fromJson("{not json", fallback));
		assertSame(fallback, RtsKeyLayout.fromJson("", fallback));
		assertSame(fallback, RtsKeyLayout.fromJson("{\"keys\":[]}", fallback));
	}

	@Test
	void keysMapToLibGdxCodes() {
		assertEquals(Input.Keys.Q, RtsKeyBinding.keyCode(RtsKeyBinding.KEY_PREFIX + "Q"));
		assertEquals(Input.Keys.NUM_3, RtsKeyBinding.keyCode(RtsKeyBinding.KEY_PREFIX + "3"));
		assertEquals(Input.Keys.NUM_0, RtsKeyBinding.keyCode(RtsKeyBinding.KEY_PREFIX + "0"));
		assertEquals(Input.Keys.NUM_2, RtsKeyBinding.keyCode(RtsKeyBinding.GROUP_PREFIX + "2"));
		assertEquals(Input.Keys.NUM_0, RtsKeyBinding.keyCode(RtsKeyBinding.GROUP_PREFIX + "0"));
		assertEquals(Input.Keys.TAB, RtsKeyBinding.keyCode(RtsKeyBinding.KEY_PREFIX + "tab"));
		assertEquals(Input.Keys.F5, RtsKeyBinding.keyCode(RtsKeyBinding.KEY_PREFIX + "F5"));
		assertEquals(Input.Keys.SHIFT_LEFT, RtsKeyBinding.keyCode(RtsKeyBinding.SHIFT));
		assertEquals(0, RtsKeyBinding.keyCode(RtsKeyBinding.MOUSE_LEFT));
		assertEquals(0, RtsKeyBinding.keyCode("KEY:nonsense"));
	}
}
