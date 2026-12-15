package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HallProbeWindowTest {
	private static final HallMember BOB = new HallMember("Bob", "10.126.126.2", false, true, 12, "udp");

	@Test void computesMedianP95JitterAndTimeoutLossSeparatelyFromNativeEstimate() {
		final HallProbeWindow window = new HallProbeWindow();
		final long now = System.nanoTime();
		final long wall = System.currentTimeMillis();
		window.add(10, now, wall);
		window.add(20, now + 1, wall);
		window.add(50, now + 2, wall);
		window.add(-1, now + 3, wall);
		final HallMember measured = window.apply(BOB, now + 4);
		assertEquals(20, measured.measuredRttMs());
		assertEquals(50, measured.measuredP95Ms());
		assertEquals(20, measured.measuredJitterMs());
		assertEquals(25, measured.measuredLossPercent());
		assertEquals(12, measured.latencyMs());
		assertEquals("udp", measured.transport());
		assertEquals(-1, BOB.measuredRttMs());
	}

	@Test void expiresRttWhileRetainingRecentTimeoutLossAndBoundsTheWindow() {
		final HallProbeWindow window = new HallProbeWindow();
		final long now = System.nanoTime();
		final long wall = System.currentTimeMillis();
		window.add(10, now, wall);
		window.add(-1, now + 6_000_000_000L, wall);
		HallMember measured = window.apply(BOB, now + 6_000_000_001L);
		assertEquals(-1, measured.measuredRttMs());
		assertEquals(50, measured.measuredLossPercent());
		for (int i = 0; i < 20; i++) { window.add(-1, now + 7_000_000_000L + i, wall); }
		measured = window.apply(BOB, now + 7_000_000_100L);
		assertEquals(100, measured.measuredLossPercent());
		assertEquals(-1, measured.measuredJitterMs());
		assertEquals(-1, window.apply(BOB, now + 40_000_000_000L).measuredLossPercent());
	}

	@Test void staleSnapshotAndUnmeasuredMembersNeverMasqueradeAsZeroLatency() {
		assertFalse(BOB.measurementFresh());
		assertEquals(-1, BOB.measuredLossPercent());
		final HallMember stale = BOB.withMeasurement(20, 30, 5, 0,
				System.currentTimeMillis() - HallMember.MEASUREMENT_STALE_MS - 100);
		assertFalse(stale.measurementFresh());
		assertEquals(-1, stale.measuredRttMs());
		assertEquals(-1, stale.measuredP95Ms());
		assertEquals(-1, stale.measuredLossPercent());
	}
}
