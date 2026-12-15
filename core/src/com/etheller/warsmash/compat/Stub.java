package com.etheller.warsmash.compat;

import java.util.concurrent.atomic.AtomicInteger;

import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.warsmash.util.Log;

/**
 * A platform call this game has no code for. It is not an accident to be hidden: the call still answers the value the
 * declared type needs, and the reason it answers nothing is kept here, said once in the log and counted in the report,
 * so that a map that leans on it can be told apart from one that calls it in passing.
 */
public final class Stub {
	private final String name;
	private final String reason;
	private final JassValue value;
	private final AtomicInteger calls = new AtomicInteger();
	private volatile boolean said;

	Stub(final String name, final String reason, final JassValue value) {
		this.name = name;
		this.reason = reason;
		this.value = value;
	}

	public String getName() {
		return this.name;
	}

	public String getReason() {
		return this.reason;
	}

	public int getCalls() {
		return this.calls.get();
	}

	/** The value a call answers, after counting it; the first call says why there is nothing to answer. */
	JassValue answer() {
		this.calls.incrementAndGet();
		if (!this.said) {
			this.said = true;
			Log.info(this.name + ": " + this.reason);
		}
		return this.value;
	}
}
