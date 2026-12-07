package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FrameSamplerTest {
	private static final long MS = 1_000_000L;

	@Test
	void figuresRenewTwiceASecond() {
		final FrameSampler sampler = new FrameSampler();
		long now = 5_000 * MS;
		assertFalse(sampler.frame(now));
		int renewed = 0;
		for (int i = 0; i < 120; i++) {
			now += 10 * MS;
			if (sampler.frame(now)) {
				renewed++;
			}
		}
		assertEquals(2, renewed);
		assertEquals(100f, sampler.fps(), 0.5f);
		assertEquals(10f, sampler.averageMs(), 0.01f);
		assertEquals(10f, sampler.worstMs(), 0.01f);
	}

	@Test
	void worstFrameIsKeptForTheLastSecond() {
		final FrameSampler sampler = new FrameSampler();
		long now = 1_000 * MS;
		sampler.frame(now);
		now += 80 * MS;
		sampler.frame(now);
		while (!sampler.frame(now += 10 * MS)) {
			// the first half second ends
		}
		assertEquals(80f, sampler.worstMs(), 0.01f);
		while (!sampler.frame(now += 10 * MS)) {
			// the second one: the slow frame still counts
		}
		assertEquals(80f, sampler.worstMs(), 0.01f);
		while (!sampler.frame(now += 10 * MS)) {
			// the third: it has aged out
		}
		assertEquals(10f, sampler.worstMs(), 0.01f);
	}

	@Test
	void resetForgetsTheGap() {
		final FrameSampler sampler = new FrameSampler();
		sampler.frame(1_000 * MS);
		sampler.reset();
		assertFalse(sampler.frame(900_000 * MS));
		assertTrue(sampler.fps() == 0);
	}
}
