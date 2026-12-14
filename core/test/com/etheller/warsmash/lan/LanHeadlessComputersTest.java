package com.etheller.warsmash.lan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.warsmash.lan.protocol.LanData.SlotInfo;
import net.warsmash.lan.protocol.LanProtocol;

class LanHeadlessComputersTest {
	private static List<SlotInfo> lobby(final int... kinds) {
		final List<SlotInfo> slots = new ArrayList<>();
		for (final int kind : kinds) {
			final SlotInfo slot = new SlotInfo();
			slot.index = slots.size();
			slot.kind = kind;
			slots.add(slot);
		}
		return slots;
	}

	@Test
	void theHostStartsOnceEverySeatItAskedForIsAnsweredWhateverElseTheMapPutsIn() {
		final List<SlotInfo> slots = lobby(LanProtocol.SLOT_HUMAN, LanProtocol.SLOT_HUMAN, LanProtocol.SLOT_OPEN,
				LanProtocol.SLOT_COMPUTER, LanProtocol.SLOT_COMPUTER);
		assertFalse(LanHeadless.computersSettled(slots, new int[] { 2, 3 }));
		slots.get(2).kind = LanProtocol.SLOT_COMPUTER;
		// The map's own computer in seat 4 is not one the host asked for, and does not hold the start back.
		assertTrue(LanHeadless.computersSettled(slots, new int[] { 2, 3 }));
	}

	@Test
	void aSeatTheLobbyKeepsAsItIsDoesNotHoldTheStartBackForever() {
		final List<SlotInfo> slots = lobby(LanProtocol.SLOT_HUMAN, LanProtocol.SLOT_HUMAN, LanProtocol.SLOT_OPEN);
		slots.get(2).fixed = SlotInfo.FIXED_CONTROLLER;
		assertTrue(LanHeadless.computersSettled(slots, new int[] { 1, 2, 9 }));
	}
}
