package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

/**
 * Marks which thread a piece of code belongs to. The game's simulation runs in the frame here, so there is only one
 * thread and the marks check nothing; the build that runs the simulation on a thread of its own makes them real, and
 * the code that crosses between the two sides is written against these calls in both.
 */
public final class SimThreadGuard {
	public static final boolean ENABLED = false;

	private SimThreadGuard() {
	}

	public static void registerSim(final Thread thread) {
	}

	public static void registerGl(final Thread thread) {
	}

	public static void reset() {
	}

	public static void renderOwnsSimulation(final boolean owns) {
	}

	public static void renderHoldsSimulation(final boolean holds) {
	}

	/** Code that reads or writes simulation state. */
	public static void assertSim() {
	}

	/** Code that touches GL, the interface or render peers. */
	public static void assertGl() {
	}

	/** A call counted without a wait of its own (collect mode). */
	public static void count(final String kind, final String what) {
	}
}
