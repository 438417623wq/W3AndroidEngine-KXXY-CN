package net.warsmash.lan;

import static net.warsmash.lan.LanTestSupport.waitFor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import net.warsmash.lan.LanTestSupport.Node;
import net.warsmash.lan.host.LanHost;
import net.warsmash.lan.protocol.LanData;
import net.warsmash.lan.protocol.LanProtocol;

/** A map whose players are numbered 1 to 5 and 7 to 11 has no seats at 0 and 6: players sit only where it has one. */
@Timeout(120)
class LanPlayerMaskTest {
	private static final int PLAYERS_1_TO_5_AND_7_TO_11 = 0xFBE;

	private final LanTestSupport env = new LanTestSupport();

	@AfterEach
	void tearDown() throws Exception {
		this.env.close();
		waitFor("network threads to end", 5000, () -> LanTestSupport.liveLanThreads().isEmpty());
	}

	private static int count(final LanData.SlotInfo[] slots, final int kind) {
		int n = 0;
		for (final LanData.SlotInfo s : slots) {
			if (s.kind == kind) {
				n++;
			}
		}
		return n;
	}

	@Test
	void playersSitOnlyInTheSeatsTheMapDefines() throws Exception {
		final LanHost.Config hc = LanTestSupport.hostConfig();
		hc.maxSlots = 12;
		hc.playerMask = PLAYERS_1_TO_5_AND_7_TO_11;
		this.env.startHost(hc);
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		assertEquals(12, a.rec.lobby.slots.size());
		assertEquals(LanProtocol.SLOT_UNUSED, a.rec.lobby.slots.get(0).kind);
		assertEquals(LanProtocol.SLOT_UNUSED, a.rec.lobby.slots.get(6).kind);
		assertEquals(LanProtocol.SLOT_HUMAN, a.rec.lobby.slots.get(1).kind, "the first player takes the first seat of the map");
		assertEquals(a.client.participantId(), a.rec.lobby.slots.get(1).participantId);

		a.client.slotRequest(0, 0, 0, 0, 100);
		a.client.slotRequest(9, 0, 20, 0, 100);
		waitFor("A in seat 9", () -> a.rec.lobby.slots.get(9).participantId == a.client.participantId());
		assertEquals(LanProtocol.SLOT_UNUSED, a.rec.lobby.slots.get(0).kind, "a seat the map lacks cannot be taken");
		assertEquals(LanProtocol.SLOT_OPEN, a.rec.lobby.slots.get(1).kind);
		assertEquals(9, a.rec.lobby.slots.get(9).team, "a team is a number up to the count of the seats the map has");

		final Node b = this.env.joinAndWait("B");
		waitFor("B seated", () -> b.rec.lobby != null && b.rec.lobby.slots.get(1).participantId == b.client.participantId());
		assertEquals(LanProtocol.SLOT_UNUSED, b.rec.lobby.slots.get(6).kind);

		// A map without a gap puts both players in the first seats and gives the seats the old one lacked.
		assertTrue(this.env.host.changeMap(hc.map, null, 4, 0, false));
		waitFor("four seats", () -> a.rec.lobby.slots.size() == 4);
		final LanData.SlotInfo[] slots = a.rec.lobby.slots.toArray(new LanData.SlotInfo[0]);
		assertEquals(0, count(slots, LanProtocol.SLOT_UNUSED));
		assertEquals(2, count(slots, LanProtocol.SLOT_HUMAN));
		assertEquals(b.client.participantId(), slots[1].participantId);
		assertEquals(a.client.participantId(), slots[0].participantId);
	}
}
