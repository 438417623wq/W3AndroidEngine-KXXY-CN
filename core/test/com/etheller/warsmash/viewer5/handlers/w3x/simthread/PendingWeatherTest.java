package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponentWeather;

/** A script's weather handle with a real queued link: what the script reads does not wait for the render thread. */
class PendingWeatherTest {
	private static final class ListSink implements RenderEventSink {
		final List<RenderEvent> events = new ArrayList<>();

		@Override
		public RenderEvent begin(final int code) {
			final RenderEvent event = new RenderEvent();
			event.code = code;
			return event;
		}

		@Override
		public void emit(final RenderEvent event) {
			this.events.add(event);
		}

		void playAll() {
			for (final RenderEvent event : this.events) {
				((Runnable) event.o0).run();
			}
			this.events.clear();
		}
	}

	private static final class Made implements SimulationRenderComponentWeather {
		boolean enabled;
		boolean removed;

		@Override
		public void setEnabled(final boolean enabled) {
			this.enabled = enabled;
		}

		@Override
		public void remove() {
			this.removed = true;
		}

		@Override
		public boolean isRemoved() {
			return this.removed;
		}
	}

	private final ListSink sink = new ListSink();
	private final RenderCommands commands = LocalUiLink.queued(this.sink, null, () -> 0).commands();
	private final War3ID type = War3ID.fromString("RAhr");

	private PendingWeather pending(final Made made) {
		final PendingWeather pending = new PendingWeather(this.commands, this.type, 1, 2, 3, 4);
		this.commands.send(() -> pending.attach(made));
		return pending;
	}

	@Test
	void aWeatherNotMadeYetIsNotRemoved() {
		final PendingWeather pending = pending(new Made());
		assertFalse(pending.isRemoved(), "the creating command has not played");
		sink.playAll();
		assertFalse(pending.isRemoved());
	}

	@Test
	void removedIsTheScriptsAtOnceAndReachesTheWeatherWithTheFrame() {
		final Made made = new Made();
		final PendingWeather pending = pending(made);
		pending.remove();
		assertTrue(pending.isRemoved());
		assertFalse(made.removed);
		sink.playAll();
		assertTrue(made.removed, "the commands play in the order the script sent them");
	}

	@Test
	void enabledAndTheCreationDataAreKeptForASavedGame() {
		final PendingWeather pending = pending(new Made());
		pending.setEnabled(true);
		assertTrue(pending.isEnabled());
		assertEquals(this.type, pending.weatherId());
		assertArrayEquals(new float[] { 1, 2, 3, 4 }, pending.rect());
		final Made made = new Made();
		final PendingWeather second = pending(made);
		second.setEnabled(true);
		sink.playAll();
		assertTrue(made.enabled);
	}
}
