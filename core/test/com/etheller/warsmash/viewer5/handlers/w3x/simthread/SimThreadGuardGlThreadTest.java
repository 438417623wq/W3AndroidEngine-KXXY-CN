package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

/** Only the screen's render thread may upload icon textures; other threads must wait for it. */
class SimThreadGuardGlThreadTest {
	@Test
	void onlyTheRegisteredRenderThreadIsTheGlThread() throws InterruptedException {
		SimThreadGuard.reset();
		try {
			assertTrue(SimThreadGuard.onGlThread());
			final Thread render = Thread.currentThread();
			SimThreadGuard.registerGl(render);
			assertTrue(SimThreadGuard.onGlThread());
			final AtomicBoolean other = new AtomicBoolean(true);
			final Thread worker = new Thread(() -> other.set(SimThreadGuard.onGlThread()), "warsmash-sim-test");
			worker.start();
			worker.join();
			assertFalse(other.get());
		}
		finally {
			SimThreadGuard.reset();
		}
	}
}
