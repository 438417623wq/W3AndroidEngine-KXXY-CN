package com.etheller.warsmash.viewer5.handlers.w3x.simulation.players;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

public class CPlayerCommandLogTest {
	private static void log(final CPlayerCommandLog log, final int player, final Consumer<CPlayerUnitOrderListener> command) {
		final CPlayerCommandCodec.Encoder encoder = new CPlayerCommandCodec.Encoder();
		command.accept(encoder);
		log.add(0, player, encoder.take());
	}

	@Test
	public void onlyTheOrdersOfThePlayerCountAsActions() {
		final CPlayerCommandLog log = new CPlayerCommandLog();
		log(log, 0, l -> l.issuePointOrder(1, 2, 3, 4f, 5f, false));
		log(log, 0, l -> l.selectUnits(new int[0], new int[] { 7 }));
		log(log, 0, l -> l.issueImmediateOrder(9, 0, 851972, false));
		log(log, 0, l -> l.minimapSignal(1f, 2f));
		log(log, 1, l -> l.issuePointOrder(1, 2, 3, 4f, 5f, false));
		log(log, 0, l -> l.chatMessage(0, 0, "gg"));
		log(log, 0, l -> l.cheat("greedisgood"));
		log(log, 0, l -> l.keyEvent(0x41, 0, true));
		log(log, 0, l -> l.mouseEvent(1, 0f, 0f, 1));
		log(log, 0, l -> l.setGamePaused(true));
		assertEquals(4, log.countActions(0));
		assertEquals(1, log.countActions(1));
		assertEquals(0, log.countActions(2));
	}
}
