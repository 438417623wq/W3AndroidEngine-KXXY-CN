package com.etheller.warsmash.lan.hall;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;

/**
 * A v1 invitation carries a hall identity and either an open key or a password requirement. A v2 room code only
 * locates an EasyTier network: a member on that network must confirm the actual hall identity. Only a created or
 * confirmed hall can be saved, and neither version saves the password in its record.
 */
public final class HallInvite {
	public static final String PREFIX = "W3HALL1:";
	private static final String RECORD_PREFIX = "W3HALL2:";
	/** The magic of the readable v1 form, which an invitation may also be pasted as. */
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
	private final String roomCode; // null for v1; hallId and lobbyName are null only for a pending v2 join

	private HallInvite(final String hallId, final String lobbyName, final String node, final String key,
			final boolean passwordRequired, final String roomCode) {
		this.hallId = hallId;
		this.lobbyName = lobbyName;
		this.node = node;
		this.key = key;
		this.passwordRequired = passwordRequired;
		this.roomCode = roomCode;
	}

	/** A new v1 hall, with a key of its own when no password is set. */
	public static HallInvite create(final String node, final String lobbyName, final String password)
			throws InvalidInviteException {
		final String normalizedNode = legacyNode(node);
		final String name = cleanName(lobbyName);
		if (name == null) {
			throw new InvalidInviteException(Problem.NAME);
		}
		final boolean required = usesPassword(password);
		final String id = randomId();
		final byte[] secretBytes = new byte[16];
		RANDOM.nextBytes(secretBytes);
		return new HallInvite(id, name, normalizedNode, hex(secretBytes), required, null);
	}

	/** A new v2 hall. The internal room id is independent of its public rendezvous code. */
	public static HallInvite createShort(final String node, final String lobbyName, final String password)
			throws InvalidInviteException {
		final String normalizedNode = HallRoomCode.normalizeNode(node);
		final String name = roomName(lobbyName, true);
		final boolean required = usesPassword(password);
		if (required && !StandardCharsets.UTF_8.newEncoder().canEncode(password)) {
			throw new InvalidInviteException(Problem.PASSWORD);
		}
		final String code = HallRoomCode.generate(normalizedNode, required, RANDOM);
		return new HallInvite(randomId(), name, normalizedNode, null, required, code);
	}

	/** Resolve only the advertised network. A short code never supplies a trusted id or lobby name. */
	public static HallInvite fromRoomCode(final String text, final String customNode) throws InvalidInviteException {
		if (!HallRoomCode.isCode(text)) {
			throw new InvalidInviteException(text == null || text.trim().isEmpty() ? Problem.EMPTY : Problem.FORMAT);
		}
		return new HallInvite(null, null, HallRoomCode.resolveNode(text, customNode), null,
				HallRoomCode.passwordRequired(text), text);
	}

	/** Bind the identity reported by a live member, without changing the rendezvous or retargeting a known hall. */
	public HallInvite confirmRoom(final String hallId, final String name) throws InvalidInviteException {
		if (!isStrictId(hallId) || (hasRoomIdentity() && !this.hallId.equals(hallId))) {
			throw new InvalidInviteException(Problem.HALL_ID);
		}
		final String checkedName = roomName(name, false);
		if (hasRoomIdentity()) {
			if (!this.lobbyName.equals(checkedName)) {
				throw new InvalidInviteException(Problem.NAME);
			}
			return this;
		}
		return new HallInvite(hallId, checkedName, this.node, null, this.passwordRequired, this.roomCode);
	}

	/** A creator may type padding; an identity sent or saved by a member must already be canonical. */
	private static String roomName(final String text, final boolean allowPadding) throws InvalidInviteException {
		String name = text;
		if (allowPadding && text != null) {
			int start = 0;
			int end = text.length();
			while (start < end && text.charAt(start) == ' ') {
				start++;
			}
			while (start < end && text.charAt(end - 1) == ' ') {
				end--;
			}
			name = text.substring(start, end);
		}
		if (!isRoomName(name)) {
			throw new InvalidInviteException(Problem.NAME);
		}
		return name;
	}

	/** Canonical wire/storage name. Presence packets can use the same check without allocations or exceptions. */
	static boolean isRoomName(final String name) {
		if (name == null || name.isEmpty() || name.length() > MAX_NAME || name.charAt(0) <= ' '
				|| name.charAt(name.length() - 1) <= ' ') {
			return false;
		}
		boolean visible = false;
		for (int i = 0; i < name.length();) {
			final int c = name.codePointAt(i);
			// codePointAt returns a surrogate code unit only if it is unpaired (not encodable as UTF-8).
			if ((c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE) || Character.isISOControl(c)
					|| c == '\u2028' || c == '\u2029') {
				return false;
			}
			visible |= !Character.isWhitespace(c) && !Character.isSpaceChar(c);
			i += Character.charCount(c);
		}
		return visible;
	}

	/** A complete local record, also shareable for v1 only. A pending join must not be persisted as a known hall. */
	public String encode() {
		if (!hasRoomIdentity()) {
			throw new IllegalStateException("cannot save an unconfirmed room code");
		}
		if (this.roomCode != null) {
			return encodeRecord(RECORD_PREFIX, "v=2\ncode=" + this.roomCode + "\nnode=" + this.node + "\npw="
					+ (this.passwordRequired ? "1" : "0") + "\nid=" + this.hallId + "\nname=" + this.lobbyName + "\n");
		}
		final String payload = VERSION_LINE + "\n" + "id=" + this.hallId + "\n" + "node=" + this.node + "\n" + "name="
				+ this.lobbyName + "\n" + "pw=" + (this.passwordRequired ? "1" : "0") + "\n"
				+ (this.passwordRequired ? "" : "key=" + this.key + "\n");
		return encodeRecord(PREFIX, payload);
	}

	private static String encodeRecord(final String prefix, final String payload) {
		return prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
	}

	/** Restore trusted local storage (both versions); do not pass arbitrary pasted text as a saved record. */
	public static HallInvite decode(final String text) throws InvalidInviteException {
		if (text != null && text.startsWith(RECORD_PREFIX)) {
			return decodeRoomRecord(text);
		}
		return decodeLegacy(text);
	}

	/** Paste-facing long invitation parser. Neither a four-digit code nor a v2 local record is a v1 invitation. */
	public static HallInvite decodeLegacy(final String text) throws InvalidInviteException {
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
		else if (!trimmed.regionMatches(true, 0, RECORD_PREFIX, 0, RECORD_PREFIX.length())
				&& trimmed.contains("id=") && trimmed.contains("node=")) {
			payload = trimmed;
		}
		else {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		return parseLegacy(payload);
	}

	private static HallInvite decodeRoomRecord(final String record) throws InvalidInviteException {
		// A bounded local format, not the whitespace-tolerant, extensible v1 chat format.
		if (record.length() > 2048) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		final String payload;
		try {
			payload = new String(Base64.getUrlDecoder().decode(record.substring(RECORD_PREFIX.length())),
					StandardCharsets.UTF_8);
		}
		catch (final IllegalArgumentException e) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		final String[] lines = payload.split("\n", -1);
		if (lines.length != 7 || !lines[6].isEmpty()) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		if (!"v=2".equals(lines[0])) {
			throw new InvalidInviteException(Problem.VERSION);
		}
		final String code = recordField(lines[1], "code=");
		final String node = recordField(lines[2], "node=");
		final String pw = recordField(lines[3], "pw=");
		final HallInvite pending = fromRoomCode(code, node);
		if (!pending.node.equals(node)) {
			throw new InvalidInviteException(Problem.NODE);
		}
		if (!(pending.passwordRequired ? "1" : "0").equals(pw)) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		final HallInvite restored = pending.confirmRoom(recordField(lines[4], "id="), recordField(lines[5], "name="));
		// Reject noncanonical Base64 and lossy UTF-8 decoding rather than silently changing a saved identity.
		if (!restored.encode().equals(record)) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		return restored;
	}

	private static String recordField(final String line, final String prefix) throws InvalidInviteException {
		if (!line.startsWith(prefix)) {
			throw new InvalidInviteException(Problem.FORMAT);
		}
		return line.substring(prefix.length());
	}

	private static HallInvite parseLegacy(final String payload) throws InvalidInviteException {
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
					if ("2".equals(value)) {
						// A local v2 identity cannot become a pasted invitation by adding a later v=1 line.
						throw new InvalidInviteException(Problem.VERSION);
					}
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
		final String normalizedNode = legacyNode(node);
		final String cleanName = cleanName(name);
		if (cleanName == null) {
			throw new InvalidInviteException(Problem.NAME);
		}
		final boolean required = "1".equals(pw);
		if (required) {
			if ((key != null) && !key.isEmpty()) {
				throw new InvalidInviteException(Problem.FORMAT);
			}
			return new HallInvite(hallId, cleanName, normalizedNode, null, true, null);
		}
		if (!isHexKey(key)) {
			throw new InvalidInviteException(Problem.KEY);
		}
		return new HallInvite(hallId, cleanName, normalizedNode, key.toLowerCase(Locale.ROOT), false, null);
	}

	/** The public EasyTier name; password isolation is provided by the network secret, not this name. */
	public String networkName() {
		return this.roomCode == null ? "W3HALL-" + this.hallId : "W3HALL2-" + shortDigest("name", null).substring(0, 24);
	}

	/** The secret for an open four-digit code is public and reproducible; an odd code always needs the password. */
	public String networkSecret(final String password) {
		if (!this.passwordRequired) {
			return this.roomCode == null ? this.key : shortDigest("secret", null);
		}
		if ((password == null) || password.isEmpty() || (password.length() > MAX_PASSWORD)) {
			throw new IllegalArgumentException("password required");
		}
		if (this.roomCode != null) {
			if (!StandardCharsets.UTF_8.newEncoder().canEncode(password)) {
				throw new IllegalArgumentException("invalid password");
			}
			return shortDigest("secret", password);
		}
		final MessageDigest digest = sha256();
		digest.update("w3hall-secret-v1\n".getBytes(StandardCharsets.UTF_8));
		digest.update(this.hallId.getBytes(StandardCharsets.UTF_8));
		digest.update((byte) '\n');
		return hex(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
	}

	/** Separate name/secret and v1/v2 domains. The real hall id and display name never enter the rendezvous. */
	private String shortDigest(final String purpose, final String password) {
		final MessageDigest digest = sha256();
		digest.update(("w3hall-" + purpose + "-v2\n").getBytes(StandardCharsets.UTF_8));
		digest.update(this.node.getBytes(StandardCharsets.UTF_8));
		digest.update((byte) '\n');
		digest.update(this.roomCode.getBytes(StandardCharsets.US_ASCII));
		if (password != null) {
			digest.update((byte) '\n');
			digest.update(password.getBytes(StandardCharsets.UTF_8));
		}
		return hex(digest.digest());
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (final NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public String roomCode() {
		return this.roomCode;
	}

	public boolean hasRoomIdentity() {
		return this.hallId != null;
	}

	/** A pending join still needs a stable local tunnel instance name; it must never advertise that as a hall id. */
	public String hallId() {
		return hasRoomIdentity() ? this.hallId : "code-" + this.roomCode;
	}

	public String lobbyName() {
		return hasRoomIdentity() ? this.lobbyName : this.roomCode;
	}

	public String node() {
		return this.node;
	}

	public boolean passwordRequired() {
		return this.passwordRequired;
	}

	public String shareText() {
		return this.roomCode == null ? encode() : this.roomCode;
	}

	public String displayId() {
		return this.roomCode == null ? this.hallId.substring(0, 5) + "-" + this.hallId.substring(5) : this.roomCode;
	}

	@Override
	public boolean equals(final Object other) {
		if (!(other instanceof HallInvite)) {
			return false;
		}
		final HallInvite that = (HallInvite) other;
		return Objects.equals(this.roomCode, that.roomCode) && Objects.equals(this.hallId, that.hallId)
				&& this.node.equals(that.node) && this.passwordRequired == that.passwordRequired
				&& Objects.equals(this.lobbyName, that.lobbyName);
	}

	@Override
	public int hashCode() {
		return hasRoomIdentity() ? this.hallId.hashCode() : this.roomCode.hashCode();
	}

	private static String legacyNode(final String node) throws InvalidInviteException {
		try {
			return HallNode.normalize(node);
		}
		catch (final IllegalArgumentException e) {
			throw new InvalidInviteException(Problem.NODE);
		}
	}

	private static boolean usesPassword(final String password) throws InvalidInviteException {
		if (password != null && password.length() > MAX_PASSWORD) {
			throw new InvalidInviteException(Problem.PASSWORD);
		}
		return password != null && !password.isEmpty();
	}

	private static String randomId() {
		final byte[] raw = new byte[6];
		RANDOM.nextBytes(raw);
		return crockford(raw);
	}

	/** On the wire an id is canonical; only hand-copied v1 invitations accept Crockford aliases or grouping. */
	static boolean isStrictId(final String id) {
		if (id == null || id.length() != ID_LENGTH) {
			return false;
		}
		for (int i = 0; i < id.length(); i++) {
			if (CROCKFORD.indexOf(id.charAt(i)) < 0) {
				return false;
			}
		}
		return true;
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
