package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EdgeScrollTest {
	private static final float ZONE = 100;
	private static final float LEFT = 0;
	private static final float TOP = 0;
	private static final float RIGHT = 2000;
	private static final float BOTTOM = 1200;
	private static final float FRAME = 1 / 60f;

	private EdgeScroll scroll;

	@BeforeEach
	void setUp() {
		this.scroll = new EdgeScroll(ZONE, 1);
		this.scroll.setKind(EdgeScroll.Kind.BOX);
	}

	private boolean step(final float x, final float y, final float dt) {
		return this.scroll.update(x, y, LEFT, TOP, RIGHT, BOTTOM, dt);
	}

	/** Holds the finger for a second so that the ramp is complete. */
	private void settle(final float x, final float y) {
		for (int i = 0; i < 60; i++) {
			step(x, y, FRAME);
		}
	}

	@Test
	void nothingInTheMiddle() {
		assertFalse(step(1000, 600, FRAME));
		assertEquals(0, this.scroll.x());
		assertEquals(0, this.scroll.y());
	}

	@Test
	void justOutsideTheZoneDoesNotScroll() {
		settle(ZONE, 600);
		assertEquals(0, this.scroll.x());
		assertFalse(this.scroll.isScrolling());
	}

	@Test
	void directionsFollowTheEdge() {
		settle(10, 600);
		assertTrue(this.scroll.x() < 0);
		assertEquals(0, this.scroll.y());
		settle(1990, 600);
		assertTrue(this.scroll.x() > 0);
		settle(1000, 10);
		assertEquals(0, this.scroll.x());
		assertTrue(this.scroll.y() > 0, "top scrolls up");
		settle(1000, 1190);
		assertTrue(this.scroll.y() < 0, "just above the console scrolls down");
	}

	@Test
	void cornerScrollsBothWays() {
		settle(1990, 10);
		assertTrue(this.scroll.x() > 0);
		assertTrue(this.scroll.y() > 0);
	}

	@Test
	void speedGrowsWithDepth() {
		settle(80, 600);
		final float shallow = -this.scroll.x();
		settle(50, 600);
		final float middle = -this.scroll.x();
		settle(0, 600);
		final float edge = -this.scroll.x();
		assertEquals(0.2f, shallow, 1e-4f);
		assertEquals(0.5f, middle, 1e-4f);
		assertEquals(1f, edge, 1e-4f);
	}

	@Test
	void fingerBeyondTheEdgeIsFullSpeed() {
		settle(-50, 600);
		assertEquals(-1f, this.scroll.x(), 1e-4f);
	}

	@Test
	void speedSettingScales() {
		this.scroll = new EdgeScroll(ZONE, 0.5f);
		this.scroll.setKind(EdgeScroll.Kind.AIM);
		settle(0, 600);
		assertEquals(-0.5f, this.scroll.x(), 1e-4f);
	}

	@Test
	void rampsInWithoutAJump() {
		assertTrue(step(0, 600, 0));
		assertEquals(0, this.scroll.x(), 0f);
		step(0, 600, FRAME);
		final float first = -this.scroll.x();
		assertTrue(first > 0 && first < 0.2f, "first frame " + first);
		float previous = first;
		for (int i = 0; i < 30; i++) {
			step(0, 600, FRAME);
			assertTrue(-this.scroll.x() >= previous);
			assertTrue((-this.scroll.x() - previous) < 0.1f);
			previous = -this.scroll.x();
		}
		assertEquals(1f, previous, 1e-4f);
	}

	@Test
	void leavingTheZoneRestartsTheRamp() {
		settle(0, 600);
		assertFalse(step(1000, 600, FRAME));
		step(0, 600, FRAME);
		assertTrue(-this.scroll.x() < 0.2f);
	}

	@Test
	void aFrameHitchCountsAsOneShortFrame() {
		step(0, 600, 5f);
		assertEquals(EdgeScroll.MAX_DT / EdgeScroll.RAMP_SECONDS, -this.scroll.x(), 1e-4f);
		step(0, 600, -3f);
		assertEquals(EdgeScroll.MAX_DT / EdgeScroll.RAMP_SECONDS, -this.scroll.x(), 1e-4f);
	}

	@Test
	void onlyTheseDragsScroll() {
		for (final EdgeScroll.Kind kind : EdgeScroll.Kind.values()) {
			this.scroll.setKind(kind);
			settle(0, 600);
			final boolean expected = (kind == EdgeScroll.Kind.BOX) || (kind == EdgeScroll.Kind.AIM)
					|| (kind == EdgeScroll.Kind.BUILDING);
			assertEquals(expected, this.scroll.isScrolling(), kind.toString());
			assertEquals(expected, kind.scrolls, kind.toString());
		}
	}

	@Test
	void changingToADragThatDoesNotScrollStopsAtOnce() {
		settle(0, 600);
		assertTrue(this.scroll.isScrolling());
		this.scroll.setKind(EdgeScroll.Kind.ITEM);
		assertFalse(this.scroll.isScrolling());
		this.scroll.setKind(EdgeScroll.Kind.BOX);
		step(0, 600, FRAME);
		assertTrue(-this.scroll.x() < 0.2f, "ramps again");
	}

	@Test
	void theInterfaceBelowTheConsoleEdgeNeverScrolls() {
		settle(0, 1300);
		assertEquals(0, this.scroll.x());
		assertFalse(this.scroll.isScrolling());
		settle(1990, 1201);
		assertFalse(this.scroll.isScrolling());
		settle(0, BOTTOM);
		assertTrue(this.scroll.isScrolling(), "on the console edge itself is still the world");
	}

	@Test
	void zoneFromSettingsIsInDp() {
		final TouchSettings settings = TouchSettings.defaults(2, ControlScheme.TOUCH);
		assertEquals(EdgeScroll.DEFAULT_ZONE_DP * 2, settings.edgeScrollZonePx, 0f);
		assertEquals(EdgeScroll.DEFAULT_SPEED, settings.edgeScrollSpeed, 0f);
		assertTrue((EdgeScroll.DEFAULT_ZONE_DP >= 40) && (EdgeScroll.DEFAULT_ZONE_DP <= 48));
	}

	@Test
	void noZoneNoScroll() {
		this.scroll = new EdgeScroll(0, 1);
		this.scroll.setKind(EdgeScroll.Kind.BOX);
		settle(0, 600);
		assertFalse(this.scroll.isScrolling());
	}
}
