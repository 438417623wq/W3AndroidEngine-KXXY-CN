package com.etheller.warsmash.android.hall;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HallOverlayPlacementTest {
	@Test
	public void screenshotLandscapeCardGoesBesideTheBall() {
		assertSeparate(870, 400, 810, 142, 250, 280);
	}

	@Test
	public void middleOfEitherEdgeHasAnAccessibleBall() {
		assertSeparate(800, 360, 764, 162, 250, 290);
		assertSeparate(800, 360, 0, 162, 250, 290);
	}

	@Test
	public void topAndBottomCornersKeepTheCardOnScreen() {
		for (final float x : new float[] { 0, 764 }) {
			for (final float y : new float[] { 0, 324 }) {
				assertSeparate(800, 360, x, y, 250, 290);
			}
		}
	}

	@Test
	public void portraitCardCanOpenAboveOrBelow() {
		assertSeparate(360, 800, 160, 30, 250, 290);
		assertSeparate(360, 800, 160, 700, 250, 290);
	}

	@Test
	public void growingMemberListStillLeavesTheBallAccessible() {
		for (int cardHeight = 80; cardHeight <= 352; cardHeight += 8) {
			assertSeparate(800, 360, 740, 150, 250, cardHeight);
		}
	}

	@Test
	public void crampedWindowStillKeepsTheCloseHeaderInsideTheScreen() {
		assertInside(260, 200, HallOverlayPlacement.calculate(260, 200, 112, 82, 36, 250, 192, 4, 8),
				250, 192);
	}

	@Test
	public void landscapeGridNeverOverlapsWhenEitherSideHasRoom() {
		for (int x = 0; x <= 764; x += 4) {
			for (int y = 0; y <= 324; y += 4) {
				assertSeparate(800, 360, x, y, 250, 300);
			}
		}
	}

	private static void assertSeparate(final int width, final int height, final float dotX, final float dotY,
			final int cardWidth, final int cardHeight) {
		final HallOverlayPlacement p = HallOverlayPlacement.calculate(width, height, dotX, dotY, 36,
				cardWidth, cardHeight, 4, 8);
		assertInside(width, height, p, cardWidth, cardHeight);
		assertTrue("Card overlaps ball at " + dotX + "," + dotY,
				p.x + cardWidth <= dotX - 8 || p.x >= dotX + 36 + 8
				|| p.y + cardHeight <= dotY - 8 || p.y >= dotY + 36 + 8);
	}

	private static void assertInside(final int width, final int height, final HallOverlayPlacement p,
			final int cardWidth, final int cardHeight) {
		assertTrue(p.x >= 4 && p.y >= 4);
		assertTrue(p.x + cardWidth <= width - 4 && p.y + cardHeight <= height - 4);
	}
}
