package com.etheller.warsmash.compat;

import java.util.List;

import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.util.NativeGapSink;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.WarsmashUI;

/**
 * The board the natives of a map platform land on. One entry point registers them all, one place decides what a map
 * gets, and one file says what it asked for that this game could not answer.
 *
 * <p>
 * The natives are grouped into families, and a family is the unit a profile switches: the arithmetic and string calls
 * of the platform's script language, the DzAPI calls of the Chinese map platforms, the EX calls behind their Lua
 * script server, and the handful of "X_" calls the zombie map needs. A call the game has no code for is answered with
 * the value its declared type needs and counted in the report, never silently declared away.
 *
 * <p>
 * Two properties change what the board does, for a run that is looking into a map:
 * <ul>
 * <li>{@code -Dwarsmash.compat=off} registers nothing, as a game without the board;</li>
 * <li>{@code -Dwarsmash.compat=strict} ends the run at the first call that has no code;</li>
 * <li>{@code -Dwarsmash.compat.profile=<id>} takes a profile by name instead of by the map's name.</li>
 * </ul>
 */
public final class CompatModule {
	public static final String MODE_PROPERTY = "warsmash.compat";
	public static final String PROFILE_PROPERTY = "warsmash.compat.profile";

	private static final List<NativeFamily> FAMILIES = List.of(new BitStringFamily(), new DzApiFamily(),
			new ExFamily(), new XFamily());

	private CompatModule() {
	}

	/**
	 * Registers the platform's natives for a map that is loading, and installs the report of what it asks for.
	 */
	public static void install(final JassProgram program, final War3MapViewer viewer, final WarsmashUI ui) {
		if (!enabled()) {
			// Do not attribute this game's missing calls to the previous game's report.
			NativeGapSink.set(null);
			Log.info("compat: off, skipping map platform families");
			return;
		}
		final String mapName = mapName(viewer);
		final MapProfile profile = profileFor(mapName);
		final CompatReport report = CompatReport.forRun(mapName, profile.id());
		register(program, viewer, ui, profile, report);
		report.install();
		Log.info("compat: " + profile.id() + " for " + (mapName.isEmpty() ? "a map without a name" : mapName) + " ("
				+ profile.note() + ")");
	}

	/**
	 * Registers the platform's natives without a report file, for a test or a caller that only needs the calls. The
	 * profile and the report are the ones a run would use, so a test exercises the same answers a map gets.
	 */
	public static void registerNatives(final JassProgram program, final War3MapViewer viewer, final WarsmashUI ui) {
		if (!enabled()) {
			return;
		}
		final String mapName = mapName(viewer);
		register(program, viewer, ui, profileFor(mapName), CompatReport.none());
	}

	/** Whether a native of this name is one a map platform provides, so that a map's script may declare it. */
	public static boolean provides(final String name) {
		for (final NativeFamily family : FAMILIES) {
			if (family.provides(name)) {
				return true;
			}
		}
		return false;
	}

	private static void register(final JassProgram program, final War3MapViewer viewer, final WarsmashUI ui,
			final MapProfile profile, final CompatReport report) {
		final CompatContext context = new CompatContext(program, viewer, ui, profile, report);
		for (final NativeFamily family : FAMILIES) {
			if (!profile.allows(family.id())) {
				Log.info("compat: " + profile.id() + " leaves out the " + family.id() + " natives");
				continue;
			}
			family.register(context);
			report.family(family.id(), context.takeRegistered());
		}
	}

	private static boolean enabled() {
		return !"off".equalsIgnoreCase(System.getProperty(MODE_PROPERTY, "on"));
	}

	private static boolean strict() {
		return "strict".equalsIgnoreCase(System.getProperty(MODE_PROPERTY, "on"));
	}

	private static MapProfile profileFor(final String mapName) {
		final String forced = System.getProperty(PROFILE_PROPERTY);
		final MapProfile profile = forced == null || forced.isEmpty() ? CompatProfiles.forMap(mapName)
				: CompatProfiles.byId(forced);
		return strict() ? profile.strict() : profile;
	}

	private static String mapName(final War3MapViewer viewer) {
		if (viewer == null) {
			return "";
		}
		try {
			// The name the map's information holds is full of the game's colour codes; a report and a profile match
			// are read from the words a player would see.
			return viewer.getMapConfig() == null ? "" : CompatProfiles.displayName(viewer.getMapConfig().getMapName());
		}
		catch (final RuntimeException error) {
			return "";
		}
	}
}
