package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.badlogic.gdx.utils.IntIntMap;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.GameDataConstants;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.CAbilityItemSpellBook;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityTargetCheckReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.ExternStringMsgAbilityActivationReceiver;

class CAbilityInventorySlotOrderTest {
	private static final class Unit extends CUnit {
		private int nextOrders;

		private Unit() {
			super(0, 0, 0, 0, 0, null, 0, 0, 0, 0, 0, 0, 0, 0, null);
		}

		@Override
		public boolean isIllusion() {
			return false;
		}

		@Override
		public CBehavior pollNextOrderBehavior(final CSimulation game) {
			this.nextOrders++;
			return null;
		}
	}

	/** A unit made without its constructor, so the cooldown maps its inventory reads are made here. */
	private static Unit unit() {
		final Unit unit = TestObjects.allocate(Unit.class);
		TestObjects.set(unit, "rawcodeToCooldownExpireTime", new IntIntMap(4));
		TestObjects.set(unit, "rawcodeToCooldownStartTime", new IntIntMap(4));
		return unit;
	}

	private static CSimulation game(final boolean nineSlots) {
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameData", new GameDataConstants(1, null, 16, null, false, false, false,
				0, nineSlots, false));
		return game;
	}

	private static CAbilityInventory inventory(final int capacity) {
		return new CAbilityInventory(1, null, null, true, true, true, false, capacity, null);
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void mixedSelectionRejectsHeroSixthSlotOnTwoSlotUnit(final boolean nineSlots) {
		// Echo Isles report: group-casting the hero's slot 6 probes another selected unit's 2-slot inventory.
		final CSimulation game = game(nineSlots);
		final CAbilityInventory backpack = inventory(2);
		final BooleanAbilityTargetCheckReceiver<CWidget> receiver = new BooleanAbilityTargetCheckReceiver<>();
		receiver.targetOk(null);
		backpack.checkCanTarget(game, unit(), 0,
				OrderIds.itemUseFirst(nineSlots) + 5, false, TestObjects.allocate(CItem.class), receiver);
		assertFalse(receiver.isTargetable());
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void missingSlotsRejectEveryTargetAndActivationPath(final boolean nineSlots) {
		final CSimulation game = game(nineSlots);
		final Unit unit = unit();
		for (final int capacity : new int[] { 0, 2, 6 }) {
			final CAbilityInventory inventory = inventory(capacity);
			for (int order = OrderIds.itemUseFirst(nineSlots) + capacity;
					order <= OrderIds.itemUseLast(nineSlots); order++) {
				final BooleanAbilityTargetCheckReceiver<CWidget> widget = new BooleanAbilityTargetCheckReceiver<>();
				widget.targetOk(null);
				inventory.checkCanTarget(game, unit, 0, order, false, TestObjects.allocate(CItem.class), widget);
				assertFalse(widget.isTargetable());
				final BooleanAbilityTargetCheckReceiver<AbilityPointTarget> point = new BooleanAbilityTargetCheckReceiver<>();
				point.targetOk(null);
				inventory.checkCanTarget(game, unit, 0, order, false, new AbilityPointTarget(0, 0), point);
				assertFalse(point.isTargetable());
				final BooleanAbilityTargetCheckReceiver<Void> noTarget = new BooleanAbilityTargetCheckReceiver<>();
				noTarget.targetOk(null);
				inventory.checkCanTargetNoTarget(game, unit, 0, order, false, noTarget);
				assertFalse(noTarget.isTargetable());
				final ExternStringMsgAbilityActivationReceiver activation = new ExternStringMsgAbilityActivationReceiver();
				inventory.checkCanUse(game, unit, 0, order, false, activation);
				assertFalse(activation.isUseOk());
				assertNull(inventory.getSpellBookForOrder(game, order));
			}
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void missingSlotOrdersNeverQueueOrTurnIntoItemPickup(final boolean nineSlots) {
		final CSimulation game = game(nineSlots);
		final Unit unit = unit();
		final CAbilityInventory inventory = inventory(2);
		final CItem groundItem = TestObjects.allocate(CItem.class);
		final int order = OrderIds.itemUseFirst(nineSlots) + 5;
		assertFalse(inventory.checkBeforeQueue(game, unit, 0, order, false, groundItem));
		assertNull(inventory.begin(game, unit, 0, order, false, groundItem));
		assertNull(inventory.begin(game, unit, 0, order, false, new AbilityPointTarget(0, 0)));
		assertNull(inventory.beginNoTarget(game, unit, 0, order, false));
		assertEquals(3, unit.nextOrders);
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void existingSlotsStillFindAndUseTheirSpellBook(final boolean nineSlots) {
		final CSimulation game = game(nineSlots);
		final Unit unit = unit();
		for (final int capacity : new int[] { 2, 6, 9 }) {
			final CAbilityInventory inventory = inventory(capacity);
			@SuppressWarnings("unchecked")
			final List<CAbility>[] abilities = (List<CAbility>[]) TestObjects.get(inventory, "itemsHeldAbilities");
			final int slot = capacity - 1;
			final int order = OrderIds.itemUseFirst(nineSlots) + slot;
			if (order > OrderIds.itemUseLast(nineSlots)) {
				continue;
			}
			final CAbilityItemSpellBook book = new CAbilityItemSpellBook(2, War3ID.fromString("Aspb"));
			abilities[slot].add(book);
			assertSame(book, inventory.getSpellBookForOrder(game, order));
			final BooleanAbilityTargetCheckReceiver<Void> receiver = new BooleanAbilityTargetCheckReceiver<>();
			inventory.checkCanTargetNoTarget(game, unit, 0, order, false, receiver);
			assertTrue(receiver.isTargetable());
			final ExternStringMsgAbilityActivationReceiver activation = new ExternStringMsgAbilityActivationReceiver();
			inventory.checkCanUse(game, unit, 0, order, false, activation);
			assertTrue(activation.isUseOk());
		}
	}
}
