package com.etheller.warsmash.viewer5;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The terrain fog a map information file gives. */
class FogSettingsTest {
	private static final float[] Z_RANGE = { 3000, 5000 };
	private static final short[] ORANGE_STORED = { 0x19, 0x5e, 0xaf, 0xff };
	private static final float[] NO_HEIGHT = { 0, 0 };
	private static final float[] NO_LINEAR = { 10000, 10000 };

	private static FogSettings map(final int format, final int style, final float density, final float[] heightRange,
			final float[] linearRange, final float maxOpacity) {
		return FogSettings.ofMapInformation(format, style, Z_RANGE, density, ORANGE_STORED, heightRange, linearRange,
				maxOpacity, false);
	}

	@Test
	void olderMapsTakeTheirFogFromTheScriptAlone() {
		assertNull(map(25, 1, 0.5f, NO_HEIGHT, NO_LINEAR, 1));
		assertNull(map(31, 2, 0.5f, NO_HEIGHT, NO_LINEAR, 1));
		assertNull(map(39, 0, 0.5f, NO_HEIGHT, NO_LINEAR, 1));
		assertNull(map(39, 7, 0.5f, NO_HEIGHT, NO_LINEAR, 1));
	}

	@Test
	void theDensityIsPerWorldUnitAndTheColourIsStoredBlueFirst() {
		final FogSettings fog = map(39, 2, 0.5f, NO_HEIGHT, NO_LINEAR, 1);
		assertNotNull(fog);
		assertEquals(FogStyle.EXPONENTIAL_1, fog.style);
		assertEquals(0.5f, fog.density);
		assertEquals(0xaf / 255f, fog.color.r);
		assertEquals(0x5e / 255f, fog.color.g);
		assertEquals(0x19 / 255f, fog.color.b);
		assertEquals(1f, fog.color.a);
	}

	@Test
	void theUnsetLinearRangeKeepsTheZRange() {
		final FogSettings fog = map(39, 1, 0.5f, NO_HEIGHT, NO_LINEAR, 1);
		assertEquals(FogStyle.LINEAR, fog.style);
		assertEquals(3000f, fog.start);
		assertEquals(5000f, fog.end);
	}

	@Test
	void theHeightStyleTakesTheLinearRangeAndTheHeightPair() {
		final FogSettings fog = map(39, 4, 0.5f, new float[] { 0, 500 }, new float[] { 200, 1000 }, 1);
		assertEquals(FogStyle.HEIGHT, fog.style);
		assertEquals(200f, fog.start);
		assertEquals(1000f, fog.end);
		assertEquals(0f, fog.heightMin);
		assertEquals(500f, fog.heightMax);
	}

	@Test
	void theRampedExponentialStyles() {
		assertEquals(FogStyle.RAMPED_EXPONENTIAL_1, map(39, 5, 1, NO_HEIGHT, NO_LINEAR, 1).style);
		assertEquals(FogStyle.RAMPED_EXPONENTIAL_2, map(39, 6, 1, NO_HEIGHT, NO_LINEAR, 1).style);
	}

	@Test
	void theOpacityCapOutsideZeroToOneIsNoCap() {
		assertEquals(0.5f, map(39, 1, 0.5f, NO_HEIGHT, NO_LINEAR, 0.5f).maxOpacity);
		assertEquals(1f, map(39, 1, 0.5f, NO_HEIGHT, NO_LINEAR, 0).maxOpacity);
		assertEquals(1f, map(39, 1, 0.5f, NO_HEIGHT, NO_LINEAR, 2).maxOpacity);
	}

	@Test
	void theDrawOverSkyFlagIsKept() {
		assertTrue(FogSettings.ofMapInformation(39, 1, Z_RANGE, 0, ORANGE_STORED, NO_HEIGHT, NO_LINEAR, 1,
				true).drawOverSky);
		assertFalse(map(39, 1, 0, NO_HEIGHT, NO_LINEAR, 1).drawOverSky);
	}
}
