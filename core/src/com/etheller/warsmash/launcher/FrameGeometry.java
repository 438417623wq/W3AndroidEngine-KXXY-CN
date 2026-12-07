package com.etheller.warsmash.launcher;

import java.util.function.IntBinaryOperator;

/**
 * Where the visible frame of a picture lies inside the picture, read from its transparency: the game's portrait frames
 * are drawn with an empty margin round them and a see-through opening in the middle, so that anything placed on the frame's
 * edge or round the opening has to be placed by these fractions, not by the picture's box. All values are fractions, 0 to 1,
 * of the picture's width (left, right, openLeft, openRight) or height (top, bottom, openTop, openBottom).
 */
public final class FrameGeometry {
	private static final int OPAQUE = 64;
	/**
	 * The alpha at which the frame's inner edge counts for fitting a box into its opening: the frames fade into a soft
	 * dark shadow inside the solid edge, and half-way down that edge is where the eye sees the frame end.
	 */
	private static final int EDGE = 128;
	/**
	 * The brightest colour channel the metal of a frame has at its inner edge, at least: the frames end in a dark lip
	 * that is almost black, which reads as a gap between the frame and what it frames, so it counts as shadow.
	 */
	private static final int METAL = 40;
	/** A picture of no frame: the box itself, with no opening. */
	public static final FrameGeometry WHOLE = new FrameGeometry(0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1);

	public final float left;
	public final float top;
	public final float right;
	public final float bottom;
	public final float openLeft;
	public final float openTop;
	public final float openRight;
	public final float openBottom;
	/** The opening as {@link #EDGE} sees it, for fitting a box exactly into it. */
	public final float fitLeft;
	public final float fitTop;
	public final float fitRight;
	public final float fitBottom;

	private FrameGeometry(final float left, final float top, final float right, final float bottom,
			final float openLeft, final float openTop, final float openRight, final float openBottom,
			final float fitLeft, final float fitTop, final float fitRight, final float fitBottom) {
		this.left = left;
		this.top = top;
		this.right = right;
		this.bottom = bottom;
		this.openLeft = openLeft;
		this.openTop = openTop;
		this.openRight = openRight;
		this.openBottom = openBottom;
		this.fitLeft = fitLeft;
		this.fitTop = fitTop;
		this.fitRight = fitRight;
		this.fitBottom = fitBottom;
	}

	/**
	 * @param alphaAt the alpha, 0 to 255, of the pixel at the column and row
	 * @return the geometry read along the middle row and column; {@link #WHOLE} when the middle is not see-through (the
	 *         picture has no opening) or nothing is drawn
	 */
	public static FrameGeometry of(final IntBinaryOperator alphaAt, final int width, final int height) {
		return of(alphaAt, (x, y) -> 255, width, height);
	}

	/**
	 * @param brightAt the brightest colour channel, 0 to 255, of the pixel at the column and row
	 */
	public static FrameGeometry of(final IntBinaryOperator alphaAt, final IntBinaryOperator brightAt, final int width,
			final int height) {
		if ((width < 4) || (height < 4)) {
			return WHOLE;
		}
		final int midX = width / 2;
		final int midY = height / 2;
		if (alphaAt.applyAsInt(midX, midY) >= OPAQUE) {
			return WHOLE;
		}
		int left = -1;
		int right = -1;
		int openLeft = -1;
		int openRight = -1;
		for (int x = 0; x < width; x++) {
			if (alphaAt.applyAsInt(x, midY) >= OPAQUE) {
				left = x;
				break;
			}
		}
		for (int x = width - 1; x >= 0; x--) {
			if (alphaAt.applyAsInt(x, midY) >= OPAQUE) {
				right = x;
				break;
			}
		}
		for (int x = midX; x >= 0; x--) {
			if (alphaAt.applyAsInt(x, midY) >= OPAQUE) {
				openLeft = x + 1;
				break;
			}
		}
		for (int x = midX; x < width; x++) {
			if (alphaAt.applyAsInt(x, midY) >= OPAQUE) {
				openRight = x;
				break;
			}
		}
		int top = -1;
		int bottom = -1;
		int openTop = -1;
		int openBottom = -1;
		for (int y = 0; y < height; y++) {
			if (alphaAt.applyAsInt(midX, y) >= OPAQUE) {
				top = y;
				break;
			}
		}
		for (int y = height - 1; y >= 0; y--) {
			if (alphaAt.applyAsInt(midX, y) >= OPAQUE) {
				bottom = y;
				break;
			}
		}
		for (int y = midY; y >= 0; y--) {
			if (alphaAt.applyAsInt(midX, y) >= OPAQUE) {
				openTop = y + 1;
				break;
			}
		}
		for (int y = midY; y < height; y++) {
			if (alphaAt.applyAsInt(midX, y) >= OPAQUE) {
				openBottom = y;
				break;
			}
		}
		final int fitLeft = edge(alphaAt, brightAt, width, height, -1, 0, 1);
		final int fitRight = edge(alphaAt, brightAt, width, height, 1, 0, 0);
		final int fitTop = edge(alphaAt, brightAt, width, height, 0, -1, 1);
		final int fitBottom = edge(alphaAt, brightAt, width, height, 0, 1, 0);
		if ((fitLeft < 0) || (fitRight < 0) || (fitTop < 0) || (fitBottom < 0)) {
			return WHOLE;
		}
		if ((left < 0) || (right < 0) || (openLeft < 0) || (openRight < 0) || (top < 0) || (bottom < 0)
				|| (openTop < 0) || (openBottom < 0)) {
			return WHOLE;
		}
		return new FrameGeometry(left / (float) width, top / (float) height, (right + 1) / (float) width,
				(bottom + 1) / (float) height, openLeft / (float) width, openTop / (float) height,
				openRight / (float) width, openBottom / (float) height, fitLeft / (float) width, fitTop / (float) height,
				fitRight / (float) width, fitBottom / (float) height);
	}

	/** The first pixel from the middle along a direction that is {@link #EDGE} opaque and metal bright, plus the shift; -1 if none. */
	private static int edge(final IntBinaryOperator alphaAt, final IntBinaryOperator brightAt, final int width,
			final int height, final int dx, final int dy, final int shift) {
		for (int x = width / 2, y = height / 2; (x >= 0) && (y >= 0) && (x < width) && (y < height); x += dx, y += dy) {
			if ((alphaAt.applyAsInt(x, y) >= EDGE) && (brightAt.applyAsInt(x, y) >= METAL)) {
				return (dx != 0 ? x : y) + shift;
			}
		}
		return -1;
	}

	/** The horizontal middle of the visible frame. */
	public float centreX() {
		return (this.left + this.right) / 2;
	}

	/** The vertical middle of the frame's bottom edge, which is where a badge on the frame's lower border sits. */
	public float bottomEdgeY() {
		return (this.openBottom + this.bottom) / 2;
	}

	/** The horizontal middle of the opening. */
	public float openCentreX() {
		return (this.openLeft + this.openRight) / 2;
	}

	/** The vertical middle of the opening. */
	public float openCentreY() {
		return (this.openTop + this.openBottom) / 2;
	}

	/** The horizontal middle of the opening that {@link #fitScaleX} fits to. */
	public float fitCentreX() {
		return (this.fitLeft + this.fitRight) / 2;
	}

	/** The vertical middle of the opening that {@link #fitScaleY} fits to. */
	public float fitCentreY() {
		return (this.fitTop + this.fitBottom) / 2;
	}

	/** How many times the picture's width is drawn so that its opening is exactly as wide as a box. */
	public float fitScaleX() {
		return 1 / Math.max(0.1f, this.fitRight - this.fitLeft);
	}

	/** How many times the picture's height is drawn so that its opening is exactly as high as a box. */
	public float fitScaleY() {
		return 1 / Math.max(0.1f, this.fitBottom - this.fitTop);
	}

	/** The larger of the two fit scales: the room a frame fitted to a box takes round it, in boxes. */
	public float fitScale() {
		return Math.max(fitScaleX(), fitScaleY());
	}

	/** How many times the picture is drawn larger so that its opening is as wide as a box: the box is then framed. */
	public float scaleToSurround() {
		final float opening = Math.max(0.1f, Math.min(this.openRight - this.openLeft, this.openBottom - this.openTop));
		return 1 / opening;
	}
}
