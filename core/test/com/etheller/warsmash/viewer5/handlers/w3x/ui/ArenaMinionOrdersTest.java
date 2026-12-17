package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The orders a think comes to wait in order for the interface thread to give them. */
class ArenaMinionOrdersTest {
	@Test
	void ordersComeOutInTheOrderTheyWentIn() {
		final ArenaMinions.OrderQueue queue = new ArenaMinions.OrderQueue();
		final ArenaMinions.OrderQueue.Order out = new ArenaMinions.OrderQueue.Order();
		assertTrue(queue.add(1, 10, 100, 5, 0, 0, false));
		assertTrue(queue.add(2, 20, 200, 0, 3f, 4f, true));
		assertTrue(queue.poll(out));
		assertEquals(1, out.unit);
		assertEquals(10, out.ability);
		assertEquals(5, out.target);
		assertFalse(out.point);
		assertTrue(queue.poll(out));
		assertEquals(2, out.unit);
		assertEquals(3f, out.x);
		assertEquals(4f, out.y);
		assertTrue(out.point);
		assertFalse(queue.poll(out));
	}

	@Test
	void aFullQueueDropsTheNewOrderAndClearEmptiesIt() {
		final ArenaMinions.OrderQueue queue = new ArenaMinions.OrderQueue();
		final ArenaMinions.OrderQueue.Order out = new ArenaMinions.OrderQueue.Order();
		int added = 0;
		while (queue.add(added, 0, 0, 0, 0, 0, false)) {
			added++;
		}
		assertTrue(added > 0);
		assertTrue(queue.poll(out));
		assertEquals(0, out.unit);
		assertTrue(queue.add(added, 0, 0, 0, 0, 0, false), "a place freed by a poll is used again");
		queue.clear();
		assertFalse(queue.poll(out));
	}
}
