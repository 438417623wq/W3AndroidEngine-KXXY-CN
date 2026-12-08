package com.etheller.warsmash.lan.hall;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;

/** A one-way hall announcement: W3RP, version, UTF-8 name byte count, ten ASCII id bytes, then the name. */
public final class HallRoomPresence {
	private static final int MAGIC = 0x57335250; // W3RP, independent of the probe magic.
	private static final byte VERSION = 1;
	private static final int ID_LENGTH = 10;
	private static final int HEADER_BYTES = 4 + 1 + 1 + ID_LENGTH;
	// MAX_NAME counts UTF-16 code units, each costing at most three UTF-8 bytes (a pair costs four).
	static final int MAX_PACKET_BYTES = HEADER_BYTES + 3 * HallInvite.MAX_NAME;

	/** What a known source last advertised, not proof that this device should join that room. */
	public static final class Claim {
		public final String address, hallId, name;

		public Claim(final String address, final String hallId, final String name) {
			this.address = address;
			this.hallId = hallId;
			this.name = name;
		}
	}

	private final String hallId, name;
	final byte[] packet;

	private HallRoomPresence(final String hallId, final String name, final byte[] packet) {
		this.hallId = hallId;
		this.name = name;
		this.packet = packet;
	}

	boolean matches(final String hallId, final String name) {
		return this.hallId.equals(hallId) && this.name.equals(name);
	}

	/** Keep one encoded packet for all peers and ticks until the local identity changes. */
	static HallRoomPresence encode(final String hallId, final String name) {
		if (!HallInvite.isStrictId(hallId) || !HallInvite.isRoomName(name)) { return null; }
		// The canonical name check rejects unpaired surrogates before UTF-8 encoding.
		final byte[] utf8 = name.getBytes(StandardCharsets.UTF_8);
		final byte[] packet = ByteBuffer.allocate(HEADER_BYTES + utf8.length).putInt(MAGIC).put(VERSION)
				.put((byte) utf8.length).put(hallId.getBytes(StandardCharsets.US_ASCII)).put(utf8).array();
		return new HallRoomPresence(hallId, name, packet);
	}

	static Claim decode(final String address, final ByteBuffer packet) {
		if (packet.remaining() <= HEADER_BYTES || packet.remaining() > MAX_PACKET_BYTES
				|| packet.getInt() != MAGIC || packet.get() != VERSION) { return null; }
		final int nameBytes = packet.get() & 0xff;
		if (packet.remaining() != ID_LENGTH + nameBytes) { return null; }
		final byte[] id = new byte[ID_LENGTH];
		packet.get(id);
		final String hallId = new String(id, StandardCharsets.US_ASCII);
		if (!HallInvite.isStrictId(hallId)) { return null; }
		try {
			// A fresh decoder reports malformed UTF-8 rather than silently changing the advertised name.
			final String name = StandardCharsets.UTF_8.newDecoder().decode(packet).toString();
			return HallInvite.isRoomName(name) ? new Claim(address, hallId, name) : null;
		}
		catch (final CharacterCodingException ignored) { return null; }
	}
}
