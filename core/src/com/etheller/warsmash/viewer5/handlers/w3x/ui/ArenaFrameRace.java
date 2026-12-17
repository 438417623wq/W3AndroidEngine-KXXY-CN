package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CUnitRace;

/** Which of the four race frames the console's frames wear, and where the pieces of the Reforged frames lie. */
final class ArenaFrameRace {
	static final int HUMAN = 0;
	static final int ORC = 1;
	static final int UNDEAD = 2;
	static final int NIGHT_ELF = 3;
	static final int COUNT = 4;
	/** The folder and file prefix of each race in the options menu and cinematic border files. */
	private static final String[] FOLDER = { "Human", "Orc", "Undead", "NightElf" };
	private static final String[] PREFIX = { "human", "orc", "undead", "nightelf" };
	/**
	 * The border of each Reforged frame's 512 picture round its clear opening, in pixels: left, right, top, bottom.
	 */
	private static final int[][] BORDERS = { { 81, 81, 68, 68 }, { 95, 94, 82, 81 }, { 81, 81, 69, 69 },
			{ 81, 81, 69, 69 } };
	static final int PICTURE = 512;

	private ArenaFrameRace() {
	}

	/**
	 * The race of a hero's frame: the hero's own when it is one of the four, else the controlling player's, else Human.
	 *
	 * @param playerRace the player's race index, 0 Human, 1 Orc, 2 Undead, 3 Night Elf, or -1 when unknown
	 */
	static int of(final CUnitRace unitRace, final int playerRace) {
		final int own = fromUnitRace(unitRace);
		if (own >= 0) {
			return own;
		}
		return (playerRace >= 0) && (playerRace < COUNT) ? playerRace : HUMAN;
	}

	private static int fromUnitRace(final CUnitRace race) {
		if (race == null) {
			return -1;
		}
		switch (race) {
		case HUMAN:
			return HUMAN;
		case ORC:
			return ORC;
		case UNDEAD:
			return UNDEAD;
		case NIGHTELF:
			return NIGHT_ELF;
		default:
			return -1;
		}
	}

	/** The picture of the frame: the options menu's border (Classic edge file) or the cinematic border (Reforged). */
	static String path(final int race, final boolean cinematic) {
		return "UI\\Widgets\\EscMenu\\" + FOLDER[race] + "\\" + PREFIX[race]
				+ (cinematic ? "-cinematic-border.dds" : "-options-menu-border.dds");
	}

	static int[] borders(final int race) {
		return BORDERS[race];
	}
}
