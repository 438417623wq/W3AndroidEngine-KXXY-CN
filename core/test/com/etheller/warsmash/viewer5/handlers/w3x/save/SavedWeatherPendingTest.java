package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.LocalUiLink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.PendingWeather;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEventSink;

/** A weather a script made whose creating command has not been played yet is still saved. */
class SavedWeatherPendingTest {
	private static final RenderEventSink SINK = new RenderEventSink() {
		@Override
		public RenderEvent begin(final int code) {
			return new RenderEvent();
		}

		@Override
		public void emit(final RenderEvent event) {
		}
	};

	@Test
	void aPendingWeatherSavesAsTheWeatherItWillBeAndItsRemovalIsKept() {
		final PendingWeather pending = new PendingWeather(LocalUiLink.queued(SINK, null, () -> 0).commands(),
				War3ID.fromString("RAhr"), 0, 0, 10, 10);
		assertFalse(SavedWeather.of(pending).isRemoved());
		pending.remove();
		assertTrue(SavedWeather.of(pending).isRemoved());
	}
}
