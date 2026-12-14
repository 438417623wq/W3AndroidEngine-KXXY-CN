package com.etheller.interpreter.ast.execution;

import com.etheller.interpreter.ast.execution.instruction.BeginFunctionInstruction;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassSettings;
import com.etheller.warsmash.util.Log;

public class JassThread {
	private static final int MAX_STACK_LOG = 6;
	public JassStackFrame stackFrame;
	public GlobalScope globalScope;
	public TriggerExecutionScope triggerScope;
	public int instructionPtr;
	public boolean sleeping = false;
	/**
	 * Operations since the thread started or last waited, counted as in the original game (see
	 * {@link com.etheller.interpreter.ast.util.JassSettings#OP_LIMIT}).
	 */
	public int opCount;
	public JassThread parent;
	private boolean sleepEndsThread;
	private boolean halted;
	private ThreadContinuation continuation;
	/** For a thread made to run one function to its return value: the frame the function runs in, and its caller. */
	private JassStackFrame callFrame;
	private JassStackFrame baseFrame;

	public JassThread(final JassStackFrame stackFrame, final GlobalScope globalScope,
			final TriggerExecutionScope triggerScope, final int instructionPtr) {
		this.stackFrame = stackFrame;
		this.globalScope = globalScope;
		this.triggerScope = triggerScope;
		this.instructionPtr = instructionPtr;
	}

	/** Marks a thread made by {@code createThreadCapturingReturnValue}, whose two frames can be used again. */
	public void rememberCapturingFrames() {
		this.callFrame = this.stackFrame;
		this.baseFrame = this.stackFrame.stackBase;
	}

	/** Whether the thread ran its function to the return and holds nothing else. */
	boolean isReusable() {
		return (this.callFrame != null) && (this.instructionPtr == -1) && !this.sleeping && !this.halted
				&& (this.continuation == null) && (this.stackFrame == this.baseFrame)
				&& (this.baseFrame.stackBase == null) && (this.callFrame.stackBase == this.baseFrame);
	}

	/** Back to the state {@code createThreadCapturingReturnValue} makes; the caller then starts the function. */
	void resetForCapturing(final GlobalScope globalScope, final TriggerExecutionScope triggerScope) {
		this.baseFrame.resetForReuse();
		this.callFrame.resetForReuse();
		this.callFrame.stackBase = this.baseFrame;
		this.stackFrame = this.callFrame;
		this.globalScope = globalScope;
		this.triggerScope = triggerScope;
		this.instructionPtr = -1;
		this.sleeping = false;
		this.opCount = 0;
		this.parent = null;
	}

	public void setSleeping(final boolean sleeping) {
		this.sleeping = sleeping;
		if (sleeping) {
			this.opCount = 0;
			for (JassStackFrame frame = this.stackFrame; frame != null; frame = frame.stackBase) {
				frame.countLocalStartingValues();
			}
		}
	}

	/**
	 * Counts the instruction's operations and stops the thread when it goes over the limit, as the original game
	 * does: silently, while the game and other threads, also the one that started this one, go on.
	 *
	 * @return false if the thread was stopped and the instruction must not run
	 */
	public boolean countOps(final int opCost) {
		if ((this.opCount += opCost) >= JassSettings.OP_LIMIT) {
			Log.warn("JASS thread stopped: operation limit in " + describeCallStack());
			halt();
			return false;
		}
		return true;
	}

	/** The running function and the ones that called it, innermost first; built only when a thread is stopped. */
	public String describeCallStack() {
		final StringBuilder stack = new StringBuilder();
		int shown = 0;
		for (JassStackFrame frame = this.stackFrame; frame != null; frame = frame.stackBase) {
			final BeginFunctionInstruction function = frame.functionNameMetaData;
			if (function == null) {
				continue;
			}
			if (shown == MAX_STACK_LOG) {
				stack.append(" <- ...");
				break;
			}
			if (shown++ > 0) {
				stack.append(" <- ");
			}
			stack.append(function.getName()).append(" (").append(function.getSourceFile()).append(':')
					.append(function.getLineNo()).append(')');
		}
		return shown == 0 ? "<unknown function>" : stack.toString();
	}

	public boolean isSleeping() {
		return this.sleeping;
	}

	/**
	 * Called when the current function returns; a thread that runs several functions in a row starts the next one
	 * here.
	 *
	 * @return true if the thread has more to run
	 */
	public boolean advance() {
		return resumeContinuation();
	}

	/** The code this thread runs in place of instructions (Lua), or null. */
	public ThreadContinuation getContinuation() {
		return this.continuation;
	}

	public void setContinuation(final ThreadContinuation continuation) {
		this.continuation = continuation;
	}

	/**
	 * Runs the continuation up to its end or to the next sleep.
	 *
	 * @return true if it is not finished
	 */
	protected final boolean resumeContinuation() {
		final ThreadContinuation current = this.continuation;
		if (current == null) {
			return false;
		}
		final boolean more;
		try {
			more = current.resume(this);
		}
		catch (final RuntimeException | Error e) {
			this.continuation = null;
			throw e;
		}
		if (!more && (this.continuation == current)) {
			this.continuation = null;
		}
		return more;
	}

	public void setSleepEndsThread(final boolean sleepEndsThread) {
		this.sleepEndsThread = sleepEndsThread;
	}

	/**
	 * The map's main function and timer callbacks cannot wait: a sleep in them stops the thread for good.
	 */
	public boolean isSleepEndsThread() {
		return this.sleepEndsThread;
	}

	public void halt() {
		this.halted = true;
		this.sleeping = true;
	}

	public boolean isHalted() {
		return this.halted;
	}
}
