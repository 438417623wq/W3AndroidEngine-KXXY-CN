package com.etheller.interpreter.ast.execution;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProgram;

import net.warsmash.parsers.jass.SmashJassParser;

/**
 * A thread stopped on the operation limit says which function ran away and who called it.
 */
class JassOpLimitLogTest {
	private static final String SCRIPT = String.join("\n", //
			"globals", //
			"    integer i = 0", //
			"endglobals", //
			"function Spin takes nothing returns nothing", //
			"    loop", //
			"        set i = i + 1", //
			"    endloop", //
			"endfunction", //
			"function Outer takes nothing returns nothing", //
			"    call Spin()", //
			"endfunction", //
			"");

	@Test
	void stoppedThreadNamesFunctionAndCaller() throws Exception {
		final JassProgram program = new JassProgram();
		new SmashJassParser(new StringReader(SCRIPT)).scanAndParse("test.j", program);
		program.initialize();
		final JassThread thread = program.getGlobalScope().createThread("Outer", Collections.emptyList(),
				TriggerExecutionScope.EMPTY);
		final PrintStream previous = System.err;
		final ByteArrayOutputStream captured = new ByteArrayOutputStream();
		System.setErr(new PrintStream(captured, true));
		try {
			program.getGlobalScope().runThreadUntilCompletion(thread);
		}
		finally {
			System.setErr(previous);
		}
		final String log = captured.toString();
		assertTrue(thread.isHalted());
		assertTrue(log.contains("operation limit in Spin (test.j:"), log);
		assertTrue(log.contains(" <- Outer ("), log);
	}
}
