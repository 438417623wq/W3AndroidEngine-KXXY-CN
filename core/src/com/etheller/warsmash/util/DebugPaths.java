package com.etheller.warsmash.util;

/**
 * The switch of the debug view of paths. It is a tool of test builds: a platform makes it available only for a build
 * made for testing (the Android app when it is debuggable, the desktop engine when the system property below names it),
 * and a build that never asks has no way to turn it on. While it is unavailable, the game's draw does one read of this
 * and nothing else.
 */
public final class DebugPaths {
	/** The desktop engine's system property: "on" draws the view, "dump" draws it and writes each new path to the log. */
	public static final String PROPERTY = "warsmash.debug.paths";

	private static volatile boolean available;
	private static volatile boolean on;
	private static volatile boolean dump;

	private DebugPaths() {
	}

	/** A platform that builds for testing: the Options menu then offers the switch. */
	public static void makeAvailable() {
		available = true;
	}

	/** The desktop engine: the system property both makes the view available and turns it on. */
	public static void fromProperty() {
		final String value = System.getProperty(PROPERTY);
		if ("on".equals(value) || "dump".equals(value)) {
			available = true;
			on = true;
			dump = "dump".equals(value);
		}
	}

	public static boolean isAvailable() {
		return available;
	}

	/** Whether the view is drawn now. */
	public static boolean isOn() {
		return on && available;
	}

	public static boolean isDump() {
		return dump && available;
	}

	/** The player's choice in the Options menu; has no effect while the view is unavailable. */
	public static void setOn(final boolean value) {
		on = value;
	}
}
