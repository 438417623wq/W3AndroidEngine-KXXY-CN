package com.etheller.warsmash.launcher;

import java.util.EnumSet;

/** Per-game snapshot. No Android preferences or disk access on the input and render threads. */
public enum KxRuntime {
	ZOOM, PAN, STICK, DEADZONE, BARS, DAMAGE, HOLD, LOOT, SOUND, SHOP, COLOR_WRAP, EXACT_WRAP, RPG_ICONS;

	private static volatile EnumSet<KxRuntime> active = EnumSet.allOf(KxRuntime.class);

	public boolean enabled() { return active.contains(this); }

	public static void install(EnumSet<KxRuntime> features) { active = features.clone(); }
}
