package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.definition.JassDefinitionBlock;
import com.etheller.interpreter.ast.util.JassProgram;

import net.warsmash.parsers.jass.SmashJassParser;

/**
 * Only the memory-access return signatures are refused: a code as an integer, an integer as a code, a whole array.
 * The handle and real returns that maps keep integer tables with are accepted.
 */
class ReturnTypeCheckTest {
	private static final String COMMON = String.join("\n", //
			"type agent extends handle", //
			"type widget extends agent", //
			"type unit extends widget", //
			"native GetTriggerUnit takes nothing returns unit", //
			"");

	private static String refusal(final String... map) throws Exception {
		final JassProgram engine = new JassProgram();
		new SmashJassParser(new StringReader(COMMON)).scanAndParse("common.j", engine);
		final List<JassDefinitionBlock> engineBlocks = new ArrayList<>(engine.everythingElse);
		final JassProgram script = new JassProgram();
		new SmashJassParser(new StringReader(COMMON + String.join("\n", map) + "\n")).scanAndParse("war3map.j", script);
		final List<JassDefinitionBlock> all = new ArrayList<>(script.everythingElse);
		return ReturnTypeCheck.refusal(engineBlocks, all.subList(engineBlocks.size(), all.size()));
	}

	@Test
	void aHandleReturnedAsAnIntegerIsAccepted() throws Exception {
		assertNull(refusal("function H2I takes handle h returns integer", " return h", " return 0", "endfunction"));
		assertNull(refusal("function U2I takes nothing returns integer", " return GetTriggerUnit()", " return 0",
				"endfunction"));
	}

	@Test
	void aRealStringOrBooleanReturnedAsAnIntegerIsAccepted() throws Exception {
		assertNull(refusal("function R2I takes real r returns integer", " return r", " return 0", "endfunction"));
		assertNull(refusal("function S2I takes string s returns integer", " return s", " return 0", "endfunction"));
		assertNull(refusal("function B2I takes boolean b returns integer", " return b", " return 0", "endfunction"));
	}

	@Test
	void anIntegerReturnedAsAStringOrAHandleIsAccepted() throws Exception {
		assertNull(refusal("function I2S takes integer i returns string", " return i", " return \"\"", "endfunction"));
		assertNull(refusal("function I2U takes integer i returns unit", " return i", " return null", "endfunction"));
	}

	@Test
	void aSubtypeAndAnIntegerForARealAreAccepted() throws Exception {
		assertNull(refusal("function U2W takes unit u returns widget", " return u", "endfunction",
				"function U2H takes unit u returns handle", " return u", "endfunction",
				"function I2R takes integer i returns real", " return i", "endfunction"));
	}

	@Test
	void aFunctionValueReturnedAsACodeIsAccepted() throws Exception {
		assertNull(refusal("function Foo takes nothing returns nothing", "endfunction",
				"function Get takes nothing returns code", " return function Foo", "endfunction"));
	}

	@Test
	void aCodeReturnedAsAnIntegerIsRefused() throws Exception {
		assertNotNull(refusal("function C2I takes code c returns integer", " return c", " return 0", "endfunction"));
	}

	@Test
	void aCodeGlobalReturnedAsAnIntegerInALoopIsRefused() throws Exception {
		assertNotNull(refusal("globals", " code g = null", "endglobals", "function C2I takes code c returns integer",
				" set g = c", " loop", " return g", " endloop", " return 0", "endfunction"));
	}

	@Test
	void anIntegerReturnedAsACodeIsRefused() throws Exception {
		assertNotNull(refusal("function I2C takes integer i returns code", " return i", " return null", "endfunction"));
	}

	@Test
	void anArrayReturnedAsAnIntegerIsRefused() throws Exception {
		assertNotNull(refusal("globals", " integer array a", "endglobals", "function A2I takes nothing returns integer",
				" return a", " return 0", "endfunction"));
	}

	@Test
	void anArrayElementReturnedIsAccepted() throws Exception {
		assertNull(refusal("globals", " integer array a", "endglobals", "function Get takes integer i returns integer",
				" return a[i]", "endfunction"));
	}

	@Test
	void aLocalHidesAGlobalOfAnotherType() throws Exception {
		assertNull(refusal("globals", " code c = null", "endglobals", "function Get takes nothing returns integer",
				" local integer c = 1", " return c", "endfunction"));
	}
}
