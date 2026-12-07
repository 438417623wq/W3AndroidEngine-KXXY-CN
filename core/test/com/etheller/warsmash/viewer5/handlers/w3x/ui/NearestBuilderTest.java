package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class NearestBuilderTest {
	@Test
	public void nearestWorkerWinsWhereverItStandsInTheSelection() {
		final float[] xs = { -450f, 60f, 350f };
		final float[] ys = { -350f, -350f, -350f };
		assertEquals(1, NearestBuilder.pick(xs, ys, 64f, -208f));
		assertEquals(0, NearestBuilder.pick(xs, ys, -400f, -208f));
		assertEquals(2, NearestBuilder.pick(xs, ys, 300f, -208f));
	}

	@Test
	public void equalDistanceKeepsTheEarlierWorker() {
		final float[] xs = { -100f, 100f };
		final float[] ys = { 0f, 0f };
		assertEquals(0, NearestBuilder.pick(xs, ys, 0f, 0f));
	}

	@Test
	public void singleWorkerIsAlwaysPicked() {
		assertEquals(0, NearestBuilder.pick(new float[] { 5f }, new float[] { 9f }, 1000f, 1000f));
	}
}
