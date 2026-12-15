package com.etheller.warsmash.viewer5.handlers.w3x;

import java.util.function.LongSupplier;

/** Limits extra live simulation work so draining a backlog cannot monopolize the drawing thread. */
final class SimulationCatchUpBudget {
	private static final long FRAME_NANOS = 3000000L;
	private final LongSupplier clock;
	private long started;
	private int remaining;

	SimulationCatchUpBudget() {
		this(System::nanoTime);
	}

	SimulationCatchUpBudget(final LongSupplier clock) {
		this.clock = clock;
	}

	void begin(final int requested) {
		this.remaining = Math.max(0, Math.min(2, requested));
		this.started = this.remaining > 0 ? this.clock.getAsLong() : 0;
	}

	boolean available() {
		return this.remaining > 0 && this.clock.getAsLong() - this.started < FRAME_NANOS;
	}

	void completed() {
		this.remaining--;
	}
}
