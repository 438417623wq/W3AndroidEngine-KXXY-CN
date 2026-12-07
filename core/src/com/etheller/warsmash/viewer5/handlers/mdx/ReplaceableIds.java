package com.etheller.warsmash.viewer5.handlers.mdx;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.ModelViewer;

public class ReplaceableIds {
	private static final int BASE_TEAM_COLORS = 12;
	private static final Map<Long, String> REPLACEABLE_ID_TO_STR = new HashMap<>();
	// Weak, so a data source that is dropped (a game restarted with other data) takes its counts with it.
	private static final Map<DataSource, Map<Integer, long[]>> TEAM_TEXTURE_COUNTS = new WeakHashMap<>();

	static {
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(1), "TeamColor\\TeamColor");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(2), "TeamGlow\\TeamGlow");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(11), "Cliff\\Cliff0");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(21), ""); // Used by all cursor models (HumanCursor, OrcCursor,
															// UndeadCursor, NightElfCursor)
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(31), "LordaeronTree\\LordaeronSummerTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(32), "AshenvaleTree\\AshenTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(33), "BarrensTree\\BarrensTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(34), "NorthrendTree\\NorthTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(35), "Mushroom\\MushroomTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(36), "RuinsTree\\RuinsTree");
		REPLACEABLE_ID_TO_STR.put(Long.valueOf(37), "OutlandMushroomTree\\MushroomTree");
	}

	public static void main(final String[] args) {
		Log.info(REPLACEABLE_ID_TO_STR);
	}

	public static String getIdString(final long replaceableId) {
		// The team color number is a player slot, which the game's player count (a per-game constant) bounds.
		// Two digits at least; asked for each team colour texture of every unit and effect made.
		if (replaceableId < 0) {
			return null;
		}
		return replaceableId < 10 ? "0" + replaceableId : Long.toString(replaceableId);
	}

	/**
	 * The texture file of team colour (kind 1) or team glow (kind 2) number {@code id}. Every game version has the
	 * first twelve; older data (1.21) has no more, so a higher number takes the colour it wraps to among the ones the
	 * data has, the way the colour table wraps for slots beyond it. The data is probed once per source and kind
	 * (again when its revision changes), as every unit and effect of a high slot asks.
	 */
	public static String getTeamTexturePath(final DataSource dataSource, final int kind, final long id) {
		final String prefix = "ReplaceableTextures\\" + getPathString(kind);
		if ((id < BASE_TEAM_COLORS) || (dataSource == null)) {
			return prefix + getIdString(id) + ".blp";
		}
		final long available = teamTextureCount(dataSource, kind, prefix);
		return prefix + getIdString((id < available) ? id : (id % available)) + ".blp";
	}

	private static long teamTextureCount(final DataSource dataSource, final int kind, final String prefix) {
		final Map<Integer, long[]> counts;
		synchronized (TEAM_TEXTURE_COUNTS) {
			counts = TEAM_TEXTURE_COUNTS.computeIfAbsent(dataSource, key -> new HashMap<>());
		}
		synchronized (counts) {
			long[] count = counts.get(kind);
			if ((count == null) || (count[0] != dataSource.revision())) {
				long available = BASE_TEAM_COLORS;
				while (ModelViewer.lookupSource(dataSource, prefix + getIdString(available) + ".blp") != null) {
					available++;
				}
				count = new long[] { dataSource.revision(), available };
				counts.put(kind, count);
			}
			return count[1];
		}
	}

	public static String getPathString(final long replaceableId) {
		return REPLACEABLE_ID_TO_STR.get(replaceableId);
	}

	/**
	 * Returns the texture a model shows for a replaceable ID when the instance does
	 * not assign one, or null if the ID has no such default (for example 21, the
	 * cursor's targeting icon, or IDs this table does not know).
	 */
	public static String getDefaultTexturePath(final long replaceableId) {
		final String pathString = getPathString(replaceableId);
		if ((pathString == null) || pathString.isEmpty()) {
			return null;
		}
		final String idString = ((replaceableId == 1) || (replaceableId == 2)) ? getIdString(0) : "";
		return "ReplaceableTextures\\" + pathString + idString + ".blp";
	}
}
