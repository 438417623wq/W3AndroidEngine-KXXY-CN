package com.etheller.warsmash.input.touch;

import com.etheller.warsmash.input.touch.TouchHudLayout.Element;

/**
 * The usual place of each touch button in the units of the interface's 4:3 design (0.8 across, 0.6 high, y up), for a
 * visible screen that may be wider than the design and, with a larger interface, shows less of its height.
 */
public final class TouchHudGeometry {
	public static final float DESIGN_WIDTH = 0.8f;
	public static final float DESIGN_HEIGHT = 0.6f;
	public static final int HERO_BAR_SIZE = 7;
	public static final float HERO_BAR_LEFT = 0.004f;
	public static final float HERO_BAR_TOP = 0.034f;
	public static final float HERO_BUTTON_SIZE = 0.038f;
	public static final float HERO_BUTTON_STEP = 0.056f;
	public static final float IDLE_WORKER_BOTTOM = 0.17f;
	public static final int GROUP_SLOTS = 10;
	public static final float GROUP_COLUMN_BOTTOM = 0.175f;
	public static final float GROUP_COLUMN_TOP = 0.555f;
	public static final float GROUP_GAP = 0.004f;
	/** The group buttons are this much larger than the size at which a full column of them fills the free height. */
	public static final float GROUP_SIZE_FACTOR = 1.2f;
	/** The hero stick is at least this far from the left edge of the visible screen, and its bottom is this high. */
	public static final float STICK_LEFT = 0.05f;
	public static final float STICK_BOTTOM = 0.215f;
	public static final float SHIFT_WIDTH = 0.0935f;
	/** How far the Hero Arena block of round buttons usually stands from the right edge and from the bottom. */
	public static final float ABILITIES_RIGHT = 0.03f;
	public static final float ABILITIES_BOTTOM = 0.02f;
	public static final float SHIFT_HEIGHT = HERO_BUTTON_SIZE;

	private TouchHudGeometry() {
	}

	/**
	 * The part of the design space a screen of this shape shows with the interface at this size, as the game's
	 * viewport shows it: the interface is laid out in 4:3 and never drawn wider than the screen.
	 *
	 * @param aspect the screen's width over its height
	 * @param out left edge, right edge and top edge of the visible screen, then the bottom and the top of the free band
	 */
	public static void visible(final float aspect, final float requestedScale, final float[] out) {
		final float designAspect = DESIGN_WIDTH / DESIGN_HEIGHT;
		final float scale = Math.max(1, Math.min(requestedScale, aspect / designAspect));
		final float minWidth = DESIGN_WIDTH / scale;
		final float minHeight = DESIGN_HEIGHT / scale;
		final float height = aspect >= (minWidth / minHeight) ? minHeight : minWidth / aspect;
		final float width = height * aspect;
		out[0] = (DESIGN_WIDTH - width) / 2;
		out[1] = (DESIGN_WIDTH + width) / 2;
		out[2] = height;
		out[3] = freeBottom(false);
		out[4] = freeTop(height, false);
	}

	/** The top of the console, which the buttons stay above: the classic one is 0.21 of the interface's height. */
	public static float freeBottom(final boolean packageInterface) {
		return (packageInterface ? 0.21333f : 0.21f) * DESIGN_HEIGHT;
	}

	/** The bottom of the top bar, which the buttons stay under; the packages' interface has none. */
	public static float freeTop(final float screenTop, final boolean packageInterface) {
		return screenTop - (packageInterface ? 0 : 0.025f * DESIGN_HEIGHT);
	}

	/** The top of the group column: below the resource bar, which a larger interface brings down with the screen's top. */
	public static float groupColumnTop(final float screenTop) {
		return Math.min(GROUP_COLUMN_TOP, screenTop - (DESIGN_HEIGHT - GROUP_COLUMN_TOP));
	}

	/**
	 * The column of group buttons when it stands on the console and grows upward: the buttons have the size of the
	 * usual column's, and the column is as tall as the room under {@code top} leaves, so that it shrinks its buttons
	 * only when the groups no longer fit.
	 *
	 * @param bottom where the column starts, the top of the console
	 * @param top the highest y the column may reach
	 * @param usualTop the highest y it reaches when nothing is in its way
	 * @param out x, y, width and height
	 */
	public static void groupsFromBottom(final float screenRight, final float bottom, final float top,
			final float usualTop, final float[] out) {
		final float size = groupFullSize(usualTop - bottom) * GROUP_SIZE_FACTOR;
		final float span = Math.max(size, top - bottom);
		out[0] = screenRight - GROUP_GAP - size;
		out[1] = bottom;
		out[2] = size;
		out[3] = span;
	}

	/** The size of a group button when all the rows of a column of this height are used, which is the smallest it takes. */
	public static float groupFullSize(final float span) {
		return (span - (GROUP_GAP * GROUP_SLOTS)) / (GROUP_SLOTS + 1);
	}

	/**
	 * The size of the group buttons when {@code rows} of them stand in a column: the full size while they fit, else as
	 * large as lets them fit, never below the size of a full column.
	 *
	 * @param size the size of one button when the column is not crowded
	 * @param span the height of the column
	 * @param gap the space between two buttons
	 */
	public static float groupRowSize(final float size, final float span, final float gap, final int rows) {
		final float fits = (span - (gap * (rows - 1))) / rows;
		return Math.max(size / GROUP_SIZE_FACTOR, Math.min(size, fits));
	}

	/**
	 * @param out x, y, width and height of the element's usual rectangle
	 */
	public static void usual(final Element element, final float screenLeft, final float screenRight,
			final float screenTop, final float[] out) {
		switch (element) {
		case GROUPS: {
			final float span = groupColumnTop(screenTop) - GROUP_COLUMN_BOTTOM;
			final float size = groupFullSize(span) * GROUP_SIZE_FACTOR;
			out[0] = screenRight - GROUP_GAP - size;
			out[1] = GROUP_COLUMN_BOTTOM;
			out[2] = size;
			out[3] = span;
			break;
		}
		case STICK: {
			// The platform knows the stick's size, which follows the screen's pixels; the editor replaces this one.
			final float size = 0.12f;
			out[0] = screenLeft + STICK_LEFT;
			out[1] = STICK_BOTTOM;
			out[2] = size;
			out[3] = size;
			break;
		}
		case ABILITIES: {
			// The platform knows the block's size, which follows the screen's pixels; the editor replaces this one.
			final float size = 0.2f;
			out[0] = screenRight - ABILITIES_RIGHT - size;
			out[1] = ABILITIES_BOTTOM;
			out[2] = size;
			out[3] = size;
			break;
		}
		case SHIFT:
			out[0] = screenLeft + HERO_BAR_LEFT + HERO_BUTTON_SIZE + GROUP_GAP;
			out[1] = IDLE_WORKER_BOTTOM + ((HERO_BUTTON_SIZE - SHIFT_HEIGHT) / 2);
			out[2] = SHIFT_WIDTH;
			out[3] = SHIFT_HEIGHT;
			break;
		case IDLE:
			out[0] = screenLeft + HERO_BAR_LEFT;
			out[1] = IDLE_WORKER_BOTTOM;
			out[2] = HERO_BUTTON_SIZE;
			out[3] = HERO_BUTTON_SIZE;
			break;
		case HEROES:
		default: {
			final float height = ((HERO_BAR_SIZE - 1) * HERO_BUTTON_STEP) + HERO_BUTTON_SIZE;
			out[0] = screenLeft + HERO_BAR_LEFT;
			out[1] = screenTop - HERO_BAR_TOP - height;
			out[2] = HERO_BUTTON_SIZE;
			out[3] = height;
			break;
		}
		}
	}
}
