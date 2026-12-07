package com.etheller.warsmash.parsers.jass;

import java.util.function.Supplier;

import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;

/**
 * Where a script native hands over what only the render side can do: changing a peer or the world's look, reading what
 * a peer shows. The game runs the simulation and the drawing in one thread, so the work runs in place.
 */
final class RenderSide {
	/** What a native changes of the picture. */
	static final int WORLD = 0;
	/** What a native shows as text. */
	static final int TEXT = 1;

	private RenderSide() {
	}

	static RenderSide of(final War3MapViewer viewer) {
		return new RenderSide();
	}

	/** A change of what is drawn; what it captures must be values. */
	void post(final int code, final Runnable change) {
		change.run();
	}

	/** A change the caller needs done before it goes on. */
	void run(final String why, final Runnable change) {
		change.run();
	}

	/** A read of what is drawn. */
	<T> T call(final String why, final Supplier<T> read) {
		return read.get();
	}

	/** A native that is render work from beginning to end. */
	JassFunction wholly(final String name, final JassFunction function) {
		return function;
	}
}
