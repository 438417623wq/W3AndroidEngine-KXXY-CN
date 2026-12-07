package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import java.util.function.Supplier;

/**
 * How script natives that draw or lay out things (frames, effects, doodads, the terrain fog) reach the render side.
 * The game runs the simulation and the drawing in one thread, so a command runs at once and a call answers at once.
 */
public final class RenderCommands {
	public boolean isQueued() {
		return false;
	}

	/** A change for the render side that nothing reads back at once. */
	public void send(final Runnable command) {
		command.run();
	}

	/** Work whose result the script needs now. */
	public <T> T call(final String why, final Supplier<T> work) {
		return work.get();
	}
}
