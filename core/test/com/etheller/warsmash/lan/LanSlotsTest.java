package com.etheller.warsmash.lan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.CBasePlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.War3MapConfig;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CMapControl;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CRaceManager;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CPlayerSlotState;

import net.warsmash.lan.protocol.LanData.SlotInfo;
import net.warsmash.lan.protocol.LanProtocol;

/** A lobby slot is the player of the same number: what the lobby says of a slot is put on that player and no other. */
class LanSlotsTest {
	private static CRaceManager races() {
		final CRaceManager manager = new CRaceManager();
		manager.addRace("Human", 1, 1);
		manager.addRace("Orc", 2, 2);
		manager.addRace("Undead", 3, 4);
		manager.addRace("NightElf", 4, 3);
		manager.build();
		return manager;
	}

	private static SlotInfo slot(final int index, final int kind, final String name, final int team, final int race) {
		final SlotInfo s = new SlotInfo();
		s.index = index;
		s.kind = kind;
		s.name = name;
		s.team = team;
		s.race = race;
		s.color = index;
		return s;
	}

	@Test
	void theSeatsOfAMapNumberedFromOneArePlayersOneAndEleven() {
		final War3MapConfig config = new War3MapConfig(28);
		final List<SlotInfo> slots = new ArrayList<SlotInfo>();
		for (int i = 0; i < 12; i++) {
			slots.add(slot(i, i == 0 || i == 6 ? LanProtocol.SLOT_UNUSED : LanProtocol.SLOT_CLOSED, "", i, 0));
		}
		slots.set(1, slot(1, LanProtocol.SLOT_HUMAN, "Host", 0, 0));
		slots.set(11, slot(11, LanProtocol.SLOT_HUMAN, "Guest", 1, 0));
		final CBasePlayer notASeat = config.getPlayer(0);
		notASeat.setController(CMapControl.NEUTRAL);

		LanGameStart.applySlots(slots, config, races());

		assertEquals(CMapControl.USER, config.getPlayer(1).getController());
		assertEquals(CPlayerSlotState.PLAYING, config.getPlayer(1).getSlotState());
		assertEquals("Host", config.getPlayer(1).getName());
		assertEquals(CMapControl.USER, config.getPlayer(11).getController());
		assertEquals("Guest", config.getPlayer(11).getName());
		assertEquals(0, config.getPlayer(1).getTeam());
		assertEquals(1, config.getPlayer(11).getTeam());
		assertEquals(CMapControl.NEUTRAL, config.getPlayer(0).getController(), "a seat the map lacks is left as it is");
		assertEquals(CMapControl.NONE, config.getPlayer(5).getController(), "a closed seat has no player");
		assertEquals(CPlayerSlotState.EMPTY, config.getPlayer(5).getSlotState());
	}

	@Test
	void whatTheMapFixesOfASeatIsNotTakenFromTheLobby() {
		final War3MapConfig config = new War3MapConfig(28);
		final CRaceManager races = races();
		config.getPlayer(2).setTeam(7);
		config.getPlayer(2).setRacePref(races.getRacePreferenceForRace(races.getRace(4)));
		config.getPlayer(3).setTeam(7);
		final SlotInfo fixed = slot(2, LanProtocol.SLOT_HUMAN, "Fixed", 0, 1);
		fixed.fixed = SlotInfo.FIXED_TEAM | SlotInfo.FIXED_RACE;
		final List<SlotInfo> slots = new ArrayList<SlotInfo>();
		slots.add(fixed);
		slots.add(slot(3, LanProtocol.SLOT_HUMAN, "Free", 0, 1));

		LanGameStart.applySlots(slots, config, races);

		assertEquals(7, config.getPlayer(2).getTeam(), "the team is the script's");
		assertTrue(config.getPlayer(2).isRacePrefSet(races.getRacePreferenceForRace(races.getRace(4))),
				"the race is the script's");
		assertEquals(0, config.getPlayer(3).getTeam(), "the lobby decides what the map leaves free");
		assertTrue(config.getPlayer(3).isRacePrefSet(races.getRacePreferenceForRace(races.getRace(1))));
	}
}
