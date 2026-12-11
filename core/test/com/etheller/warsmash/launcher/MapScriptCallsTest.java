package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;

import org.junit.jupiter.api.Test;

/** A map script that calls what the game data's common.j lacks is found before the game starts. */
class MapScriptCallsTest {
	private static final Set<String> COMMON = MapScriptCalls.names(
			"native CreateUnit takes player p returns unit\nconstant native GetTriggerUnit takes nothing returns unit\n"
					+ "function BJDebugMsg takes string s returns nothing\nendfunction\n");

	@Test
	void callsOfDeclaredFunctionsAreFine() {
		assertNull(MapScriptCalls.firstUndefined("function main takes nothing returns nothing\n"
				+ "  call CreateUnit(null)\n  if (GetTriggerUnit() == null) then\n  endif\n"
				+ "  call helper()\nendfunction\nfunction helper takes nothing returns nothing\nendfunction\n",
				COMMON));
	}

	@Test
	void aFunctionOfNewerDataIsNamed() {
		assertEquals("UnitExtendedInventorySize", MapScriptCalls.firstUndefined("function f takes nothing returns nothing\n"
				+ "  local integer i = UnitExtendedInventorySize(GetTriggerUnit())\nendfunction\n", COMMON));
	}

	@Test
	void commentsAndStringsAreNotCalls() {
		assertNull(MapScriptCalls.firstUndefined("function f takes nothing returns nothing\n"
				+ "  // call Missing(1)\n  call BJDebugMsg(\"Missing(2)\")\nendfunction\n", COMMON));
	}

	@Test
	void aStringOverSeveralLinesIsNotCalls() {
		assertNull(MapScriptCalls.firstUndefined("function f takes nothing returns nothing\n"
				+ "  call BJDebugMsg(\"have an ability with this base order (\"+\"x\"+\").\n"
				+ "        Use -override.\")\n  set s=\"Misc[7]\nNifty(Useful in most maps)[8]\nRPG[9]\"\n"
				+ "  call BJDebugMsg(\"a \\\"q\\\" Quoted(1)\r Line(2)\")\nendfunction\n", COMMON));
	}

	@Test
	void aCallAfterAStringOverSeveralLinesIsStillFound() {
		assertEquals("BlzSetItemColor", MapScriptCalls.firstUndefined("function f takes nothing returns nothing\n"
				+ "  set s=\"first\nsecond order (x)\"\n  call BlzSetItemColor(null, 1)\nendfunction\n", COMMON));
	}

	@Test
	void aCommentAfterAMultiLineStringIsNotACall() {
		assertNull(MapScriptCalls.firstUndefined("function f takes nothing returns nothing\n"
				+ "  set s=\"a\nb\" // Missing(1)\n  call BJDebugMsg(s)\nendfunction\n", COMMON));
	}
}
