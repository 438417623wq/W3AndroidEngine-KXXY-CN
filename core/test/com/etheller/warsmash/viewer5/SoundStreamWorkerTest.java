package com.etheller.warsmash.viewer5;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SoundStreamWorkerTest {
	private static final class FakeBackend implements SoundStreamWorker.Backend {
		private final List<String> calls = Collections.synchronizedList(new ArrayList<>());
		private final List<Thread> threads = Collections.synchronizedList(new ArrayList<>());
		private int nextStream = 100;
		private int playResult = -1;
		private CountDownLatch gate;

		@Override
		public int play(final int sampleId, final float left, final float right, final int loop, final float rate) {
			this.threads.add(Thread.currentThread());
			final int id = this.playResult >= 0 ? this.playResult : this.nextStream++;
			this.calls.add("play " + sampleId + " " + left + " " + right + " " + loop + " " + rate + " -> " + id);
			return id;
		}

		@Override
		public void stop(final int streamId) {
			this.calls.add("stop " + streamId);
		}

		@Override
		public void pause(final int streamId) {
			this.calls.add("pause " + streamId);
		}

		@Override
		public void resume(final int streamId) {
			this.calls.add("resume " + streamId);
		}

		@Override
		public void setLoop(final int streamId, final int loop) {
			this.calls.add("loop " + streamId + " " + loop);
		}

		@Override
		public void setRate(final int streamId, final float rate) {
			this.calls.add("rate " + streamId + " " + rate);
		}

		@Override
		public void setVolume(final int streamId, final float left, final float right) {
			this.calls.add("volume " + streamId + " " + left + " " + right);
		}

		@Override
		public void autoPause() {
			this.calls.add("autoPause");
		}

		@Override
		public void autoResume() {
			this.calls.add("autoResume");
		}

		@Override
		public void unload(final int sampleId) {
			if (sampleId == 0) {
				try {
					this.gate.await();
				}
				catch (final InterruptedException e) {
					throw new IllegalStateException(e);
				}
				return;
			}
			this.calls.add("unload " + sampleId);
		}
	}

	private final FakeBackend backend = new FakeBackend();
	private final AtomicLong now = new AtomicLong(1000);
	private final AtomicBoolean background = new AtomicBoolean();
	private final List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
	private SoundStreamWorker worker;

	@BeforeEach
	void start() {
		this.worker = new SoundStreamWorker("test-worker", this.backend, this.background::get, this.now::get, 500,
				this.errors::add);
	}

	@AfterEach
	void end() {
		this.worker.shutdown();
	}

	// Holds the worker until the gate opens, so that what follows is queued before any of it runs.
	private void block() {
		this.backend.gate = new CountDownLatch(1);
		this.worker.unload(0);
	}

	private void drain() throws InterruptedException {
		assertTrue(this.worker.await(5000));
	}

	private SoundStreamWorker.Stream stream(final boolean looping) {
		return new SoundStreamWorker.Stream(7, 0.5f, 1.25f, 0, looping, this.now.get());
	}

	@Test
	void playRunsOnTheWorkerNotOnTheCaller() throws InterruptedException {
		this.worker.play(stream(false), () -> {
		});
		drain();
		assertEquals(1, this.backend.threads.size());
		assertNotEquals(Thread.currentThread(), this.backend.threads.get(0));
	}

	@Test
	void aSlowWorkerDoesNotQueueMoreOneShotPlaysThanItsLimitAndKeepsTheLoops() throws InterruptedException {
		block();
		final AtomicLong notPlayed = new AtomicLong();
		for (int i = 0; i < SoundStreamWorker.MAX_QUEUED_CALLS + 10; i++) {
			this.worker.play(stream(false), notPlayed::incrementAndGet);
		}
		final SoundStreamWorker.Stream loop = stream(true);
		this.worker.play(loop, notPlayed::incrementAndGet);
		assertTrue(notPlayed.get() >= 9);
		this.backend.gate.countDown();
		drain();
		assertNotEquals(0, loop.streamId());
		assertTrue(this.backend.calls.size() <= SoundStreamWorker.MAX_QUEUED_CALLS + 2);
	}

	@Test
	void callerIsNotHeldByASlowWorker() throws InterruptedException {
		block();
		final SoundStreamWorker.Stream stream = stream(false);
		this.worker.play(stream, () -> {
		});
		this.worker.setVolume(stream, 0, 0.25f);
		assertEquals(0, stream.streamId());
		this.backend.gate.countDown();
		drain();
		assertEquals(100, stream.streamId());
		assertEquals(List.of("play 7 0.25 0.25 0 1.25 -> 100", "volume 100 0.25 0.25"), this.backend.calls);
	}

	@Test
	void changesAreCarriedOutAfterTheStartInTheOrderAsked() throws InterruptedException {
		block();
		final SoundStreamWorker.Stream stream = stream(true);
		this.worker.play(stream, () -> {
		});
		this.worker.setPitch(stream, 0.9f);
		this.worker.setVolume(stream, 0.5f, 0.8f);
		this.worker.pause(stream);
		this.worker.resume(stream);
		this.worker.setLooping(stream, false);
		this.backend.gate.countDown();
		drain();
		assertEquals(List.of(
				// the start sees the settings of the moment it runs, and the changes follow it
				"play 7 0.4 0.8 0 0.9 -> 100", "rate 100 0.9", "volume 100 0.4 0.8", "pause 100", "resume 100",
				"loop 100 0"),
				this.backend.calls);
	}

	@Test
	void stopAfterTheStartStopsThePoolsStream() throws InterruptedException {
		final SoundStreamWorker.Stream stream = stream(true);
		this.worker.play(stream, () -> {
		});
		drain();
		this.worker.stop(stream);
		drain();
		assertEquals(List.of("play 7 0.5 0.5 -1 1.25 -> 100", "stop 100"), this.backend.calls);
	}

	@Test
	void stoppedBeforeItStartedNeverStarts() throws InterruptedException {
		block();
		final SoundStreamWorker.Stream first = stream(false);
		final SoundStreamWorker.Stream second = stream(false);
		this.worker.play(first, () -> {
		});
		this.worker.play(second, () -> {
		});
		this.worker.stop(second);
		this.backend.gate.countDown();
		drain();
		assertEquals(List.of("play 7 0.5 0.5 0 1.25 -> 100"), this.backend.calls);
		assertEquals(0, second.streamId());
		assertTrue(second.isCancelled());
	}

	@Test
	void stoppedBeforeItWasAskedToStartNeverStartsEither() throws InterruptedException {
		final SoundStreamWorker.Stream stream = stream(false);
		this.worker.stop(stream);
		this.worker.play(stream, () -> {
		});
		drain();
		assertTrue(this.backend.calls.isEmpty());
	}

	@Test
	void pausedBeforeItStartedStartsPaused() throws InterruptedException {
		final SoundStreamWorker.Stream stream = stream(false);
		this.worker.pause(stream);
		this.worker.play(stream, () -> {
		});
		drain();
		assertEquals(List.of("play 7 0.5 0.5 0 1.25 -> 100", "pause 100"), this.backend.calls);
	}

	@Test
	void changesBeforeTheStartAreOnlySettings() throws InterruptedException {
		final SoundStreamWorker.Stream stream = stream(false);
		this.worker.setVolume(stream, 0, 0.2f);
		this.worker.setPitch(stream, 2f);
		drain();
		assertTrue(this.backend.calls.isEmpty());
		assertEquals(0.2f, stream.volume());
		assertEquals(2f, stream.pitch());
	}

	@Test
	void volumeAndPitchChangesMadeBeforeTheWorkerGetsThereAreOneCall() throws InterruptedException {
		final SoundStreamWorker.Stream stream = stream(true);
		this.worker.play(stream, () -> {
		});
		drain();
		block();
		for (int i = 1; i <= 50; i++) {
			this.worker.setVolume(stream, 0, i / 100f);
			this.worker.setPitch(stream, 1 + i / 100f);
		}
		this.backend.gate.countDown();
		drain();
		assertEquals(3, this.backend.calls.size());
		assertEquals("volume 100 0.5 0.5", this.backend.calls.get(1));
		assertEquals("rate 100 1.5", this.backend.calls.get(2));
	}

	@Test
	void panSplitsTheVolume() throws InterruptedException {
		block();
		final SoundStreamWorker.Stream stream = new SoundStreamWorker.Stream(3, 1, 1, 0.5f, false, this.now.get());
		this.worker.play(stream, () -> {
		});
		this.worker.setVolume(stream, -0.5f, 0.5f);
		this.backend.gate.countDown();
		drain();
		assertEquals(List.of("play 3 0.5 0.25 0 1.0 -> 100", "volume 100 0.5 0.25"), this.backend.calls);
	}

	@Test
	void aSoundNotStartedByThePoolIsReported() throws InterruptedException {
		this.backend.playResult = 0;
		final List<String> told = Collections.synchronizedList(new ArrayList<>());
		final SoundStreamWorker.Stream stream = stream(false);
		this.worker.play(stream, () -> told.add("not played"));
		drain();
		assertEquals(List.of("not played"), told);
		assertEquals(0, stream.streamId());
		assertEquals(1, this.backend.calls.size());
	}

	@Test
	void aSoundOnceAndTooLateIsDroppedButALoopIsNot() throws InterruptedException {
		final SoundStreamWorker.Stream once = stream(false);
		final SoundStreamWorker.Stream loop = stream(true);
		this.now.set(1000 + 501);
		final List<String> told = Collections.synchronizedList(new ArrayList<>());
		this.worker.play(once, () -> told.add("late"));
		this.worker.play(loop, () -> told.add("loop"));
		drain();
		assertEquals(List.of("late"), told);
		assertEquals(1, this.backend.calls.size());
		assertTrue(this.backend.calls.get(0).contains("-1"));
	}

	@Test
	void aStreamStartedInTheBackgroundIsHeld() throws InterruptedException {
		this.background.set(true);
		this.worker.play(stream(false), () -> {
		});
		drain();
		assertEquals(List.of("play 7 0.5 0.5 0 1.25 -> 100", "autoPause"), this.backend.calls);
	}

	@Test
	void pauseAndResumeAllAndUnloadKeepTheirPlace() throws InterruptedException {
		this.worker.play(stream(false), () -> {
		});
		this.worker.autoPause();
		this.worker.autoResume();
		this.worker.unload(7);
		drain();
		assertEquals(List.of("play 7 0.5 0.5 0 1.25 -> 100", "autoPause", "autoResume", "unload 7"),
				this.backend.calls);
	}

	@Test
	void aFailingCallDoesNotEndTheWorker() throws InterruptedException {
		this.backend.playResult = 0;
		this.worker.play(stream(false), () -> {
			throw new IllegalStateException("x");
		});
		drain();
		assertEquals(1, this.errors.size());
		this.backend.playResult = -1;
		this.worker.play(stream(false), () -> {
		});
		drain();
		assertEquals(2, this.backend.calls.size());
	}
}
