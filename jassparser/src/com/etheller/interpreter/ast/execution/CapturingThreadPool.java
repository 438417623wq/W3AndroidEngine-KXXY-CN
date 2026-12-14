package com.etheller.interpreter.ast.execution;

import java.util.ArrayList;

import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProfiler;
import com.etheller.interpreter.ast.value.CodeJassValue;

/**
 * Threads that run one function to its return value (a filter or condition): a thread that finished normally is set
 * back to the state of a new one and used for the next call, so a filter does not allocate a thread and two frames
 * every time. A call nested in a running one takes another thread, as a thread leaves the pool while it runs.
 */
public final class CapturingThreadPool {
	private final ArrayList<JassThread> idle = new ArrayList<>();

	public JassThread take(final GlobalScope globalScope, final CodeJassValue code,
			final TriggerExecutionScope triggerScope) {
		final int last = this.idle.size() - 1;
		if (last < 0) {
			return globalScope.createThreadCapturingReturnValue(code, triggerScope);
		}
		final JassThread thread = this.idle.remove(last);
		thread.resetForCapturing(globalScope, triggerScope);
		code.startOn(thread);
		return thread;
	}

	/** Takes the thread back after its call returned; one that slept, stopped or has other work stays out. */
	public void give(final JassThread thread) {
		if (JassProfiler.ENABLED || !thread.isReusable()) {
			return;
		}
		this.idle.add(thread);
	}
}
