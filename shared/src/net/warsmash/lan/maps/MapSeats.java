package net.warsmash.lan.maps;

import net.warsmash.lan.protocol.LanProtocol;

/**
 * What a map says about the seats of its lobby: a seat is a player number the map defines. The lobby starts from it:
 * the team a seat is on, the race it has, which seats are computers, and which of these the map fixes.
 */
public final class MapSeats {
	public static final int NO_TEAM = -1;

	/** The team of each seat, or {@link #NO_TEAM} where the map does not name one. */
	public final int[] team = new int[LanProtocol.MAX_SLOTS];
	/** The race of each seat (1 to 4, the map's own) or 0 for one the player chooses. */
	public final int[] race = new int[LanProtocol.MAX_SLOTS];
	/** The seats that start as computers, bit by bit: those the map makes computers and keeps so, or opens. */
	public int computers;
	/** The map fixes its players' teams and races and keeps its computers: players choose only a seat. */
	public boolean fixed;
	/** The map groups its players in forces, so a seat's team is its force and not its own place. */
	public boolean customForces;

	public MapSeats() {
		java.util.Arrays.fill(this.team, NO_TEAM);
	}

	public boolean computer(final int seat) {
		return (seat >= 0) && (seat < LanProtocol.MAX_SLOTS) && ((this.computers & (1 << seat)) != 0);
	}

	/** The team the lobby puts a seat on; {@code fallback} where the map names none or does not group its players. */
	public int teamOf(final int seat, final int fallback) {
		return this.customForces && (seat >= 0) && (seat < LanProtocol.MAX_SLOTS) && (this.team[seat] != NO_TEAM)
				? this.team[seat] : fallback;
	}

	/** The race a lobby fixes a seat to, 0 when the player chooses it. */
	public int fixedRaceOf(final int seat) {
		return this.fixed && (seat >= 0) && (seat < LanProtocol.MAX_SLOTS) ? this.race[seat] : 0;
	}
}
