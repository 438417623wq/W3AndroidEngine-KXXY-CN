package com.etheller.warsmash.launcher;

import java.util.function.Function;

import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchLayout;

/** The tip of a control scheme choice in the options: what each hand movement does with it, one line each. */
public final class ControlTips {
	private static final String[][] MOUSE = { { "options_tip_left_click", "options_tip_tap_line" },
		{ "options_tip_right_click", "options_tip_order_line" }, { "options_tip_keyboard", "options_tip_keyboard_line" } };
	private static final String[][] TOUCH = { { "options_tip_tap", "options_tip_tap_line" },
		{ "options_tip_drag", "options_tip_drag_line" }, { null, "options_tip_order_line" },
		{ "options_tip_shift", "options_tip_shift_line" }, { "options_tip_two", "options_tip_two_line" },
		{ "options_tip_pinch", "options_tip_pinch_line" }, { "options_tip_minimap", "options_tip_minimap_line" },
		{ "options_tip_skip", "options_tip_skip_line" } };
	private static final String[][] RTS = { { "options_tip_rts_pan", "options_tip_rts_pan_line" },
		{ "options_tip_rts_hold", "options_tip_rts_hold_line" }, { "options_tip_tap", "options_tip_tap_line" },
		{ "options_tip_rts_keys", "options_tip_rts_keys_line" }, { "options_tip_two", "options_tip_two_line" },
		{ "options_tip_pinch", "options_tip_pinch_line" }, { "options_tip_minimap", "options_tip_minimap_line" } };

	/** The hold times a selection box may be set to, in milliseconds: a slider steps through these only. */
	public static int[] boxHoldSteps() {
		return new int[] { 100, 150, 200, 250, 300, 400, 500 };
	}

	private ControlTips() {
	}

	/** @return the index of the listed hold time nearest to the stored one */
	public static int boxHoldIndex(final long holdMs) {
		final int[] steps = boxHoldSteps();
		int best = 0;
		for (int i = 1; i < steps.length; i++) {
			if (Math.abs(steps[i] - holdMs) < Math.abs(steps[best] - holdMs)) {
				best = i;
			}
		}
		return best;
	}

	/**
	 * @param layout  with a one finger camera layout a drag on the ground moves the camera; with Smart a tap gives
	 *                the order and a hold selects, with Classic a hold gives it, otherwise a double tap gives it
	 * @param strings the launcher text of a string name
	 */
	public static String tip(final ControlScheme scheme, final TouchLayout layout,
			final Function<String, String> strings) {
		// The fork's own schemes say what they do in their own words; the layouts only describe the touch scheme.
		if (scheme == ControlScheme.MOBA) {
			return strings.apply("options_moba_note");
		}
		if (scheme == ControlScheme.RPG) {
			return strings.apply("options_rpg_note");
		}
		if (scheme == ControlScheme.AUTO_LR) {
			return strings.apply("options_auto_lr_note");
		}
		if (scheme == ControlScheme.RTS) {
			final StringBuilder rts = new StringBuilder(strings.apply("options_rts_note"));
			for (final String[] line : RTS) {
				final String gesture = line[0] != null ? line[0] : "options_style_hold";
				rts.append('\n').append(strings.apply(gesture)).append(" – ").append(strings.apply(line[1]));
			}
			return rts.toString();
		}
		final boolean mouse = scheme == ControlScheme.MOUSE_KEYBOARD;
		final StringBuilder tip = new StringBuilder(strings.apply(mouse ? "options_mouse_note" : "options_touch_note"));
		final boolean tapOrders = !mouse && layout.tapOrders();
		for (final String[] line : mouse ? MOUSE : TOUCH) {
			String gesture = line[0] != null ? line[0]
					: layout.longPressOrders() ? "options_tip_hold" : "options_style_double";
			String text = line[1];
			if (!mouse && "options_tip_drag_line".equals(text) && layout.oneFingerCamera()) {
				text = "options_tip_drag_camera_line";
			}
			if (tapOrders && "options_tip_tap_line".equals(text)) {
				text = layout == TouchLayout.HERO_ARENA ? "options_tip_tap_arena_line" : "options_tip_tap_orders_line";
			}
			else if (tapOrders && "options_tip_order_line".equals(text)) {
				gesture = "options_tip_hold";
				text = "options_tip_hold_select_line";
			}
			tip.append('\n').append(strings.apply(gesture)).append(" – ").append(strings.apply(text));
		}
		return tip.toString();
	}
}
