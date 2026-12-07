package com.etheller.warsmash.lan.hall;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

/**
 * A lobby of players who join one EasyTier virtual network: the node that carries it, the hall's own identity and the
 * key or password that keeps other people out. There is no lobby server; EasyTier's network name and secret are the
 * lobby, so the hall goes on while the creator is away and any member can invite the next player.
 * <p>
 * An invitation is one line: {@code W3HALL1:} and the fields below in Base64, so a chat app can carry it. A hall with a
 * password carries no key at all: the secret is derived from the hall's id and the password, which is why a wrong
 * password simply makes a different network.
 */
public final class HallInvite {
	public static final String PREFIX = "W3HALL1:";
	/** The magic of the readable form, which an invitation may also be pasted as. */
	private static final String VERSION_LINE = "v=1";
	private static final String CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
	private static final int ID_LENGTH = 10;
	public static final int MAX_NAME = 40;
	public static final int MAX_PASSWORD = 64;

	private static final SecureRandom RANDOM = new SecureRandom();

	/** Why an invitation cannot be used; the pages say it in their own words. */
	public enum Problem {
		EMPTY, FORMAT, VERSION, HALL_ID, NODE, NAME, KEY, PASSWORD
	}

	public static final class InvalidInviteException extends Exception {
		private static final long serialVersionUID = 1L;
		private final Problem problem;

		InvalidInviteException(final Problem problem) {
			super(problem.name());
			this.problem = problem;
		}

		public Problem problem() {
			return this.problem;
		}
	}

	private final String hallId;
	private final String lobbyName;
	private final String node;
	private final String key;
	private final boolean passwordRequired;

	private HallInvite(final String hallId, final String lobbyName, final String node, final String key,
			final boolean passwordRequired) {
		this.hallId = hallId;
		this.lobbyName = lobbyName;
		this.node = node;
		this.key = key;
		this.passwordRequired = passwordRequired;
	}

	/** A new hall on this node, with no password and a key of its own. */
	public static HallInvite create(final String node, final String lobbyName, final String password)
			throws InvalidInviteException {
		final String normalizedNode;
		try {
			normalizedNode = HallNode.normalize(node);
		}
		catch (final IllegalArgumentException e) {
			throw new InvalidInviteException(Problem.NODE);
		}
		final String name = cleanName(lobbyName);
		if (name == null) {
			throw new InvalidInviteException(Problem.NAME);
		}
		final boolean required = (password != null) && !password.isEmpty();
		if (required && (password.length() > MAX_PASSWORD)) {
			throw new InvalidInviteException(Problem.PASSWORD);
		}
		final byte[] raw = new byte[6];
		RANDOM.nextBytes(raw);
		final String id = crockford(raw);
		final byte[] secretBytes = new byte[16];
		RANDOM.nextBytes(secretBytes);
		return new HallInvite(id, name, normalizedNode, hex(secretBytes), required);
	}

	/** The invitation code to send to a friend, as one line. */
	public String encode() {
		final String payload = VERSION_LINE + "\n" + "id=" + this.hallId + "\n" + "node=" + this.node + "\n" + "name="
				+ this.lobbyName + "\n" + "pw=" + (this.passwordRequired ? "1" : "0") + "\n"
				+ (this.passwordRequired ? "" : "key=" + this.key + "\n");
		return PREFIX + Base64.getUrlEncoder().withoutPadding()
				.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
	}

	/** The invitation a friend pasted, in either the one-line or the readable form. */
	public static HallInvite decode(final String text) throws InvalidInviteException {
		if (text == null) {
			throw new InvalidInviteException(Problem.EMPTY);
		}
		String trimmed = text.trim();
		if (trimmed.isEmpty()) {
			throw new InvalidInviteException(Problem.EMPTY);
		}
		String payload;
		if (trimmed.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
			String code = trimmed.substring(PREFIX.length());
			code = code.replaceAll("\\s", "");
			if (code.isEmpty()) {
				throw new InvalidInviteException(Problem.FORMAT);
			}
			try {
				payload = new String(Base64.getUrlDecoder().decode(code), StandardCharsets.UTF_8);
			}
			catch (final IllegalArgumentException e) {
				throw new InvalidInviteException(Problem.FORMAT);
			}
		}
		else if (trimmed.contains("id=") && trimmed.contains("node=")) {
			payload = trimmed;
		}
		else {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		return parse(payload);
	}

	private static HallInvite parse(final String payload) throws InvalidInviteException {
		String version = null;
		String id = null;
		String node = null;
		String name = null;
		String key = null;
		String pw = null;
		for (final String rawLine : payload.split("\r?\n")) {
			final String line = rawLine.trim();
			if (line.isEmpty()) {
				continue;
			}
			final int equals = line.indexOf('=');
			if (equals <= 0) {
				throw new InvalidInviteException(Problem.FORMAT);
			}
			final String field = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
			final String value = line.substring(equals + 1).trim();
			switch (field) {
				case "v":
					version = value;
					break;
				case "id":
					id = value;
					break;
				case "node":
					node = value;
					break;
				case "name":
					name = value;
					break;
				case "key":
					key = value;
					break;
				case "pw":
					pw = value;
					break;
				default:
					// a newer invitation may carry more; the known fields are enough
					break;
			}
		}
		if (!VERSION_LINE.substring(2).equals(version)) {
			throw new InvalidInviteException(version == null ? Problem.FORMAT : Problem.VERSION);
		}
		final String hallId = normalizeId(id);
		if (hallId == null) {
			throw new InvalidInviteException(Problem.HALL_ID);
		}
		final String normalizedNode;
		try {
			normalizedNode = HallNode.normalize(node);
		}
		catch (final IllegalArgumentException e) {
			throw new InvalidInviteException(Problem.NODE);
		}
		final String cleanName = cleanName(name);
		if (cleanName == null) {
			throw new InvalidInviteException(Problem.NAME);
		}
		final boolean required = "1".equals(pw);
		if (required) {
			if ((key != null) && !key.isEmpty()) {
				throw new InvalidInviteException(Problem.FORMAT);
			}
			return new HallInvite(hallId, cleanName, normalizedNode, null, true);
		}
		if (!isHexKey(key)) {
			throw new InvalidInviteException(Problem.KEY);
		}
		return new HallInvite(hallId, cleanName, normalizedNode, key.toLowerCase(Locale.ROOT), false);
	}

	/** The name EasyTier knows this network by; every member of one hall has the same. */
	public String networkName() {
		return "W3HALL-" + this.hallId;
	}

	/**
	 * The network secret every member of this hall uses. With a password the secret is derived, so the password never
	 * travels in the invitation and a wrong password forms a different network.
	 */
	public String networkSecret(final String password) {
		if (!this.passwordRequired) {
			return this.key;
		}
		if ((password == null) || password.isEmpty() || (password.length() > MAX_PASSWORD)) {
			throw new IllegalArgumentException("password required");
		}
		try {
			final MessageDigest digest = MessageDigest.getInstance("SHA-256");
			digest.update("w3hall-secret-v1\n".getBytes(StandardCharsets.UTF_8));
			digest.update(this.hallId.getBytes(StandardCharsets.UTF_8));
			digest.update((byte) '\n');
			digest.update(password.getBytes(StandardCharsets.UTF_8));
			return hex(digest.digest());
		}
		catch (final Exception e) {
			throw new IllegalStateException(e);
		}
	}

	public String hallId() {
		return this.hallId;
	}

	/** The lobby's name as people read it; two halls may share one. */
	public String lobbyName() {
		return this.lobbyName;
	}

	public String node() {
		return this.node;
	}

	public boolean passwordRequired() {
		return this.passwordRequired;
	}

	/** How the hall's id is written for people, in two groups. */
	public String displayId() {
		return this.hallId.substring(0, 5) + "-" + this.hallId.substring(5);
	}

	@Override
	public boolean equals(final Object other) {
		if (!(other instanceof HallInvite)) {
			return false;
		}
		final HallInvite that = (HallInvite) other;
		return this.hallId.equals(that.hallId) && this.node.equals(that.node)
				&& this.passwordRequired == that.passwordRequired && this.lobbyName.equals(that.lobbyName);
	}

	@Override
	public int hashCode() {
		return this.hallId.hashCode();
	}

	private static String cleanName(final String name) {
		if (name == null) {
			return null;
		}
		final String trimmed = name.trim();
		if (trimmed.isEmpty() || (trimmed.length() > MAX_NAME)) {
			return null;
		}
		for (int i = 0; i < trimmed.length(); i++) {
			if (Character.isISOControl(trimmed.charAt(i))) {
				return null;
			}
		}
		return trimmed;
	}

	private static String normalizeId(final String value) {
		if (value == null) {
			return null;
		}
		final StringBuilder letters = new StringBuilder();
		for (int i = 0; i < value.length(); i++) {
			char c = Character.toUpperCase(value.charAt(i));
			if ((c == '-') || (c == ' ')) {
				continue;
			}
			// Crockford reads I, L and O as the digits they look like, so a hand-copied id still works.
			if (c == 'I' || c == 'L') {
				c = '1';
			}
			else if (c == 'O') {
				c = '0';
			}
			if (CROCKFORD.indexOf(c) < 0) {
				return null;
			}
			letters.append(c);
		}
		return letters.length() == ID_LENGTH ? letters.toString() : null;
	}

	private static String crockford(final byte[] bytes) {
		final StringBuilder out = new StringBuilder(ID_LENGTH);
		long value = 0;
		for (int i = 0; i < 6; i++) {
			value = (value << 8) | (bytes[i] & 0xFFL);
		}
		// Six bytes are 48 bits and ten letters are 50: the two top bits are zero.
		value <<= 2;
		for (int i = ID_LENGTH - 1; i >= 0; i--) {
			out.append(CROCKFORD.charAt((int) ((value >>> (5 * i)) & 0x1F)));
		}
		return out.toString();
	}

	private static boolean isHexKey(final String key) {
		if (key == null || (key.length() < 32) || (key.length() > 64) || ((key.length() & 1) != 0)) {
			return false;
		}
		for (int i = 0; i < key.length(); i++) {
			final char c = key.charAt(i);
			if (!(((c >= '0') && (c <= '9')) || ((c >= 'a') && (c <= 'f')) || ((c >= 'A') && (c <= 'F')))) {
				return false;
			}
		}
		return true;
	}

	private static String hex(final byte[] bytes) {
		final StringBuilder out = new StringBuilder(bytes.length * 2);
		for (final byte b : bytes) {
			out.append(String.format(Locale.ROOT, "%02x", b & 0xFF));
		}
		return out.toString();
	}
}
