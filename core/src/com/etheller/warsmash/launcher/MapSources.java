package com.etheller.warsmash.launcher;

import java.util.Locale;

/**
 * The map sites the launcher offers and the one place that says which are on. A source is turned off in a release by
 * changing its row here; nothing is asked of any server for it.
 */
public enum MapSources {
	/** Searched in the launcher's own list; the map is taken on the site's page. */
	EPICWAR("EpicWar", "https://www.epicwar.com/maps/", true, null),
	/** Shown only as a page the player browses. */
	HIVE("Hive Workshop", "https://www.hiveworkshop.com/maps/", true, null),
	WC3MAPS("wc3maps", "https://www.wc3maps.com/", true, null);

	/** Turns the whole feature off, with the reason shown to the player (a string name), or leaves it on with null. */
	public static final boolean FEATURE_ON = true;
	public static final String FEATURE_OFF_REASON = "mapdl_unavailable_feature";

	public final String title;
	public final String home;
	public final boolean enabled;
	/** The string name of the text shown when the source is off; null for one that is on. */
	public final String offReason;

	MapSources(final String title, final String home, final boolean enabled, final String offReason) {
		this.title = title;
		this.home = home;
		this.enabled = enabled;
		this.offReason = offReason;
	}

	/** The text name that tells why this source cannot be used now, or null when it can. */
	public String unavailableText() {
		if (!FEATURE_ON) {
			return FEATURE_OFF_REASON;
		}
		if (this.enabled) {
			return null;
		}
		return this.offReason != null ? this.offReason : "mapdl_unavailable_source";
	}

	/** Why a source's page could not be had, as the string name of the dialog's text. */
	public enum Why {
		NETWORK("mapdl_unavailable_network"),
		REFUSED("mapdl_unavailable_refused"),
		ROBOTS("mapdl_unavailable_robots"),
		CHANGED("mapdl_unavailable_changed");

		public final String text;

		Why(final String text) {
			this.text = text;
		}
	}

	/** A source that cannot be used: the reason and the status the site answered with, when it did. */
	public static final class Unavailable extends java.io.IOException {
		private static final long serialVersionUID = 1L;
		public final Why why;

		public Unavailable(final Why why, final String detail, final Throwable cause) {
			super(why + (detail == null ? "" : " " + detail), cause);
			this.why = why;
		}
	}

	/** Whether the robots.txt of a site lets programs ask for the path: the rules of "User-agent: *" (and ours). */
	public static boolean robotsAllow(final String robots, final String path) {
		boolean applies = false;
		boolean rulesSeen = false;
		int longestAllow = -1;
		int longestDisallow = -1;
		for (String line : robots.split("\\r?\\n")) {
			final int hash = line.indexOf('#');
			if (hash >= 0) {
				line = line.substring(0, hash);
			}
			final int colon = line.indexOf(':');
			if (colon < 0) {
				continue;
			}
			final String key = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
			final String value = line.substring(colon + 1).trim();
			if (key.equals("user-agent")) {
				if (rulesSeen) {
					applies = false;
					rulesSeen = false;
				}
				applies |= value.equals("*") || MapDownloads.USER_AGENT.toLowerCase(Locale.ROOT)
						.startsWith(value.toLowerCase(Locale.ROOT));
			}
			else if (applies && (key.equals("allow") || key.equals("disallow"))) {
				rulesSeen = true;
				if (!value.isEmpty() && matches(value, path)) {
					if (key.equals("allow")) {
						longestAllow = Math.max(longestAllow, value.length());
					}
					else {
						longestDisallow = Math.max(longestDisallow, value.length());
					}
				}
			}
		}
		return longestDisallow < 0 || longestAllow >= longestDisallow;
	}

	private static boolean matches(final String rule, final String path) {
		final boolean end = rule.endsWith("$");
		final String body = end ? rule.substring(0, rule.length() - 1) : rule;
		final StringBuilder regex = new StringBuilder("^");
		for (final String part : body.split("\\*", -1)) {
			if (regex.length() > 1) {
				regex.append(".*");
			}
			regex.append(java.util.regex.Pattern.quote(part));
		}
		if (end) {
			regex.append('$');
		}
		return java.util.regex.Pattern.compile(regex.toString()).matcher(path).find();
	}
}
