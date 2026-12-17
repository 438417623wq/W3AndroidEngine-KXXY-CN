package com.etheller.warsmash.input.touch;

/**
 * How a finger or the pen is used on the world. Classic draws a selection box with a drag and gives the order when a
 * finger is held still, Double tap drags the camera with one finger and gives orders by a double tap, Smart drags the
 * camera and gives the order with a single tap.
 */
public enum TouchLayout {
	CLASSIC("Classic", "Classic", "Classic", "classic", false),
	DOUBLE_TAP("DoubleTap", "SingleFinger", "Double tap", "double_tap", false),
	SMART("Smart", "TapOrders", "Smart", "smart", false),
	/** Smart, and a ring under the left thumb that moves the camera, with the heroes of both teams along the top. */
	HERO_ARENA("HeroArena", "HeroArena", "Hero Arena", "hero_arena", true);

	/** The value warsmash.ini stores. */
	public final String iniValue;
	private final String olderIniValue;
	/** The name shown where no translation exists, and the suffix of the launcher text keys (options_layout_<key>). */
	public final String englishName;
	public final String textKey;
	/** Whether the scheme is still in testing: it is offered, and read from the file, only while experimental controls are on. */
	public final boolean experimental;

	/**
	 * A scheme is added here and nowhere else: the selectors of the launcher and of the game's Options list the
	 * constants, and take their names and tips from {@code options_layout_<textKey>} and its {@code _tip}.
	 *
	 * @param olderIniValue the name an earlier version stored, which is still read
	 * @param experimental whether the scheme is offered only while the experimental controls are on
	 */
	TouchLayout(final String iniValue, final String olderIniValue, final String englishName, final String textKey,
			final boolean experimental) {
		this.iniValue = iniValue;
		this.olderIniValue = olderIniValue;
		this.englishName = englishName;
		this.textKey = textKey;
		this.experimental = experimental;
	}

	/** Whether one finger on the world drags the camera and only draws a box after a hold. */
	public boolean oneFingerCamera() {
		return this != CLASSIC;
	}

	/** Whether a finger held still on the world gives the order, as a right click, the moment the hold is recognized. */
	public boolean longPressOrders() {
		return this == CLASSIC;
	}

	/** Whether a second tap soon after a first one, close to it, gives the order. */
	public boolean doubleTapOrders() {
		return this == DOUBLE_TAP;
	}

	/** Whether a tap on the world gives the order at once. */
	public boolean tapOrders() {
		return (this == SMART) || (this == HERO_ARENA);
	}

	/** The schemes a player can choose from, in the order of the selectors; the experimental ones only when allowed. */
	public static TouchLayout[] selectable(final boolean experimentalOn) {
		final TouchLayout[] all = values();
		int count = 0;
		for (final TouchLayout layout : all) {
			if (experimentalOn || !layout.experimental) {
				count++;
			}
		}
		final TouchLayout[] chosen = new TouchLayout[count];
		int at = 0;
		for (final TouchLayout layout : all) {
			if (experimentalOn || !layout.experimental) {
				chosen[at++] = layout;
			}
		}
		return chosen;
	}

	/** @return where the layout stands in the list a selector shows, or 0 when the list does not hold it */
	public static int indexOf(final TouchLayout[] list, final TouchLayout layout) {
		for (int i = 0; i < list.length; i++) {
			if (list[i] == layout) {
				return i;
			}
		}
		return 0;
	}

	/** The layout the file names; an experimental one is read as Smart while the experimental controls are off. */
	/** The layout a player who never chose one has: the one the Options show selected. */
	public static final TouchLayout DEFAULT = DOUBLE_TAP;

	public static TouchLayout parse(final String value, final TouchLayout fallback) {
		return parse(value, fallback, false);
	}

	public static TouchLayout parse(final String value, final TouchLayout fallback, final boolean experimentalOn) {
		if (value != null) {
			final String trimmed = value.trim();
			for (final TouchLayout layout : values()) {
				if (layout.iniValue.equalsIgnoreCase(trimmed) || layout.olderIniValue.equalsIgnoreCase(trimmed)) {
					return layout.experimental && !experimentalOn ? SMART : layout;
				}
			}
		}
		return fallback;
	}
}
