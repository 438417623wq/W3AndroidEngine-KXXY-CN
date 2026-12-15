package com.etheller.warsmash.compat;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What the board does for one map: which families are registered, and whether a call the game has no code for answers
 * the value its type needs or ends the run. A map that is known to use only part of the platform can leave the rest
 * out, so that a family added later does not change how it plays.
 */
public final class MapProfile {
	private final String id;
	private final String note;
	private final Set<String> families;
	private final boolean stubsAllowed;

	private MapProfile(final String id, final String note, final Set<String> families, final boolean stubsAllowed) {
		this.id = id;
		this.note = note;
		this.families = families;
		this.stubsAllowed = stubsAllowed;
	}

	/** A profile that registers every family and lets calls without code answer nothing, as a map with no profile. */
	public static MapProfile all(final String id, final String note) {
		return new MapProfile(id, note, Collections.<String>emptySet(), true);
	}

	public static MapProfile of(final String id, final String note, final boolean stubsAllowed,
			final String... families) {
		return new MapProfile(id, note, new LinkedHashSet<>(Arrays.asList(families)), stubsAllowed);
	}

	/** The same profile with calls without code ending the run, for a test that is looking for the gaps. */
	public MapProfile strict() {
		return new MapProfile(this.id + "-strict", this.note, this.families, false);
	}

	public String id() {
		return this.id;
	}

	public String note() {
		return this.note;
	}

	public boolean allows(final String familyId) {
		return this.families.isEmpty() || this.families.contains(familyId);
	}

	public boolean stubsAllowed() {
		return this.stubsAllowed;
	}
}
