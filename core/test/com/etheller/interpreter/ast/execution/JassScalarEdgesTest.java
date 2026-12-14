package com.etheller.interpreter.ast.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.RealJassValueVisitor;

import net.warsmash.parsers.jass.SmashJassParser;

/**
 * Implicit integer to real conversion places, a real returned from an integer, signed zero and null string joins, as
 * the original game (1.29) has them.
 */
class JassScalarEdgesTest {
	private static final String SCRIPT = String.join("\n", //
			"globals", //
			"    real gr = 5", //
			"    real array ra", //
			"    integer gi = 7", //
			"    string nul = null", //
			"    string emp = \"\"", //
			"    real r1 = -1", //
			"    real r2 = -1", //
			"    real r3 = -1", //
			"    real r4 = -1", //
			"    real r5 = -1", //
			"    real r6 = -1", //
			"    real r7 = -1", //
			"    real zero = 0.0", //
			"    real negzero = 1.0", //
			"    boolean b1 = false", //
			"    boolean b2 = false", //
			"    boolean b3 = false", //
			"    boolean b4 = false", //
			"    boolean b5 = false", //
			"    boolean b6 = false", //
			"endglobals", //
			"function Div takes real a, real b returns real", //
			"    return a / b", //
			"endfunction", //
			"function LocalInit takes nothing returns real", //
			"    local real l = 9", //
			"    return l / 2", //
			"endfunction", //
			"function RetLiteral takes nothing returns real", //
			"    return 7", //
			"endfunction", //
			"function RetBitsOfOne takes nothing returns real", //
			"    return 1065353216", //
			"endfunction", //
			"function RetVariable takes nothing returns real", //
			"    local integer k = 3", //
			"    return k", //
			"endfunction", //
			"function Places takes nothing returns nothing", //
			"    local real r", //
			"    set r = 7", //
			"    set r1 = r / 2", //
			"    set ra[1] = 7", //
			"    set r2 = ra[1] / 2", //
			"    set r3 = Div(7, 2)", //
			"    set r4 = Div(gi, 2)", //
			"    set r5 = gr / 2", //
			"    set r6 = LocalInit()", //
			"    set b1 = gi == 7.0", //
			"    set b2 = gi < 7.5", //
			"endfunction", //
			"function Returns takes nothing returns nothing", //
			"    set r1 = RetLiteral()", //
			"    set r2 = RetVariable()", //
			"    set r3 = RetBitsOfOne()", //
			"endfunction", //
			"function SignedZero takes nothing returns nothing", //
			"    set negzero = -zero", //
			"endfunction", //
			"function NullJoins takes nothing returns nothing", //
			"    set b1 = (nul + nul) == null", //
			"    set b2 = (nul + nul + nul) == null", //
			"    set b3 = (emp + nul) == null", //
			"    set b4 = (nul + emp) == null", //
			"    set b5 = (\"x\" + nul) == null", //
			"    set b6 = (nul + nul) == emp", //
			"endfunction", //
			"");

	private static JassProgram run(final String function) throws Exception {
		final JassProgram program = new JassProgram();
		new SmashJassParser(new StringReader(SCRIPT)).scanAndParse("test.j", program);
		program.initialize();
		final JassThread thread = program.getGlobalScope().createThread(function, Collections.emptyList(),
				TriggerExecutionScope.EMPTY);
		program.getGlobalScope().runThreadUntilCompletion(thread);
		return program;
	}

	private static double real(final JassProgram program, final String name) {
		return program.getGlobalScope().getGlobal(name).visit(RealJassValueVisitor.getInstance());
	}

	private static boolean bool(final JassProgram program, final String name) {
		return program.getGlobalScope().getGlobal(name).visit(BooleanJassValueVisitor.getInstance());
	}

	@Test
	void anIntegerBecomesARealWhereverARealIsExpected() throws Exception {
		final JassProgram program = run("Places");
		assertEquals(3.5, real(program, "r1"), 1e-6);
		assertEquals(3.5, real(program, "r2"), 1e-6);
		assertEquals(3.5, real(program, "r3"), 1e-6);
		assertEquals(3.5, real(program, "r4"), 1e-6);
		assertEquals(2.5, real(program, "r5"), 1e-6);
		assertEquals(4.5, real(program, "r6"), 1e-6);
		assertTrue(bool(program, "b1"));
		assertTrue(bool(program, "b2"));
	}

	@Test
	void anIntegerReturnedFromARealFunctionKeepsItsBits() throws Exception {
		final JassProgram program = run("Returns");
		// 7 and 3 read as floats below the smallest normal one, which is zero; the bits of 1.0 are 1.0.
		assertEquals(0, real(program, "r1"), 0);
		assertEquals(0, real(program, "r2"), 0);
		assertEquals(1, real(program, "r3"), 0);
	}

	@Test
	void negatingZeroGivesPositiveZero() throws Exception {
		final JassProgram program = run("SignedZero");
		assertEquals(0, Double.doubleToRawLongBits(real(program, "negzero")));
	}

	@Test
	void joiningTwoNullStringsGivesNull() throws Exception {
		final JassProgram program = run("NullJoins");
		assertTrue(bool(program, "b1"));
		assertTrue(bool(program, "b2"));
		assertFalse(bool(program, "b3"));
		assertFalse(bool(program, "b4"));
		assertFalse(bool(program, "b5"));
		assertFalse(bool(program, "b6"));
	}
}
