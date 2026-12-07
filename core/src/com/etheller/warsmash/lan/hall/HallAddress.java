package com.etheller.warsmash.lan.hall;

/** Reading the hall's overlay addresses: which of them belong to a hall, and how they are shown. */
public final class HallAddress {
	private static final String PREFIX = "10.126.126.";

	private HallAddress() {
	}

	/** The address without its prefix length when it is a member's address in a hall, else null. */
	public static String normalized(final String virtualIp) {
		if (virtualIp == null) {
			return null;
		}
		final String text = virtualIp.trim();
		final int slash = text.indexOf('/');
		final String address = slash < 0 ? text : text.substring(0, slash);
		if (!address.startsWith(PREFIX)) {
			return null;
		}
		final String host = address.substring(PREFIX.length());
		if (host.isEmpty() || (host.length() > 3)) {
			return null;
		}
		try {
			final int number = Integer.parseInt(host);
			return ((number >= 1) && (number <= 254)) ? address : null;
		}
		catch (final NumberFormatException e) {
			return null;
		}
	}

	/** The host part, for showing beside a member's name. */
	public static String hostPart(final String virtualIp) {
		final String normalized = normalized(virtualIp);
		return normalized == null ? "" : normalized.substring(PREFIX.length());
	}
}
