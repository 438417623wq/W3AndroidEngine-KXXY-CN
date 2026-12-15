package com.etheller.warsmash.lan.hall;

import java.util.Locale;

/**
 * The address of an EasyTier node (a shared relay or a self-hosted one) as the tunnel configuration takes it. A bare
 * host is read as {@code tcp://host:11010}; the WebSocket schemes keep their own default port.
 */
public final class HallNode {
	public static final int DEFAULT_PORT = 11010;
	public static final int MAX_LENGTH = 200;

	private HallNode() {
	}

	/**
	 * The URI in the form EasyTier accepts.
	 *
	 * @throws IllegalArgumentException when it is not a relay address this app can dial
	 */
	public static String normalize(final String text) {
		if (text == null) {
			throw new IllegalArgumentException("node is missing");
		}
		String uri = text.trim();
		if (uri.isEmpty()) {
			throw new IllegalArgumentException("node is missing");
		}
		if (uri.length() > MAX_LENGTH) {
			throw new IllegalArgumentException("node is too long");
		}
		for (int i = 0; i < uri.length(); i++) {
			final char c = uri.charAt(i);
			if (Character.isWhitespace(c) || (c == '"') || (c == '\'') || (c == '\\') || (c == '<') || (c == '>')) {
				throw new IllegalArgumentException("node contains a character that cannot be used");
			}
		}
		int schemeEnd = uri.indexOf("://");
		if (schemeEnd < 0) {
			uri = "tcp://" + uri;
			schemeEnd = "tcp".length();
		}
		final String scheme = uri.substring(0, schemeEnd).toLowerCase(Locale.ROOT);
		if (!scheme.equals("tcp") && !scheme.equals("udp") && !scheme.equals("ws") && !scheme.equals("wss")) {
			throw new IllegalArgumentException("unsupported node scheme: " + scheme);
		}
		final String rest = uri.substring(schemeEnd + 3);
		if (rest.isEmpty() || rest.startsWith("/") || rest.startsWith(":")) {
			throw new IllegalArgumentException("node has no host");
		}
		final int slash = rest.indexOf('/');
		final String authority = slash < 0 ? rest : rest.substring(0, slash);
		final String path = slash < 0 ? "" : rest.substring(slash);
		final int colon = authority.lastIndexOf(':');
		final String host;
		String port = null;
		if (authority.startsWith("[")) {
			final int close = authority.indexOf(']');
			if (close < 0) {
				throw new IllegalArgumentException("node has an unfinished IPv6 address");
			}
			host = authority.substring(0, close + 1);
			if (close + 1 < authority.length()) {
				if (authority.charAt(close + 1) != ':') {
					throw new IllegalArgumentException("node has a bad port");
				}
				port = authority.substring(close + 2);
			}
		}
		else if (colon >= 0) {
			host = authority.substring(0, colon);
			port = authority.substring(colon + 1);
		}
		else {
			host = authority;
		}
		if (host.isEmpty()) {
			throw new IllegalArgumentException("node has no host");
		}
		if (port != null) {
			final int number;
			try {
				number = Integer.parseInt(port);
			}
			catch (final NumberFormatException e) {
				throw new IllegalArgumentException("node has a bad port");
			}
			if ((number < 1) || (number > 65535)) {
				throw new IllegalArgumentException("node has a bad port");
			}
		}
		else if (scheme.equals("tcp") || scheme.equals("udp")) {
			port = Integer.toString(DEFAULT_PORT);
		}
		final String normalizedHost = host.toLowerCase(Locale.ROOT);
		return scheme + "://" + normalizedHost + (port == null ? "" : ":" + port) + path;
	}
}
