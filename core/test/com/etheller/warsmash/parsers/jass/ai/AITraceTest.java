package com.etheller.warsmash.parsers.jass.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class AITraceTest {
	private static String lines(final AITrace trace) {
		final StringBuilder out = new StringBuilder();
		trace.format(2, out);
		return out.toString();
	}

	@Test
	public void ringKeepsTheNewestEntriesInOrder() {
		final AITrace trace = new AITrace();
		final int total = AITrace.CAPACITY + 10;
		for (int i = 0; i < total; i++) {
			trace.captainCommand(i, "attack-move", i, i, 0);
		}
		assertEquals(AITrace.CAPACITY, trace.size());
		assertEquals(total, trace.recorded());
		final String[] text = lines(trace).split("\n");
		assertEquals(AITrace.CAPACITY + 1, text.length);
		assertTrue(text[0].contains(AITrace.CAPACITY + " entries held, " + total + " recorded"));
		assertTrue(text[1].startsWith("tick=10 "));
		assertTrue(text[text.length - 1].startsWith("tick=" + (total - 1) + " "));
	}

	@Test
	public void entriesAreFormattedByKind() {
		final AITrace trace = new AITrace();
		trace.script(1, AITrace.SCRIPT_START, "war3map.ai", "main");
		trace.order(5, 100, 'h' << 24 | 'p' << 16 | 'e' << 8 | 'a', 851983, AITrace.FLAG_POINT | AITrace.FLAG_HERO, 0,
				128f, -64f);
		trace.order(6, 101, 'h' << 24 | 'f' << 16 | 'o' << 8 | 'o', 851983, AITrace.FLAG_UNIT, 77, Float.NaN,
				Float.NaN);
		trace.captainState(10, 4, 2, 1, 10f, 20f);
		trace.captainState(20, 4, 2, 1, 10f, 20f);
		trace.captainState(30, 3, 2, 3, 10f, 20f);
		trace.combat(31, true, false);
		trace.combat(32, true, false);
		trace.combat(33, true, true);
		trace.heroSkill(40, 100, 'A' << 24 | '0' << 16 | '0' << 8 | '1', true);
		trace.script(50, AITrace.SCRIPT_STOP, "war3map.ai", "main");
		final String text = lines(trace);
		assertTrue(text.startsWith("player 2: 9 entries held, 9 recorded, 0 script errors\n"), text);
		assertTrue(text.contains("tick=1 p=2 script-start war3map.ai main\n"), text);
		assertTrue(text.contains("tick=5 p=2 hero-order unit=100 type=hpea order=") && text.contains(" x=128 y=-64\n"), text);
		assertTrue(text.contains("tick=6 p=2 order unit=101 type=hfoo order=") && text.contains(" target-unit=77\n"), text);
		assertTrue(text.contains("tick=10 p=2 captain-state attack=4 defense=2 goal=true retreating=false home=false goal-x=10 goal-y=20\n"), text);
		assertTrue(!text.contains("tick=20 "), text);
		assertTrue(text.contains("tick=30 p=2 captain-state attack=3 defense=2 goal=true retreating=true"), text);
		assertTrue(text.contains("tick=31 p=2 captain-in-combat attack=false\n"), text);
		assertTrue(!text.contains("tick=32 "), text);
		assertTrue(text.contains("tick=33 p=2 captain-in-combat attack=true\n"), text);
		assertTrue(text.contains("tick=40 p=2 hero-skill hero=100 skill=A001 learned=true\n"), text);
		assertTrue(text.contains("tick=50 p=2 script-stop war3map.ai main\n"), text);
	}

	@Test
	public void onlyTheFirstErrorsAreKept() {
		final AITrace trace = new AITrace();
		for (int i = 0; i < 100; i++) {
			trace.error(i, new IllegalStateException("broken"));
		}
		assertEquals(20, trace.size());
		assertTrue(lines(trace).contains("100 script errors"));
		assertTrue(lines(trace).contains("script-error #1 IllegalStateException: broken"));
	}

	@Test
	public void noEntriesWithoutComputerPlayers() {
		assertNull(AITrace.report(100, 16, (index) -> null));
	}

	@Test
	public void reportListsOnlyPlayersWithATrace() {
		final AITrace trace = new AITrace();
		trace.captainCommand(7, "go-home", 1f, 2f, 0);
		final String report = AITrace.report(100, 16, (index) -> index == 3 ? trace : null);
		assertTrue(report.startsWith("AI trace at tick 100\nplayer 3: 1 entries held"));
		assertTrue(report.contains("tick=7 p=3 captain-command go-home x=1 y=2\n"));
		assertTrue(!report.contains("player 0"));
	}
}
