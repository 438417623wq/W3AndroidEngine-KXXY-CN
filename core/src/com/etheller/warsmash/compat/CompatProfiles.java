package com.etheller.warsmash.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The profiles of the maps this game has been run with, and the one to give a map that has none. A map is matched by
 * its own name, as the map file's information names it; a name that matches nothing takes {@link #FALLBACK}, which is
 * the whole platform with calls without code answering nothing, so that a map never seen before still runs and leaves
 * a report of what it needed.
 */
public final class CompatProfiles {
	/** Used when no profile names the map: every family, every call without code answering nothing. */
	public static final MapProfile FALLBACK = MapProfile.all("generic",
			"this map has no profile: every family is registered and a call without code answers nothing");

	private static final List<Entry> ENTRIES = new ArrayList<>();

	static {
		// The maps this board was built against. They take every family; the name they carry is what makes a report
		// say which map it belongs to, and is where a map that needs less of the platform is narrowed later.
		ENTRIES.add(new Entry("kk-legion", "军团战争 5, the DzAPI lane war",
				new String[] { "军团", "legion", "军団" }));
		ENTRIES.add(new Entry("kk-zombie", "僵尸岛搜打撤, the X_ natives and the Dz frames",
				new String[] { "僵尸", "zombie" }));
		ENTRIES.add(new Entry("kk-soulring", "刷魂环, the Dz frames of the sign-in panels",
				new String[] { "魂环", "soulring", "soul ring", "soul" }));
		ENTRIES.add(new Entry("kk-west", "西方世界的劫难 8, the Dz frames of the hero grid",
				new String[] { "西方", "west", "劫难" }));
	}

	private CompatProfiles() {
	}

	public static MapProfile forMap(final String mapName) {
		if (mapName == null) {
			return FALLBACK;
		}
		final String name = displayName(mapName).toLowerCase(Locale.ROOT);
		for (final Entry entry : ENTRIES) {
			for (final String fragment : entry.fragments) {
				if (name.contains(fragment.toLowerCase(Locale.ROOT))) {
					return MapProfile.all(entry.id, entry.note);
				}
			}
		}
		return FALLBACK;
	}

	/**
	 * A map's name as its information holds it carries the game's colour codes, which break a name into pieces:
	 * "|cFFFFFF00军|r|cFFC6FF00团|r" has no "军团" to match. The codes are dropped, and a line break becomes a space,
	 * so that a profile is matched against the words a player sees.
	 */
	public static String displayName(final String mapName) {
		return mapName == null ? "" : mapName.replaceAll("\\|c[0-9a-fA-F]{8}", "").replace("|r", "").replace("|n",
				" ");
	}

	/** The profile an id names, for a run that names one itself; the fallback when no profile has that id. */
	public static MapProfile byId(final String id) {
		if (id != null) {
			for (final Entry entry : ENTRIES) {
				if (entry.id.equalsIgnoreCase(id)) {
					return MapProfile.all(entry.id, entry.note);
				}
			}
		}
		return FALLBACK;
	}

	private static final class Entry {
		private final String id;
		private final String note;
		private final String[] fragments;

		private Entry(final String id, final String note, final String[] fragments) {
			this.id = id;
			this.note = note;
			this.fragments = fragments;
		}
	}
}
