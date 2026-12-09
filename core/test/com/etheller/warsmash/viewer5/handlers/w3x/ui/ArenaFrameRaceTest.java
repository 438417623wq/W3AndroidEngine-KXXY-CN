package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CUnitRace;

class ArenaFrameRaceTest {
	@Test
	void aHeroOfTheFourRacesWearsItsOwnFrame() {
		assertEquals(ArenaFrameRace.HUMAN, ArenaFrameRace.of(CUnitRace.HUMAN, ArenaFrameRace.ORC));
		assertEquals(ArenaFrameRace.ORC, ArenaFrameRace.of(CUnitRace.ORC, ArenaFrameRace.HUMAN));
		assertEquals(ArenaFrameRace.UNDEAD, ArenaFrameRace.of(CUnitRace.UNDEAD, -1));
		assertEquals(ArenaFrameRace.NIGHT_ELF, ArenaFrameRace.of(CUnitRace.NIGHTELF, -1));
	}

	@Test
	void otherHeroesWearTheirPlayersRaceThenHuman() {
		assertEquals(ArenaFrameRace.UNDEAD, ArenaFrameRace.of(CUnitRace.NAGA, ArenaFrameRace.UNDEAD));
		assertEquals(ArenaFrameRace.NIGHT_ELF, ArenaFrameRace.of(CUnitRace.CREEPS, ArenaFrameRace.NIGHT_ELF));
		assertEquals(ArenaFrameRace.HUMAN, ArenaFrameRace.of(CUnitRace.OTHER, -1));
		assertEquals(ArenaFrameRace.HUMAN, ArenaFrameRace.of(null, 9));
	}
}
