package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ItemPickupLayoutTest {
	private static final float D = 80;

	private static ItemPickupLayout place(final int max, final float[] xs, final float[] ys,
			final ItemPickupLayout.Blocker blocker) {
		final ItemPickupLayout layout = new ItemPickupLayout(max);
		layout.place(xs, ys, xs.length, D, 0, 0, 1600, 700, 800, 350, blocker);
		return layout;
	}

	@Test
	void aButtonStandsAboveItsItem() {
		final ItemPickupLayout layout = place(5, new float[] { 800 }, new float[] { 400 }, null);
		assertEquals(1, layout.size);
		assertEquals(800, layout.x[0], 0.01f);
		assertEquals(400 - (ItemPickupLayout.LIFT * D), layout.y[0], 0.01f);
	}

	@Test
	void theItemsNearestTheMiddleKeepTheirButtonsWhenThereAreTooMany() {
		final float[] xs = { 100, 1500, 700, 900, 300, 1200, 800 };
		final float[] ys = new float[xs.length];
		java.util.Arrays.fill(ys, 450);
		final ItemPickupLayout layout = place(3, xs, ys, null);
		assertEquals(3, layout.size);
		final java.util.Set<Integer> shown = new java.util.HashSet<>();
		for (int i = 0; i < layout.size; i++) {
			shown.add(layout.lead[i]);
		}
		assertEquals(new java.util.HashSet<>(java.util.Arrays.asList(6, 2, 3)), shown);
	}

	@Test
	void closeItemsShareOneButtonThatCountsThem() {
		final ItemPickupLayout layout = place(5, new float[] { 800, 830, 810 }, new float[] { 450, 440, 460 }, null);
		assertEquals(1, layout.size);
		assertEquals(3, layout.count[0]);
		assertEquals(1, layout.lead[0], "the one nearest the middle of the screen leads");
	}

	@Test
	void aButtonMovesAwayFromWhatBlocksItAndIsDroppedWhenNothingIsFree() {
		final ItemPickupLayout.Blocker aboveTheItem = (x, y, r) -> Math.abs(x - 800) < 10 && Math.abs(y - (450 - 68)) < 10;
		final ItemPickupLayout moved = place(5, new float[] { 800 }, new float[] { 450 }, aboveTheItem);
		assertEquals(1, moved.size);
		assertTrue((Math.abs(moved.x[0] - 800) > 10) || (Math.abs(moved.y[0] - (450 - 68)) > 10));
		final ItemPickupLayout none = place(5, new float[] { 800 }, new float[] { 450 }, (x, y, r) -> true);
		assertEquals(0, none.size);
	}

	@Test
	void itemsOutsideTheFreePartOfTheScreenGetNoButtonAndEdgeButtonsStayInside() {
		final ItemPickupLayout layout = place(5, new float[] { 800, 5, 800 }, new float[] { 750, 300, 20 }, null);
		for (int i = 0; i < layout.size; i++) {
			assertTrue(layout.x[i] >= (D / 2));
			assertTrue(layout.y[i] >= (D / 2));
			assertTrue(layout.y[i] <= (700 - (D / 2)));
			assertFalse(layout.lead[i] == 0, "item below the console");
		}
		assertEquals(2, layout.size);
	}

	@Test
	void buttonsNeverOverlapAndAPressFindsTheNearestOne() {
		final ItemPickupLayout layout = place(5, new float[] { 800, 900, 1000 }, new float[] { 450, 450, 450 }, null);
		for (int i = 0; i < layout.size; i++) {
			for (int j = i + 1; j < layout.size; j++) {
				final float dx = layout.x[i] - layout.x[j];
				final float dy = layout.y[i] - layout.y[j];
				assertTrue(Math.sqrt((dx * dx) + (dy * dy)) >= (D * 0.9f));
			}
		}
		assertEquals(0, layout.buttonAt(layout.x[0] + 2, layout.y[0], D));
		assertEquals(-1, layout.buttonAt(0, 0, D));
	}
}
