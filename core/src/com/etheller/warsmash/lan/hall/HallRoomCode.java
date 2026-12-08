package com.etheller.warsmash.lan.hall;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import com.etheller.warsmash.lan.hall.HallInvite.InvalidInviteException;
import com.etheller.warsmash.lan.hall.HallInvite.Problem;

/** Four ASCII digits. The high three choose a public rendezvous; the last encodes the relay slot and password bit. */
public final class HallRoomCode {
	// These slot numbers are on the wire. Never reorder them or substitute the joining phone's preferred relay.
	private static final String[] BUILT_IN = { "tcp://public.easytier.top:11010", "tcp://easytier.weiai.org.cn:11010",
			"tcp://225284.xyz:11010", "udp://us01.225284.xyz:11010" };
	private static final int CUSTOM_SLOT = 4;

	private HallRoomCode() {
	}

	public static boolean isCode(final String text) {
		if (text == null || text.length() != 4 || text.charAt(0) == '0') {
			return false;
		}
		for (int i = 0; i < 4; i++) {
			if (text.charAt(i) < '0' || text.charAt(i) > '9') {
				return false;
			}
		}
		return true;
	}

	public static boolean needsCustomNode(final String text) {
		return isCode(text) && slot(text) == CUSTOM_SLOT;
	}

	/** The node fixed by this protocol slot, or null for a non-built-in slot. */
	public static String builtInNode(final int slot) {
		return slot >= 0 && slot < BUILT_IN.length ? BUILT_IN[slot] : null;
	}

	private static int slot(final String code) {
		return (code.charAt(3) - '0') / 2;
	}

	static boolean passwordRequired(final String code) {
		return ((code.charAt(3) - '0') & 1) != 0;
	}

	private static int slotForNode(final String normalizedNode) {
		for (int i = 0; i < BUILT_IN.length; i++) {
			if (BUILT_IN[i].equals(normalizedNode)) {
				return i;
			}
		}
		return CUSTOM_SLOT;
	}

	static String generate(final String normalizedNode, final boolean locked, final SecureRandom random) {
		final int prefix = 100 + random.nextInt(900);
		return Integer.toString(prefix * 10 + slotForNode(normalizedNode) * 2 + (locked ? 1 : 0));
	}

	static String resolveNode(final String code, final String customNode) throws InvalidInviteException {
		final String builtIn = builtInNode(slot(code));
		if (builtIn != null) {
			return builtIn;
		}
		final String normalized = normalizeNode(customNode);
		if (slotForNode(normalized) != CUSTOM_SLOT) {
			throw new InvalidInviteException(Problem.NODE);
		}
		return normalized;
	}

	/** Use the same address bytes for slot lookup, network derivation and storage. No lookup or connection is needed. */
	static String normalizeNode(final String text) throws InvalidInviteException {
		try {
			final URI uri = new URI(HallNode.normalize(text)).parseServerAuthority();
			String host = uri.getHost();
			if (host == null || uri.getRawUserInfo() != null || uri.getRawFragment() != null) {
				throw new InvalidInviteException(Problem.NODE);
			}
			if (host.endsWith(".")) {
				host = host.substring(0, host.length() - 1);
			}
			final String scheme = uri.getScheme();
			final boolean socket = "tcp".equals(scheme) || "udp".equals(scheme);
			final String path = uri.getRawPath();
			final String query = uri.getRawQuery();
			if (socket && (uri.getPort() < 1 || (!path.isEmpty() && !"/".equals(path)) || query != null)) {
				throw new InvalidInviteException(Problem.NODE);
			}
			final String node = scheme + "://" + host + (uri.getPort() < 0 ? "" : ":" + uri.getPort())
					+ (socket ? "" : path) + (query == null ? "" : "?" + query);
			if (node.length() > HallNode.MAX_LENGTH || !StandardCharsets.UTF_8.newEncoder().canEncode(node)) {
				throw new InvalidInviteException(Problem.NODE);
			}
			return node;
		}
		catch (final URISyntaxException | IllegalArgumentException e) {
			throw new InvalidInviteException(Problem.NODE);
		}
	}
}
