package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.LocalUiLink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEventSink;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.sound.SimSound;

/** The sound natives with a real queued link: the script's sound answers at once, the voice follows with the frame. */
class SoundVoicesQueuedTest {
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

	private static SimSound midi() {
		return new SimSound(SimSound.Kind.MIDI, "label", false, false, false, 0, 0, "", null, null, 10f);
	}

	@Test
	void aStartIsTheScriptsAtOnceAndTheVoicesWhenTheFramePlays() {
		final ListSink sink = new ListSink();
		final SoundVoices voices = new SoundVoices(null, null, LocalUiLink.queued(sink, null, () -> 0));
		final SimSound sound = midi();
		voices.start(sound, 5);
		assertTrue(sound.isPlaying(5), "the script sees the sound playing in the step it started it");
		assertNull(sound.getVoice(), "no voice before the frame is played");
		assertEquals(1, sink.events.size());
		assertEquals(RenderEvent.FRAME_COMMAND, sink.events.get(0).code);
		sink.playAll();
		assertNotNull(sound.getVoice());
	}

	@Test
	void changesReachTheVoiceInTheOrderTheScriptMadeThem() {
		final ListSink sink = new ListSink();
		final SoundVoices voices = new SoundVoices(null, null, LocalUiLink.queued(sink, null, () -> 0));
		final SimSound sound = midi();
		voices.apply(sound, s -> s.setDuration(3f));
		voices.apply(sound, s -> s.setDuration(4f));
		assertEquals(4f, sound.getDuration(), "the script reads its own last value");
		assertNull(sound.getVoice());
		sink.playAll();
		assertEquals(4f, sound.getVoice().getDuration());
	}

	@Test
	void aVoiceIsMadeOnceWhateverNumberOfChangesFollow() {
		final ListSink sink = new ListSink();
		final SoundVoices voices = new SoundVoices(null, null, LocalUiLink.queued(sink, null, () -> 0));
		final SimSound sound = midi();
		voices.apply(sound, s -> s.setDuration(3f));
		sink.playAll();
		final Object first = sound.getVoice();
		voices.start(sound, 7);
		sink.playAll();
		assertEquals(first, sound.getVoice());
	}
}
