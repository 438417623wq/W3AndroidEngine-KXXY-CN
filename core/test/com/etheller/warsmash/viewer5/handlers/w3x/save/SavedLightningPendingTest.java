package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.LocalUiLink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.PendingLightning;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEventSink;

/** A lightning a script made whose creating command has not been played yet is saved with what the script asked. */
class SavedLightningPendingTest {
	private static final RenderEventSink SINK = new RenderEventSink() {
		@Override
		public RenderEvent begin(final int code) {
			return new RenderEvent();
		}

		@Override
		public void emit(final RenderEvent event) {
		}
	};

	private static PendingLightning pending() {
		return new PendingLightning(LocalUiLink.queued(SINK, null, () -> 0).commands(), "CLPB",
				new float[] { 1, 2, 3, 4, 5, 6 }, true);
	}

	@Test
	void aPendingLightningKeepsItsTypeColourAndWhereTheScriptMovedIt() {
		final PendingLightning pending = pending();
		pending.setColor(0.5f, 0.25f, 1f, 1f);
		pending.move(10, 20, 30, 40, 50, 60);
		final SavedLightning saved = SavedLightning.of(pending);
		assertFalse(saved.isRemoved());
		assertArrayEquals(new float[] { 0.5f, 0.25f, 1f, 1f }, saved.getColor());
		assertEquals(10f, pending.points()[0]);
		assertEquals(60f, pending.points()[5]);
		assertTrue(pending.isCheckVisibility());
	}

	@Test
	void aMoveWithoutHeightsLeavesThemToTheGroundAndRemovalIsKept() {
		final PendingLightning pending = pending();
		pending.move(7, 8, 9, 10);
		assertTrue(Float.isNaN(pending.points()[2]));
		assertTrue(Float.isNaN(pending.points()[5]));
		pending.remove();
		assertTrue(SavedLightning.of(pending).isRemoved());
	}
}
