package com.etheller.interpreter.ast.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.InstructionCodeJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.IntegerJassValueVisitor;

import net.warsmash.parsers.jass.SmashJassParser;

/** A filter run on a recycled thread gives what it gives on a new one, also when it nests or fails. */
class CapturingThreadPoolTest {
	private static final String SCRIPT = String.join("\n", //
			"globals", //
			"    integer gCalls = 0", //
			"    integer gSeen = 0", //
			"endglobals", //
			"function Odd takes nothing returns boolean", //
			"    local integer n = gCalls", //
			"    local integer m", //
			"    local boolean b = false", //
			"    set gCalls = gCalls + 1", //
			"    set m = n * 3", //
			"    set b = (m - (m / 2) * 2) == 1", //
			"    return b", //
			"endfunction", //
			"function Deep takes integer d returns integer", //
			"    local integer r = d", //
			"    if d > 0 then", //
			"        set r = Deep(d - 1) + 1", //
			"    endif", //
			"    return r", //
			"endfunction", //
			"function Deeper takes nothing returns boolean", //
			"    set gSeen = Deep(5)", //
			"    return gSeen == 5", //
			"endfunction", //
			"");

	private static JassProgram program() throws Exception {
		final JassProgram program = new JassProgram();
		new SmashJassParser(new StringReader(SCRIPT)).scanAndParse("test.j", program);
		program.initialize();
		return program;
	}

	private static InstructionCodeJassValue code(final JassProgram program, final String name) {
		return new InstructionCodeJassValue(program.getGlobalScope().getUserFunctionInstructionPtr(name));
	}

	private static boolean fresh(final JassProgram program, final InstructionCodeJassValue code) {
		final JassThread thread = program.getGlobalScope().createThreadCapturingReturnValue(code,
				TriggerExecutionScope.EMPTY);
		final JassValue value = program.getGlobalScope().runThreadUntilCompletionAndReadReturnValue(thread, "test",
				BooleanJassValue.FALSE);
		return value.visit(BooleanJassValueVisitor.getInstance());
	}

	@Test
	void recycledThreadReturnsWhatANewOneReturns() throws Exception {
		final JassProgram pooled = program();
		final JassProgram plain = program();
		final InstructionCodeJassValue pooledOdd = code(pooled, "Odd");
		final InstructionCodeJassValue plainOdd = code(plain, "Odd");
		final List<Boolean> a = new ArrayList<>();
		final List<Boolean> b = new ArrayList<>();
		for (int i = 0; i < 500; i++) {
			a.add(pooledOdd.callAndExecuteCapturingReturnValue(pooled.getGlobalScope(), TriggerExecutionScope.EMPTY,
					"test", BooleanJassValue.FALSE).visit(BooleanJassValueVisitor.getInstance()));
			b.add(fresh(plain, plainOdd));
		}
		assertEquals(b, a);
		assertEquals(500, pooled.getGlobalScope().getGlobal("gCalls").visit(IntegerJassValueVisitor.getInstance()));
	}

	@Test
	void threadsAreReusedAndNotShared() throws Exception {
		final JassProgram program = program();
		final CapturingThreadPool pool = new CapturingThreadPool();
		final InstructionCodeJassValue odd = code(program, "Odd");
		final JassThread first = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		final JassThread nested = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		assertNotSame(first, nested);
		program.getGlobalScope().runThreadUntilCompletionAndReadReturnValue(first, "test", BooleanJassValue.FALSE);
		pool.give(first);
		final JassThread again = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		assertSame(first, again);
		assertEquals(0, again.opCount);
	}

	@Test
	void sleepingOrStoppedThreadIsNotRecycled() throws Exception {
		final JassProgram program = program();
		final CapturingThreadPool pool = new CapturingThreadPool();
		final InstructionCodeJassValue odd = code(program, "Odd");
		final JassThread slept = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		program.getGlobalScope().runThreadUntilCompletionAndReadReturnValue(slept, "test", BooleanJassValue.FALSE);
		slept.setSleeping(true);
		pool.give(slept);
		final JassThread halted = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		assertNotSame(slept, halted);
		program.getGlobalScope().runThreadUntilCompletionAndReadReturnValue(halted, "test", BooleanJassValue.FALSE);
		halted.halt();
		pool.give(halted);
		final JassThread unfinished = pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY);
		assertNotSame(halted, unfinished);
		pool.give(unfinished);
		assertNotSame(unfinished, pool.take(program.getGlobalScope(), odd, TriggerExecutionScope.EMPTY));
	}

	@Test
	void deepCallsKeepTheirValuesAfterRecycling() throws Exception {
		final JassProgram program = program();
		final InstructionCodeJassValue deeper = code(program, "Deeper");
		for (int i = 0; i < 50; i++) {
			assertEquals(true, deeper.callAndExecuteCapturingReturnValue(program.getGlobalScope(),
					TriggerExecutionScope.EMPTY, "test", BooleanJassValue.FALSE)
					.visit(BooleanJassValueVisitor.getInstance()));
		}
		assertEquals(5, program.getGlobalScope().getGlobal("gSeen").visit(IntegerJassValueVisitor.getInstance()));
	}
}
