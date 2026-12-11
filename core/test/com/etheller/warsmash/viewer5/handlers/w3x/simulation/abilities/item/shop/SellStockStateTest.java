package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class SellStockStateTest {
	@Test
	void everyChangeOfTheStockOrItsTimerChangesTheVersion() {
		final SellStockState state = new SellStockState(2, 100, 1);
		state.init(0, 0);
		assertEquals(1, state.getStock());
		int seen = state.getVersion();
		assertEquals(100, state.getCooldownMax() / com.etheller.warsmash.util.WarsmashConstants.SIMULATION_STEP_TIME, 0.5f);
		assertEquals(true, state.chargeStock(1));
		assertNotEquals(seen, state.getVersion(), "a purchase");
		seen = state.getVersion();
		state.update(1);
		seen = state.getVersion();
		state.update(50);
		assertEquals(seen, state.getVersion(), "nothing changes while the timer runs");
		state.update(101);
		assertEquals(1, state.getStock());
		assertNotEquals(seen, state.getVersion(), "the restock");
	}
}
