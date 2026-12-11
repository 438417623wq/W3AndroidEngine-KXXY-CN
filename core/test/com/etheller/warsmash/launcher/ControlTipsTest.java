package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchLayout;

class ControlTipsTest {
	@Test
	void theTouchTipNamesTheGestureThatGivesOrdersNow() {
		final String classic = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.CLASSIC, name -> "[" + name + "]");
		assertTrue(classic.contains("[options_tip_hold] – [options_tip_order_line]"), classic);
		final String doubleTap = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.DOUBLE_TAP, name -> "[" + name + "]");
		assertTrue(doubleTap.contains("[options_style_double] – [options_tip_order_line]"), doubleTap);
		assertEquals("[options_touch_note]", classic.split("\n")[0]);
		assertEquals(9, classic.split("\n").length);
		final String smart = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.SMART, name -> "[" + name + "]");
		assertTrue(smart.contains("[options_tip_hold] – [options_tip_hold_select_line]"), smart);
	}

	@Test
	void theMouseTipTellsTheClicksAndTheKeyboard() {
		final String tip = ControlTips.tip(ControlScheme.MOUSE_KEYBOARD, TouchLayout.SMART, name -> name);
		assertEquals("options_mouse_note\noptions_tip_left_click – options_tip_tap_line\n"
				+ "options_tip_right_click – options_tip_order_line\noptions_tip_keyboard – options_tip_keyboard_line",
				tip);
	}

	@Test
	void theCameraLayoutsChangeTheDragLine() {
		final String doubleTap = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.DOUBLE_TAP, name -> name);
		assertTrue(doubleTap.contains("options_tip_drag_camera_line"), doubleTap);
		final String classic = ControlTips.tip(ControlScheme.TOUCH, TouchLayout.CLASSIC, name -> name);
		assertTrue(classic.contains("options_tip_drag_line"), classic);
	}
	@Test
	void mobaTipDescribesItsOwnControlsForEitherTouchLayout() {
		assertEquals("options_moba_note", ControlTips.tip(ControlScheme.MOBA, TouchLayout.CLASSIC, name -> name));
		assertEquals("options_moba_note", ControlTips.tip(ControlScheme.MOBA, TouchLayout.SMART, name -> name));
	}

	@Test
	void rpgTipDescribesItsOwnControlsForEitherTouchLayout() {
		assertEquals("options_rpg_note", ControlTips.tip(ControlScheme.RPG, TouchLayout.CLASSIC, name -> name));
		assertEquals("options_rpg_note", ControlTips.tip(ControlScheme.RPG, TouchLayout.SMART, name -> name));
	}

}
