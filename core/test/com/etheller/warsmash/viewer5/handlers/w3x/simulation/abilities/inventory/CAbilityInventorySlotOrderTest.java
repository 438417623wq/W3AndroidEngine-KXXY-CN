package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.GameDataConstants;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityTargetCheckReceiver;

class CAbilityInventorySlotOrderTest {
	private static final class Recorder<T> implements AbilityTargetCheckReceiver<T> {
		int refused;
		int accepted;

		@Override
		public void targetOk(final T target) {
			this.accepted++;
		}

		@Override
		public void notAnActiveAbility() {
			this.refused++;
		}

		@Override
		public void orderIdNotAccepted() {
			this.refused++;
		}

		@Override
		public void targetCheckFailed(final String commandStringErrorKey) {
			this.refused++;
		}
	}

	private static CSimulation simulation(final boolean nineSlots) {
		final CSimulation simulation = TestObjects.allocate(CSimulation.class);
		final GameDataConstants gameData = TestObjects.allocate(GameDataConstants.class);
		TestObjects.set(gameData, "useNineItemInventory", nineSlots);
		TestObjects.set(simulation, "gameData", gameData);
		return simulation;
	}

	private static CAbilityInventory inventory(final int capacity) {
		return new CAbilityInventory(1, War3ID.fromString("AInv"), War3ID.fromString("AInv"), true, true, true, true,
				capacity, null);
	}

	@Test
	void slotBeyondTheCapacityIsRefusedForAUnitTarget() {
		final CAbilityInventory twoSlots = inventory(2);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		for (int slot = 0; slot < 6; slot++) {
			final Recorder<com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget> receiver = new Recorder<>();
			twoSlots.checkCanTarget(simulation(false), unit, 0, OrderIds.itemUseFirst(false) + slot, false, unit,
					receiver);
			assertEquals(1, receiver.refused);
			assertEquals(0, receiver.accepted);
		}
	}

	@Test
	void slotBeyondTheCapacityIsRefusedForAPointTarget() {
		final CAbilityInventory twoSlots = inventory(2);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		final Recorder<AbilityPointTarget> receiver = new Recorder<>();
		twoSlots.checkCanTarget(simulation(false), unit, 0, OrderIds.itemuse02, false, new AbilityPointTarget(0, 0),
				receiver);
		assertEquals(1, receiver.refused);
	}

	@Test
	void slotBeyondTheCapacityIsRefusedWithNoTarget() {
		final CAbilityInventory twoSlots = inventory(2);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		final Recorder<Void> receiver = new Recorder<>();
		twoSlots.checkCanTargetNoTarget(simulation(false), unit, 0, OrderIds.itemuse05, false, receiver);
		assertEquals(1, receiver.refused);
	}

	@Test
	void nineSlotOrdersBeyondTheCapacityAreRefused() {
		final CAbilityInventory sixSlots = inventory(6);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		final Recorder<Void> receiver = new Recorder<>();
		sixSlots.checkCanTargetNoTarget(simulation(true), unit, 0, OrderIds.itemUseFirst(true) + 7, false, receiver);
		assertEquals(1, receiver.refused);
	}

	@Test
	void queueingAndSpellBookLookupRefuseTheSlot() {
		final CAbilityInventory twoSlots = inventory(2);
		final CUnit unit = TestObjects.allocate(CUnit.class);
		final CSimulation simulation = simulation(false);
		assertFalse(twoSlots.checkBeforeQueue(simulation, unit, 0, OrderIds.itemuse03, false, null));
		assertNull(twoSlots.getSpellBookForOrder(simulation, OrderIds.itemuse03));
	}

	@Test
	void itemSlotOrdersAreNotGivenToTheRestOfASelectedGroup() {
		assertTrue(inventory(2).isUniqueCast());
	}
}
