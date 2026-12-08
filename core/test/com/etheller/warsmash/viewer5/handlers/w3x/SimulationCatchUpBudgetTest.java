package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimulationCatchUpBudgetTest {
	@Test
	void aSlowNormalStepLeavesNoExtraWorkThisFrame() {
		final long[] now = { 123 };
		final SimulationCatchUpBudget budget = new SimulationCatchUpBudget(() -> now[0]);
		budget.begin(2);
		now[0] += 3000000L;
		assertFalse(budget.available());
		budget.begin(2);
		assertTrue(budget.available(), "next frame has a fresh budget");
	}

	@Test
	void aSlowExtraStepCannotStartAnotherAndUnusedBudgetDoesNotAccumulate() {
		final long[] now = { 0 };
		final SimulationCatchUpBudget budget = new SimulationCatchUpBudget(() -> now[0]);
		budget.begin(2);
		assertTrue(budget.available());
		budget.completed();
		now[0] += 4000000L;
		assertFalse(budget.available());
		budget.begin(0);
		assertFalse(budget.available());
		budget.begin(1000);
		assertTrue(budget.available());
		budget.completed();
		assertTrue(budget.available());
		budget.completed();
		assertFalse(budget.available(), "even a huge backlog permits at most two extra steps");
	}
}
