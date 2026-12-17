package com.etheller.warsmash.input.touch;

import java.util.Locale;

/**
 * Where the touch buttons of the game interface sit: the control group column, Shift, the idle worker button and the
 * hero buttons. Each can be moved and resized, and the whole set can be mirrored to the other side of the screen.
 * Lengths are in the units of the interface's 4:3 design (0.8 across, 0.6 high), which are the same size sideways and
 * upwards, so a layout means the same on every screen shape. Under the mouse scheme nothing here applies.
 */
public final class TouchHudLayout {
	public enum Element {
		GROUPS('G', true, true, true, true, MIN_SCALE, MAX_SCALE), SHIFT('S', false, false, false, true, MIN_SCALE, MAX_SCALE),
		IDLE('I', false, false, false, true, MIN_SCALE, MAX_SCALE), HEROES('H', false, true, true, true, MIN_SCALE, MAX_SCALE),
		/** The Hero Arena stick: it keeps its side when the others are mirrored and can only grow from its usual size. */
		STICK('T', false, false, false, false, 1f, STICK_MAX_SCALE),
		/**
		 * The round buttons of the Hero Arena console, Attack and the spells, moved and sized as one block. It stands on
		 * the screen's bottom edge, where no console is, and keeps its side when the others are mirrored.
		 */
		ABILITIES('A', true, false, false, false, ABILITIES_MIN_SCALE, ABILITIES_MAX_SCALE);

		public final char key;
		/** The corner of the element that stays put when it is resized, which is the one at its screen edge. */
		public final boolean anchorRight;
		public final boolean anchorTop;
		/** Whether the size follows the height of the element (tall ones) or its width. */
		public final boolean bySpan;
		/** Whether mirroring the layout moves the element to the other side. */
		public final boolean mirrors;
		public final float minScale;
		public final float maxScale;

		Element(final char key, final boolean anchorRight, final boolean anchorTop, final boolean bySpan,
				final boolean mirrors, final float minScale, final float maxScale) {
			this.mirrors = mirrors;
			this.minScale = minScale;
			this.maxScale = maxScale;
			this.key = key;
			this.anchorRight = anchorRight;
			this.anchorTop = anchorTop;
			this.bySpan = bySpan;
		}

		static Element of(final char key) {
			for (final Element element : values()) {
				if (element.key == key) {
					return element;
				}
			}
			return null;
		}
	}

	public static final float MIN_SCALE = 0.6f;
	public static final float MAX_SCALE = 1.6f;
	public static final float STICK_MAX_SCALE = 2.2f;
	public static final float ABILITIES_MIN_SCALE = 0.7f;
	public static final float ABILITIES_MAX_SCALE = 1.5f;
	/** How far the four spell buttons of the Hero Arena console spread apart on their arc, as a factor of the usual step. */
	public static final float SKILL_GAP_MIN = 0.95f;
	public static final float SKILL_GAP_MAX = 1.33f;
	private static final float MAX_OFFSET = 1;
	private static final TouchHudLayout USUAL = new TouchHudLayout();
	private static volatile TouchHudLayout installed = USUAL;

	private boolean mirror;
	private float skillGap = 1;
	private final float[] offsetX = new float[Element.values().length];
	private final float[] offsetY = new float[Element.values().length];
	private final float[] scale = newScales();

	private static float[] newScales() {
		final float[] scales = new float[Element.values().length];
		java.util.Arrays.fill(scales, 1);
		return scales;
	}

	/** The layout the game draws and reads touches with: the installed one under the touch scheme, else the usual. */
	public static TouchHudLayout effective() {
		return TouchInputRouter.isActive() ? installed : USUAL;
	}

	/** Takes effect at once, also in the middle of a game. */
	public static void install(final TouchHudLayout layout) {
		installed = layout.copy();
	}

	public static TouchHudLayout installed() {
		return installed.copy();
	}

	public TouchHudLayout copy() {
		final TouchHudLayout copy = new TouchHudLayout();
		copy.mirror = this.mirror;
		copy.skillGap = this.skillGap;
		System.arraycopy(this.offsetX, 0, copy.offsetX, 0, this.offsetX.length);
		System.arraycopy(this.offsetY, 0, copy.offsetY, 0, this.offsetY.length);
		System.arraycopy(this.scale, 0, copy.scale, 0, this.scale.length);
		return copy;
	}

	/** The spread of the Hero Arena spell buttons along their arc; 1 is the usual one, the distance to Attack never changes. */
	public float skillGap() {
		return this.skillGap;
	}

	public void setSkillGap(final float gap) {
		this.skillGap = Math.max(SKILL_GAP_MIN, Math.min(SKILL_GAP_MAX, gap));
	}

	public boolean isMirrored() {
		return this.mirror;
	}

	public float offsetX(final Element element) {
		return this.offsetX[element.ordinal()];
	}

	public float offsetY(final Element element) {
		return this.offsetY[element.ordinal()];
	}

	public float scale(final Element element) {
		return this.scale[element.ordinal()];
	}

	public void set(final Element element, final float dx, final float dy, final float size) {
		final int at = element.ordinal();
		this.offsetX[at] = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, dx));
		this.offsetY[at] = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, dy));
		this.scale[at] = Math.max(element.minScale, Math.min(element.maxScale, size));
	}

	/** Mirrors the sides; the moves made so far are mirrored with them, so every button keeps its place relative to its edge. */
	public void setMirrored(final boolean mirror) {
		if (mirror != this.mirror) {
			this.mirror = mirror;
			for (final Element element : Element.values()) {
				if (element.mirrors) {
					this.offsetX[element.ordinal()] = -this.offsetX[element.ordinal()];
				}
			}
		}
	}

	public boolean isUsual() {
		return !this.mirror && (this.skillGap == 1) && isUsual(Element.GROUPS) && isUsual(Element.SHIFT) && isUsual(Element.IDLE)
				&& isUsual(Element.HEROES) && isUsual(Element.STICK) && isUsual(Element.ABILITIES);
	}

	public boolean isUsual(final Element element) {
		final int at = element.ordinal();
		return (this.offsetX[at] == 0) && (this.offsetY[at] == 0) && (this.scale[at] == 1) && !isMirrored(element);
	}

	/** Whether the element is on the other side: the layout is mirrored and the element goes with it. */
	public boolean isMirrored(final Element element) {
		return this.mirror && element.mirrors;
	}

	/** Puts one element back where it usually is. */
	public void reset(final Element element) {
		final int at = element.ordinal();
		this.offsetX[at] = 0;
		this.offsetY[at] = 0;
		this.scale[at] = 1;
		if (element == Element.ABILITIES) {
			this.skillGap = 1;
		}
	}

	public void reset() {
		this.mirror = false;
		this.skillGap = 1;
		java.util.Arrays.fill(this.offsetX, 0);
		java.util.Arrays.fill(this.offsetY, 0);
		java.util.Arrays.fill(this.scale, 1);
	}

	/**
	 * Where the element sits, as x, y, width and height of its rectangle (y up from the bottom of the screen).
	 *
	 * @param usual the rectangle the element has in the usual layout, x, y, width and height
	 * @param screenLeft the left edge of the visible screen, 0 or less on screens wider than 4:3
	 * @param screenRight the right edge of the visible screen, 0.8 or more
	 * @param freeBottom the lowest y a button may take: the top of the console
	 * @param freeTop the highest y a button may reach: the bottom of the top bar
	 */
	public void place(final Element element, final float[] usual, final float screenLeft, final float screenRight,
			final float freeBottom, final float freeTop, final float[] out) {
		if (isUsual(element)) {
			System.arraycopy(usual, 0, out, 0, 4);
			return;
		}
		final int at = element.ordinal();
		final float width = usual[2] * this.scale[at];
		final float height = usual[3] * this.scale[at];
		float anchorX = element.anchorRight ? usual[0] + usual[2] : usual[0];
		final float anchorY = element.anchorTop ? usual[1] + usual[3] : usual[1];
		boolean right = element.anchorRight;
		if (isMirrored(element)) {
			anchorX = screenLeft + screenRight - anchorX;
			right = !right;
		}
		float x = (right ? anchorX - width : anchorX) + this.offsetX[at];
		float y = (element.anchorTop ? anchorY - height : anchorY) + this.offsetY[at];
		x = Math.max(screenLeft, Math.min(screenRight - width, x));
		// A button taller than the free band keeps its top under the top bar, as the usual layout does.
		y = Math.min(freeTop - height, Math.max(lowest(element, freeBottom), y));
		out[0] = x;
		out[1] = y;
		out[2] = width;
		out[3] = height;
	}

	/** The lowest y the element may take: the console's top, or the screen's bottom for one that has no console under it. */
	static float lowest(final Element element, final float freeBottom) {
		return element == Element.ABILITIES ? 0 : freeBottom;
	}

	/** The x of the anchor corner after mirroring, which does not move when the element is resized. */
	public float anchorX(final Element element, final float[] usual, final float screenLeft, final float screenRight) {
		final float anchorX = element.anchorRight ? usual[0] + usual[2] : usual[0];
		return isMirrored(element) ? screenLeft + screenRight - anchorX : anchorX;
	}

	/** Keeps the offsets of the element so that it stays on the screen, as {@link #place} draws it. */
	public void constrain(final Element element, final float[] usual, final float screenLeft, final float screenRight,
			final float freeBottom, final float freeTop) {
		final int at = element.ordinal();
		final float width = usual[2] * this.scale[at];
		final float height = usual[3] * this.scale[at];
		final boolean right = element.anchorRight ^ isMirrored(element);
		final float baseAnchor = anchorX(element, usual, screenLeft, screenRight);
		final float baseX = right ? baseAnchor - width : baseAnchor;
		final float anchorY = element.anchorTop ? usual[1] + usual[3] : usual[1];
		final float baseY = element.anchorTop ? anchorY - height : anchorY;
		final float minX = screenLeft - baseX;
		final float maxX = (screenRight - width) - baseX;
		final float minY = lowest(element, freeBottom) - baseY;
		final float maxY = (freeTop - height) - baseY;
		this.offsetX[at] = Math.max(Math.min(minX, maxX), Math.min(Math.max(minX, maxX), this.offsetX[at]));
		this.offsetY[at] = Math.min(maxY, Math.max(minY, this.offsetY[at]));
	}

	/** The layout as warsmash.ini stores it: the mirror flag and, for each element, its moves and its size. */
	public String toIni() {
		final StringBuilder text = new StringBuilder();
		text.append("Mirror:").append(this.mirror ? 1 : 0);
		if (this.skillGap != 1) {
			text.append(" Gap:").append(String.format(Locale.ROOT, "%.3f", this.skillGap));
		}
		for (final Element element : Element.values()) {
			final int at = element.ordinal();
			text.append(' ').append(element.key).append(':')
					.append(String.format(Locale.ROOT, "%.4f,%.4f,%.3f", this.offsetX[at], this.offsetY[at],
							this.scale[at]));
		}
		return text.toString();
	}

	/** Reads what {@link #toIni} wrote; anything unreadable leaves the usual place. */
	public static TouchHudLayout parse(final String value) {
		final TouchHudLayout layout = new TouchHudLayout();
		if (value == null) {
			return layout;
		}
		for (final String token : value.trim().split("\\s+")) {
			final int colon = token.indexOf(':');
			if (colon != 1 && !token.startsWith("Mirror:") && !token.startsWith("Gap:")) {
				continue;
			}
			try {
				if (token.startsWith("Mirror:")) {
					layout.mirror = "1".equals(token.substring(7));
					continue;
				}
				if (token.startsWith("Gap:")) {
					layout.setSkillGap(finite(Float.parseFloat(token.substring(4)), 1));
					continue;
				}
				final Element element = Element.of(token.charAt(0));
				final String[] numbers = token.substring(2).split(",");
				if ((element != null) && (numbers.length == 3)) {
					layout.set(element, finite(Float.parseFloat(numbers[0]), 0), finite(Float.parseFloat(numbers[1]), 0),
							finite(Float.parseFloat(numbers[2]), 1));
				}
			}
			catch (final NumberFormatException e) {
				// A damaged entry keeps the element where it usually is.
			}
		}
		return layout;
	}

	private static float finite(final float value, final float fallback) {
		return Float.isNaN(value) || Float.isInfinite(value) ? fallback : value;
	}

	@Override
	public boolean equals(final Object other) {
		return (other instanceof TouchHudLayout) && ((TouchHudLayout) other).toIni().equals(toIni());
	}

	@Override
	public int hashCode() {
		return toIni().hashCode();
	}
}
