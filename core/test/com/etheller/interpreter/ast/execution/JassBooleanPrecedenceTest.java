package com.etheller.interpreter.ast.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;

import net.warsmash.parsers.jass.SmashJassParser;

/**
 * JASS reads "or" before "and": "a and b or c" is "a and (b or c)".
 */
class JassBooleanPrecedenceTest {
	private static final String SCRIPT = String.join("\n", //
			"globals", //
			"    boolean gT = true", //
			"    boolean gF = false", //
			"    real gKk = 0.0", //
			"    real gVh = 0.03125", //
			"    real gKl = 0.03125", //
			"    boolean orAnd = false", //
			"    boolean orAnd2 = false", //
			"    boolean andOr = false", //
			"    boolean andOr2 = false", //
			"    boolean notAnd = true", //
			"    boolean stage = true", //
			"    boolean limit = true", //
			"    boolean low = true", //
			"    boolean inside = false", //
			"    boolean grouped = false", //
			"    boolean chain = false", //
			"endglobals", //
			"function Run takes nothing returns nothing", //
			"    set orAnd = gT or gF and gF", //
			"    set orAnd2 = gF or gT and gT", //
			"    set andOr = gF and gF or gT", //
			"    set andOr2 = gT and gF or gT", //
			"    set notAnd = not gT and gF", //
			"    set stage = not (gKk <= 0. and gVh > 0.) and gKl == gKk or gKl > gKk", //
			"    set low = 1. == 3. or 1. > 3. and 1. == 8. or 1. < 8. and gF", //
			"    set inside = 5. == 3. or 5. > 3. and 5. == 8. or 5. < 8.", //
			"    set grouped = (gT or gF) and (gF or gF)", //
			"    set chain = gF and gT or gT and gT or gF", //
			"endfunction", //
			"");

	private static boolean global(final JassProgram program, final String name) {
		return program.getGlobalScope().getGlobal(name).visit(BooleanJassValueVisitor.getInstance());
	}

	@Test
	void orIsReadBeforeAnd() throws Exception {
		final JassProgram program = new JassProgram();
		new SmashJassParser(new StringReader(SCRIPT)).scanAndParse("test.j", program);
		program.initialize();
		final JassThread thread = program.getGlobalScope().createThread("Run", Collections.emptyList(),
				TriggerExecutionScope.EMPTY);
		program.getGlobalScope().runThreadUntilCompletion(thread);
		assertEquals(false, global(program, "orAnd"));
		assertEquals(true, global(program, "orAnd2"));
		assertEquals(false, global(program, "andOr"));
		assertEquals(true, global(program, "andOr2"));
		assertEquals(false, global(program, "notAnd"));
		// A stage without a limit: the length only counts when there is one.
		assertEquals(false, global(program, "stage"));
		assertEquals(false, global(program, "low"));
		assertEquals(true, global(program, "inside"));
		assertEquals(false, global(program, "grouped"));
		// F and (T or T) and (T or F)
		assertEquals(false, global(program, "chain"));
	}
}
