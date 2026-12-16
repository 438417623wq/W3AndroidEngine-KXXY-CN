package com.etheller.interpreter.ast.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.visitor.StringJassValueVisitor;

import net.warsmash.parsers.jass.SmashJassParser;

/**
 * Every type compared with null by == and !=, on either side, as the original game (1.29) has it: a real, an integer
 * and a boolean meet null as their zero, a code variable set to null equals null.
 */
class JassNullComparisonTest {
	private static final String SCRIPT = String.join("\n", //
			"globals", //
			"    real r0 = 0.0", //
			"    real r1 = 1.5", //
			"    real rs = 0.0005", //
			"    integer i0 = 0", //
			"    integer i7 = 7", //
			"    boolean bf = false", //
			"    boolean bt = true", //
			"    code cn = null", //
			"    string out = \"\"", //
			"endglobals", //
			"function B takes boolean b returns string", //
			"    if b then", //
			"        return \"1\"", //
			"    endif", //
			"    return \"0\"", //
			"endfunction", //
			"function Both takes real a, real b returns boolean", //
			"    return a != null and b != null", //
			"endfunction", //
			"function Reals takes nothing returns nothing", //
			"    set out = B(r0 == null) + B(r0 != null) + B(r1 == null) + B(r1 != null)", //
			"    set out = out + B(rs == null) + B(rs != null) + B(null == r0) + B(null != r1)", //
			"    set out = out + B(Both(0.0, 0.0)) + B(Both(1.0, 2.0))", //
			"endfunction", //
			"function Integers takes nothing returns nothing", //
			"    set out = B(i0 == null) + B(i7 != null) + B(null == i0) + B(null != i7)", //
			"endfunction", //
			"function Booleans takes nothing returns nothing", //
			"    set out = B(bf == null) + B(bt != null) + B(null == bf) + B(null != bt)", //
			"endfunction", //
			"function Noop takes nothing returns nothing", //
			"endfunction", //
			"function Codes takes nothing returns nothing", //
			"    local code c = function Noop", //
			"    set out = B(cn == null) + B(cn != null) + B(c == null) + B(c != null) + B(null == c)", //
			"endfunction", //
			"");

	private static String run(final String function) throws Exception {
		final JassProgram program = new JassProgram();
		new SmashJassParser(new StringReader(SCRIPT)).scanAndParse("test.j", program);
		program.initialize();
		final JassThread thread = program.getGlobalScope().createThread(function, Collections.emptyList(),
				TriggerExecutionScope.EMPTY);
		program.getGlobalScope().runThreadUntilCompletion(thread);
		return program.getGlobalScope().getGlobal("out").visit(StringJassValueVisitor.getInstance());
	}

	@Test
	void aRealMeetsNullAsZero() throws Exception {
		// == of reals allows a small difference, != does not.
		assertEquals("1001" + "1111" + "01", run("Reals"));
	}

	@Test
	void anIntegerMeetsNullAsZero() throws Exception {
		assertEquals("1111", run("Integers"));
	}

	@Test
	void aBooleanMeetsNullAsFalse() throws Exception {
		assertEquals("1111", run("Booleans"));
	}

	@Test
	void aCodeVariableSetToNullEqualsNull() throws Exception {
		assertEquals("10010", run("Codes"));
	}
}
