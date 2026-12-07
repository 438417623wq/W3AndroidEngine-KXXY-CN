package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Where a frame lies inside its picture, read from the transparency. */
class FrameGeometryTest {
	/** A 100 x 100 picture: a frame 10 to 90 wide with a border of 10, see-through inside and outside. */
	private static int ring(final int x, final int y) {
		final boolean inside = (x >= 10) && (x < 90) && (y >= 10) && (y < 90);
		final boolean opening = (x >= 20) && (x < 80) && (y >= 20) && (y < 80);
		return inside && !opening ? 255 : 0;
	}

	@Test
	void theFrameAndItsOpeningAreFoundByTheirEdges() {
		final FrameGeometry frame = FrameGeometry.of(FrameGeometryTest::ring, 100, 100);
		assertEquals(0.1f, frame.left, 1e-6);
		assertEquals(0.9f, frame.right, 1e-6);
		assertEquals(0.2f, frame.openLeft, 1e-6);
		assertEquals(0.8f, frame.openRight, 1e-6);
		assertEquals(0.5f, frame.centreX(), 1e-6);
		assertEquals(0.85f, frame.bottomEdgeY(), 1e-6);
		assertEquals(1 / 0.6f, frame.scaleToSurround(), 1e-4);
	}

	/** A soft inner shadow, as the portrait frames have: solid to 20, then fading to 30; the opening is wider than high. */
	private static int shadowed(final int x, final int y) {
		final int fromLeft = Math.min(x, 99 - x);
		final int fromTop = Math.min(y, 99 - y);
		final int inset = Math.min(fromLeft, fromTop + 10);
		if (inset < 10) {
			return 0;
		}
		return inset < 20 ? 255 : inset < 30 ? 255 - ((inset - 19) * 25) : 0;
	}

	@Test
	void aBoxFitsTheOpeningWhereTheEdgeIsHalfOpaqueNotWhereTheShadowEnds() {
		final FrameGeometry frame = FrameGeometry.of(FrameGeometryTest::shadowed, 100, 100);
		// Solid 255 up to inset 19, then 230, 205, 180, 155 and 130 (inset 24) are still half opaque; 105 is not.
		assertEquals(0.25f, frame.fitLeft, 1e-6);
		assertEquals(0.75f, frame.fitRight, 1e-6);
		assertEquals(2f, frame.fitScaleX(), 1e-4);
		assertEquals(0.5f, frame.fitCentreX(), 1e-6);
		// The shadow of the opening reaches further than that edge.
		assertEquals(0.27f, frame.openLeft, 1e-6);
		assertEquals(0.5f, FrameGeometry.WHOLE.fitCentreY(), 1e-6);
		assertEquals(1, FrameGeometry.WHOLE.fitScaleX(), 1e-6);
		assertEquals(1, FrameGeometry.WHOLE.fitScaleY(), 1e-6);
	}

	@Test
	void aDarkLipInsideTheMetalIsNotPartOfTheFit() {
		// Opaque from 10 to 40, but only the metal up to 30 is bright; the lip from 30 on is almost black.
		final java.util.function.IntBinaryOperator alpha = (x, y) -> ((x >= 10) && (x < 90) && (y >= 10) && (y < 90))
				&& !((x >= 40) && (x < 60) && (y >= 40) && (y < 60)) ? 255 : 0;
		final java.util.function.IntBinaryOperator bright = (x, y) -> {
			final int inset = Math.min(Math.min(x, 99 - x), Math.min(y, 99 - y));
			return inset < 30 ? 200 : 5;
		};
		final FrameGeometry frame = FrameGeometry.of(alpha, bright, 100, 100);
		assertEquals(0.3f, frame.fitLeft, 1e-6);
		assertEquals(0.7f, frame.fitRight, 1e-6);
		assertEquals(0.4f, frame.openLeft, 1e-6);
	}

	@Test
	void aPictureWithNoOpeningIsTheWholeBox() {
		assertSame(FrameGeometry.WHOLE, FrameGeometry.of((x, y) -> 255, 100, 100));
		assertSame(FrameGeometry.WHOLE, FrameGeometry.of((x, y) -> 0, 100, 100));
		assertEquals(1, FrameGeometry.WHOLE.scaleToSurround(), 1e-6);
	}
}
