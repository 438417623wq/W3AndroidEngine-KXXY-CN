package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The progress of the check that a CASC game is readable. */
class PackerSetupTest {
	@Test
	void theCheckAdvancesWithTheFilesItHasRead() {
		double last = -1;
		for (int done = 0; done <= 80; done++) {
			final double fraction = PackerSetup.sampleFraction(done, 40);
			assertTrue(fraction >= last);
			assertTrue(fraction < 1);
			last = fraction;
		}
		assertEquals(0, PackerSetup.sampleFraction(0, 40), 0);
		assertEquals(0.5, PackerSetup.sampleFraction(20, 40), 1e-9);
		assertTrue(PackerSetup.sampleFraction(39, 40) > 0.95);
	}

	@Test
	void aSampleLargerThanExpectedStaysBelowDone() {
		assertTrue(PackerSetup.sampleFraction(50, 40) < 1);
		assertEquals(0, PackerSetup.sampleFraction(0, 0), 0);
	}

	@Test
	void aSampleIsTwentyFilesPerGraphicsSetOfACascGame() {
		assertEquals(20, PackerSetup.sampleFiles("casc", 0));
		assertEquals(60, PackerSetup.sampleFiles("casc", 3));
		assertEquals(5, PackerSetup.sampleFiles("mpq", 3));
	}
}
