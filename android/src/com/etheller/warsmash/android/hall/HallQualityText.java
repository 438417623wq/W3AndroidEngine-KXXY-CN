package com.etheller.warsmash.android.hall;

import com.etheller.warsmash.lan.LanSession;
import com.etheller.warsmash.lan.LanSessions;
import com.etheller.warsmash.lan.hall.HallMember;
import com.etheller.warsmash.launcher.LauncherText;

/** The same measured quality labels on the hall page and the floating member card. */
public final class HallQualityText {
	private HallQualityText() {
	}

	public static String latency(final HallMember member) {
		if (member.self()) {
			return "";
		}
		if (member.measurementFresh() && member.measuredRttMs() >= 0) {
			return LauncherText.get("hall_measured_rtt", member.measuredRttMs());
		}
		if (member.latencyMs() >= 0) {
			return LauncherText.get("hall_estimated_rtt", member.latencyMs());
		}
		return "—";
	}

	public static String detail(final HallMember member) {
		if (member.self()) {
			return member.address();
		}
		final String path = path(member);
		if (member.measurementFresh()) {
			if (member.measuredRttMs() >= 0 && member.measuredJitterMs() >= 0) {
				return path + "\n" + LauncherText.get("hall_quality_detail", member.measuredP95Ms(),
						member.measuredJitterMs(), member.measuredLossPercent());
			}
			if (member.measuredRttMs() < 0 && member.measuredLossPercent() >= 0) {
				return path + "\n" + LauncherText.get("hall_quality_timeout", member.measuredLossPercent());
			}
		}
		return path + "\n" + LauncherText.get("hall_quality_waiting");
	}

	public static String path(final HallMember member) {
		final String route = member.direct() ? LauncherText.get("hall_direct") : LauncherText.get("hall_relay");
		final String transport = member.transport();
		return transport.isEmpty() ? route : route + " · " + transport.toUpperCase(java.util.Locale.ROOT);
	}

	public static int color(final HallMember member) {
		if (member.self() || !member.measurementFresh()) {
			return 0xFF9FB4B4;
		}
		if (member.measuredLossPercent() > 5 || member.measuredJitterMs() > 30) {
			return 0xFFFF6E6E;
		}
		if (member.measuredRttMs() < 0) {
			return 0xFF9FB4B4;
		}
		return member.measuredRttMs() < 60 ? 0xFF6FDD7A
				: member.measuredRttMs() < 150 ? 0xFFF5C542 : 0xFFFF6E6E;
	}

	/** The connection mode is a preference; the game's own START setup decides its turn timing. */
	public static String mode(final HallManager manager) {
		return LauncherText.get(manager.isLowLatency() ? "hall_mode_fast" : "hall_mode_standard");
	}

	public static String game() {
		final LanSession session = LanSessions.current();
		if (session == null) {
			return "";
		}
		final StringBuilder text = new StringBuilder();
		final int rtt = session.rttMs();
		if (rtt >= 0) {
			text.append(LauncherText.get("hall_host_rtt", rtt));
		}
		final net.warsmash.lan.LanGameSetup setup = session.setup();
		if (setup != null) {
			if (text.length() > 0) {
				text.append('\n');
			}
			text.append(LauncherText.get(setup.turnSteps == 1 ? "hall_game_fast" : "hall_game_standard"));
		}
		return text.toString();
	}
}
