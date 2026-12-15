package com.etheller.warsmash.util;

/**
 * Where a declared native that has no code is reported, so that a run can count what a map asked for and did not get.
 * The interpreter lives below the game and cannot see its report; the game sets the sink when it starts the board that
 * answers the platform's calls, and a caller that sets none leaves the log line as the only record.
 */
public final class NativeGapSink {
	public interface Sink {
		void missing(String name);
	}

	private static volatile Sink sink;

	private NativeGapSink() {
	}

	public static void set(final Sink missing) {
		sink = missing;
	}

	public static void report(final String name) {
		final Sink current = sink;
		if (current != null) {
			current.missing(name);
		}
	}
}
