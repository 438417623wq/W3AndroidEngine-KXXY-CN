package com.etheller.warsmash.launcher.lan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.warsmash.lan.protocol.LanData;
import net.warsmash.lan.protocol.LanMessages;
import net.warsmash.lan.protocol.LanProtocol;

class LanLobbyViewTest {
	private static LanMessages.LobbyState lobby(final int slots) {
		final LanMessages.LobbyState s = new LanMessages.LobbyState();
		s.ownerId = 0;
		s.options.observers = LanProtocol.OBSERVERS_REFEREES;
		s.map.sha256 = new byte[32];
		for (int i = 0; i < slots; i++) {
			final LanData.SlotInfo slot = new LanData.SlotInfo();
			slot.index = i;
			slot.team = i;
			s.slots.add(slot);
		}
		return s;
	}

	private static void human(final LanMessages.LobbyState s, final int slot, final int id, final String name) {
		final LanData.SlotInfo info = s.slots.get(slot);
		info.kind = LanProtocol.SLOT_HUMAN;
		info.participantId = id;
		info.name = name;
	}

	private static void watcher(final LanMessages.LobbyState s, final int id, final String name, final int role) {
		final LanData.ObserverInfo o = new LanData.ObserverInfo();
		o.participantId = id;
		o.name = name;
		o.role = role;
		s.observers.add(o);
	}

	@Test
	void theNextHostIsAPlayerThenAReferee_thenAnObserver() {
		final LanMessages.LobbyState s = lobby(4);
		human(s, 0, 0, "Host");
		human(s, 2, 5, "Third");
		watcher(s, 3, "Obs", LanProtocol.ROLE_OBSERVER);
		watcher(s, 4, "Ref", LanProtocol.ROLE_REFEREE);
		assertEquals("Third", LanLobbyView.of(s, 0, null, -1).nextHostName());
		s.slots.get(2).kind = LanProtocol.SLOT_OPEN;
		assertEquals("Ref", LanLobbyView.of(s, 0, null, -1).nextHostName());
		s.observers.remove(1);
		assertEquals("Obs", LanLobbyView.of(s, 0, null, -1).nextHostName());
		s.observers.clear();
		assertEquals(null, LanLobbyView.of(s, 0, null, -1).nextHostName());
	}

	@Test
	void seatsTheMapLacksAreNotShown() {
		final LanMessages.LobbyState s = lobby(6);
		s.slots.get(0).kind = LanProtocol.SLOT_UNUSED;
		s.slots.get(3).kind = LanProtocol.SLOT_UNUSED;
		human(s, 1, 0, "Host");
		final LanLobbyView view = LanLobbyView.of(s, 0, null, -1);
		assertEquals(4, view.rows.size());
		assertEquals(1, view.rows.get(0).slot);
		assertEquals(2, view.rows.get(1).slot);
		assertEquals(4, view.rows.get(2).slot);
		assertEquals(5, view.rows.get(3).slot);
		assertEquals(3, view.rows.get(3).team, "a team is a number up to the seats shown");
	}

	@Test
	void everyoneShowsThePortraitTheyChose() {
		final LanMessages.LobbyState s = lobby(3);
		human(s, 0, 0, "Host");
		human(s, 1, 4, "Guest");
		human(s, 2, 6, "Plain");
		watcher(s, 5, "Ref", LanProtocol.ROLE_REFEREE);
		s.portraits.put(0, "7");
		s.portraits.put(4, "0");
		s.portraits.put(5, "21");
		final LanLobbyView view = LanLobbyView.of(s, 4, null, -1);
		assertEquals(7, view.rows.get(0).portrait);
		assertEquals(0, view.rows.get(1).portrait);
		assertEquals(-1, view.rows.get(2).portrait);
		assertEquals(21, view.watchers.get(0).portrait);
	}

	@Test
	void onlyTheHostRemovesWatchers() {
		final LanMessages.LobbyState s = lobby(4);
		human(s, 0, 0, "Host");
		human(s, 1, 1, "Guest");
		watcher(s, 3, "Obs", LanProtocol.ROLE_OBSERVER);
		assertTrue(LanLobbyView.of(s, 0, null, -1).watchers.get(0).kickable);
		assertFalse(LanLobbyView.of(s, 1, null, -1).watchers.get(0).kickable);
		assertFalse(LanLobbyView.of(s, 3, null, -1).watchers.get(0).kickable);
	}

	@Test
	void theHostSetsUpEveryFreeSeatButNotAPersonsSeat() {
		final LanMessages.LobbyState s = lobby(5);
		human(s, 0, 0, "Host");
		human(s, 1, 1, "Guest");
		s.slots.get(2).kind = LanProtocol.SLOT_CLOSED;
		s.slots.get(3).kind = LanProtocol.SLOT_COMPUTER;
		s.slots.get(3).computerLevel = 2;
		final LanLobbyView host = LanLobbyView.of(s, 0, null, -1);
		assertFalse(host.rows.get(0).hostMenu);
		final LanLobbyView.Row guest = host.rows.get(1);
		assertFalse(guest.hostMenu);
		assertFalse(guest.editable);
		assertTrue(guest.kickable);
		assertEquals(LanLobbyView.CLOSED, host.rows.get(2).kind);
		assertTrue(host.rows.get(2).hostMenu);
		final LanLobbyView.Row computer = host.rows.get(3);
		assertEquals(LanLobbyView.COMPUTER, computer.kind);
		assertEquals(2, computer.computerLevel);
		assertTrue(computer.hostMenu);
		assertTrue(computer.editable);
		assertEquals(LanLobbyView.OPEN, host.rows.get(4).kind);
		assertTrue(host.rows.get(4).hostMenu);
		assertEquals(1, host.computers);
		assertEquals(2, host.humans);

		assertTrue(host.rows.get(0).you);
		assertTrue(host.rows.get(0).host);
		assertFalse(guest.you);

		final LanLobbyView joiner = LanLobbyView.of(s, 1, null, -1);
		assertFalse(joiner.rows.get(0).you);
		assertTrue(joiner.rows.get(0).host);
		assertTrue(joiner.rows.get(1).you);
		assertFalse(joiner.rows.get(3).you);
		for (final LanLobbyView.Row row : joiner.rows) {
			assertFalse(row.hostMenu);
			assertFalse(row.kickable);
		}
		assertFalse(joiner.rows.get(3).editable);
		assertTrue(joiner.rows.get(1).editable);
	}

	@Test
	void aTeamBeyondTheSeatsIsShownWithinThem() {
		final LanMessages.LobbyState s = lobby(4);
		s.slots.get(2).team = 9;
		assertEquals(3, LanLobbyView.of(s, 0, null, -1).rows.get(2).team);
	}

	@Test
	void theColorsOfTheOtherPlayersAndComputersAreTaken() {
		final LanMessages.LobbyState s = lobby(4);
		human(s, 0, 0, "Host");
		human(s, 1, 5, "Guest");
		s.slots.get(2).kind = LanProtocol.SLOT_COMPUTER;
		s.slots.get(0).color = 3;
		s.slots.get(1).color = 7;
		s.slots.get(2).color = 9;
		s.slots.get(3).color = 11;
		final boolean[] taken = LanLobbyView.of(s, 0, null, -1).takenColors(0);
		assertFalse(taken[3]);
		assertTrue(taken[7]);
		assertTrue(taken[9]);
		assertFalse(taken[11]);
	}
}
