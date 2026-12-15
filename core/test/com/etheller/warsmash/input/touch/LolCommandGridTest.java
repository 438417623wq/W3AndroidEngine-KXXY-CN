package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import com.badlogic.gdx.Input;

class LolCommandGridTest {
	@Test
	void screenRowsMatchTheRequestedKeysAndLeaveTheTopRowAlone() {
		final char[][] expected = { { 0, 0, 0, 0 }, { 'G', 'C', 'F', 'D' }, { 'Q', 'W', 'E', 'R' } };
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 4; col++) {
				final int slot = LolCommandGrid.slotForCell(row, col);
				assertEquals(expected[row][col], LolCommandGrid.letter(slot));
				if (row > 0) {
					assertEquals(row, LolCommandGrid.row(slot));
					assertEquals(col, LolCommandGrid.column(slot));
					assertEquals(slot, LolCommandGrid.slotForKey(LolCommandGrid.keycode(slot)));
				}
			}
		}
		assertEquals(-1, LolCommandGrid.slotForKey(Input.Keys.Z));
	}

	@Test
	void threeStagesAndTwoFormsAlwaysReadTheCurrentCell() {
		final String[][] cells = { { "move", "stop", "attack", "hold" },
				{ "g1", "c1", "f1", "d1" }, { "q1", "w1", "e1", "r1" } };
		final int q = LolCommandGrid.slotForKey(Input.Keys.Q);
		for (final String stage : new String[] { "stage-one", "stage-two", "stage-three" }) {
			cells[2][0] = stage;
			assertSame(stage, LolCommandGrid.current(cells, q));
		}
		cells[2] = new String[] { "other-form-q", "other-form-w", "other-form-e", "other-form-r" };
		assertEquals("other-form-q", LolCommandGrid.current(cells, q));
		assertEquals("other-form-r", LolCommandGrid.current(cells, 3));
		assertEquals("g1", LolCommandGrid.current(cells, 4));
		cells[2][0] = null;
		assertNull(LolCommandGrid.current(cells, q));
		assertEquals("move", cells[0][0]);
	}

	@Test
	void missingAndIncompleteCardsFailClosedAndKeyArraysCannotBeMutated() {
		assertNull(LolCommandGrid.current(null, 0));
		assertNull(LolCommandGrid.current(new String[0][], 0));
		assertNull(LolCommandGrid.current(new String[][] { null, null, { "q" } }, 1));
		assertNull(LolCommandGrid.current(new String[3][4], -1));
		assertNull(LolCommandGrid.current(new String[3][4], 8));
		LolCommandGrid.keys()[0] = Input.Keys.Z;
		assertEquals(Input.Keys.Q, LolCommandGrid.keycode(0));
	}
}
