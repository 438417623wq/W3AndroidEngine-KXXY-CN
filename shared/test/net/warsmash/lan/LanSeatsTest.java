package net.warsmash.lan;

import static net.warsmash.lan.LanTestSupport.waitFor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import net.warsmash.lan.LanTestSupport.Node;
import net.warsmash.lan.host.LanHost;
import net.warsmash.lan.maps.MapSeats;
import net.warsmash.lan.protocol.LanData.SlotInfo;
import net.warsmash.lan.protocol.LanProtocol;

/**
 * The lobby of a map with its players in forces: a seat is a player number, its team is the force the map puts that
 * player in, and a map that fixes its players' settings keeps teams, races and computers.
 */
@Timeout(120)
class LanSeatsTest {
	private static final int PLAYERS_1_TO_5_AND_7_TO_11 = 0xFBE;
	private static final int PLAYERS_0_TO_7_10_AND_11 = 0xCFF;

	private final LanTestSupport env = new LanTestSupport();

	@AfterEach
	void tearDown() throws Exception {
		this.env.close();
		waitFor("network threads to end", 5000, () -> LanTestSupport.liveLanThreads().isEmpty());
	}

	/** Two forces of five players, numbered 1 to 5 and 7 to 11. */
	private static MapSeats twoForces(final boolean fixed) {
		final MapSeats seats = new MapSeats();
		seats.customForces = true;
		seats.fixed = fixed;
		for (int id = 1; id <= 5; id++) {
			seats.team[id] = 0;
		}
		for (int id = 7; id <= 11; id++) {
			seats.team[id] = 1;
		}
		return seats;
	}

	/** Eight players in two forces and a computer at each force's end, as a map made for fixed settings has. */
	private static MapSeats withComputers() {
		final MapSeats seats = new MapSeats();
		seats.customForces = true;
		seats.fixed = true;
		for (int id = 0; id < 4; id++) {
			seats.team[id] = 0;
			seats.race[id] = 1;
		}
		for (int id = 4; id < 8; id++) {
			seats.team[id] = 1;
			seats.race[id] = 1;
		}
		seats.team[10] = 0;
		seats.team[11] = 1;
		seats.race[10] = 1;
		seats.race[11] = 1;
		seats.computers = (1 << 10) | (1 << 11);
		return seats;
	}

	private LanHost.Config config(final int mask, final MapSeats seats) {
		final LanHost.Config hc = LanTestSupport.hostConfig();
		hc.maxSlots = 12;
		hc.playerMask = mask;
		hc.seats = seats;
		return hc;
	}

	@Test
	void aSeatIsOnTheTeamOfItsForce() throws Exception {
		this.env.startHost(config(PLAYERS_1_TO_5_AND_7_TO_11, twoForces(false)));
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		for (int id = 1; id <= 5; id++) {
			assertEquals(0, a.rec.lobby.slots.get(id).team, "seat " + id);
		}
		for (int id = 7; id <= 11; id++) {
			assertEquals(1, a.rec.lobby.slots.get(id).team, "seat " + id);
		}
		assertEquals(0, a.rec.lobby.slots.get(1).fixed, "an unfixed map leaves the choices to the players");

		// Moving to the other force's seat puts the player on that force, whatever team the move asks for.
		a.client.slotRequest(11, 0, 0, 0, 100);
		waitFor("A in seat 11", () -> a.rec.lobby.slots.get(11).participantId == a.client.participantId());
		assertEquals(1, a.rec.lobby.slots.get(11).team);
		// Where the player already sits, the team is his to choose.
		a.client.slotRequest(11, 0, 0, 0, 100);
		waitFor("A on team 0", () -> a.rec.lobby.slots.get(11).team == 0);
	}

	@Test
	void aMapThatFixesItsPlayersKeepsTheirTeamsAndRaces() throws Exception {
		final MapSeats seats = twoForces(true);
		seats.race[1] = 4;
		seats.race[11] = 3;
		this.env.startHost(config(PLAYERS_1_TO_5_AND_7_TO_11, seats));
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		final SlotInfo first = a.rec.lobby.slots.get(1);
		assertEquals(SlotInfo.FIXED_TEAM | SlotInfo.FIXED_RACE, first.fixed);
		assertEquals(4, first.race);
		assertEquals(SlotInfo.FIXED_TEAM, a.rec.lobby.slots.get(2).fixed, "a seat without a race leaves the race free");

		a.client.slotRequest(1, 2, 1, 5, 100);
		waitFor("A's color", () -> a.rec.lobby.slots.get(1).color == 5);
		assertEquals(0, a.rec.lobby.slots.get(1).team, "the team is the map's");
		assertEquals(4, a.rec.lobby.slots.get(1).race, "the race is the map's");

		a.client.slotRequest(11, 2, 0, 6, 100);
		waitFor("A in seat 11", () -> a.rec.lobby.slots.get(11).participantId == a.client.participantId());
		assertEquals(1, a.rec.lobby.slots.get(11).team);
		assertEquals(3, a.rec.lobby.slots.get(11).race);
		assertEquals(SlotInfo.FIXED_TEAM | SlotInfo.FIXED_RACE, a.rec.lobby.slots.get(11).fixed);
	}

	@Test
	void theComputersAMapFixesStayComputers() throws Exception {
		this.env.startHost(config(PLAYERS_0_TO_7_10_AND_11, withComputers()));
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		assertEquals(LanProtocol.SLOT_HUMAN, a.rec.lobby.slots.get(0).kind);
		assertEquals(LanProtocol.SLOT_COMPUTER, a.rec.lobby.slots.get(10).kind);
		assertEquals(LanProtocol.SLOT_COMPUTER, a.rec.lobby.slots.get(11).kind);
		assertEquals(LanProtocol.SLOT_UNUSED, a.rec.lobby.slots.get(8).kind);
		assertTrue((a.rec.lobby.slots.get(10).fixed & SlotInfo.FIXED_CONTROLLER) != 0);
		assertEquals(0, a.rec.lobby.slots.get(10).team);
		assertEquals(1, a.rec.lobby.slots.get(11).team);

		a.client.hostSlot(10, LanProtocol.ACTION_OPEN, 0);
		a.client.hostSlot(11, LanProtocol.ACTION_CLOSE, 0);
		// A seat of a person is the player's to open or close, and that is seen when the next change arrives.
		a.client.hostSlot(4, LanProtocol.ACTION_CLOSE, 0);
		waitFor("seat 4 closed", () -> a.rec.lobby.slots.get(4).kind == LanProtocol.SLOT_CLOSED);
		assertEquals(LanProtocol.SLOT_COMPUTER, a.rec.lobby.slots.get(10).kind);
		assertEquals(LanProtocol.SLOT_COMPUTER, a.rec.lobby.slots.get(11).kind);

		// A person cannot take a seat that is a computer, and the seats around it are where people sit.
		a.client.slotRequest(10, 0, 0, 0, 100);
		a.client.slotRequest(1, 0, 0, 0, 100);
		waitFor("A in seat 1", () -> a.rec.lobby.slots.get(1).participantId == a.client.participantId());
		assertNotEquals(a.client.participantId(), a.rec.lobby.slots.get(10).participantId);
	}

	@Test
	void aMapThatSaysNothingKeepsEachSeatOnATeamOfItsOwn() throws Exception {
		this.env.startHost(config(PLAYERS_1_TO_5_AND_7_TO_11, null));
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		assertEquals(0, a.rec.lobby.slots.get(1).team);
		assertEquals(5, a.rec.lobby.slots.get(7).team);
		assertEquals(9, a.rec.lobby.slots.get(11).team);
	}

	@Test
	void changingToAMapWithForcesPutsTheSeatsOnThem() throws Exception {
		final LanHost.Config hc = config(PLAYERS_1_TO_5_AND_7_TO_11, null);
		final LanHost host = this.env.startHost(hc);
		final Node a = this.env.joinAndWait("A");
		waitFor("lobby of A", () -> a.rec.lobby != null);
		assertEquals(9, a.rec.lobby.slots.get(11).team);
		assertTrue(host.changeMap(hc.map, null, 12, PLAYERS_0_TO_7_10_AND_11, withComputers(), false));
		waitFor("the new map's seats", () -> a.rec.lobby.slots.get(11).kind == LanProtocol.SLOT_COMPUTER);
		assertEquals(0, a.rec.lobby.slots.get(10).team);
		assertEquals(1, a.rec.lobby.slots.get(11).team);
		assertEquals(1, a.rec.lobby.slots.get(5).team);
		assertEquals(LanProtocol.SLOT_UNUSED, a.rec.lobby.slots.get(9).kind);
		assertEquals(a.client.participantId(), a.rec.lobby.slots.get(1).participantId,
				"the player keeps a seat the new map has too");
		assertEquals(0, a.rec.lobby.slots.get(1).team, "and is on the force the new map puts that seat in");
	}
}
