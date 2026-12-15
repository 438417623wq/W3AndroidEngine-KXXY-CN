package com.etheller.warsmash.lan.hall;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Small, versioned virtual-IP UDP echoes and optional one-way room announcements to the same known peers.
 * No Internet destinations, discovery, reflection to arbitrary ports, or larger replies are supported.
 */
public final class HallPeerProbe implements Closeable {
	public static final int PORT = 6115;
	static final int PACKET_BYTES = 24;
	static final int MAGIC = 0x57334831;
	static final int REQUEST = 1;
	static final int RESPONSE = 2;
	static final long CADENCE_NANOS = 1_000_000_000L;
	static final long TIMEOUT_NANOS = 900_000_000L;
	static final long ROOM_CLAIM_TTL_NANOS = 5 * CADENCE_NANOS;
	// One extra byte distinguishes even a truncated oversized datagram from a valid packet of either kind.
	static final int RECEIVE_BYTES = Math.max(PACKET_BYTES, HallRoomPresence.MAX_PACKET_BYTES) + 1;
	private static final int MAX_PEERS = 63;
	private final String selfAddress;
	private final long nonce = new SecureRandom().nextLong();
	private final Map<String, Peer> peers = new HashMap<>();
	private final Thread thread;
	private volatile DatagramSocket socket;
	private volatile boolean closed;
	private long sequence;
	private HallRoomPresence advertisedRoom;
	private boolean hasSentRoom;
	private long lastRoomSendNanos;

	private static final class Peer {
		final HallProbeWindow window = new HallProbeWindow();
		final InetAddress address;
		HallRoomPresence.Claim claim;
		long claimNanos;
		long pendingSequence;
		long sentNanos;
		long replyWindowNanos;
		int replies;
		Peer(final String address) throws IOException { this.address = InetAddress.getByName(address); }
		void expireClaim(final long now) {
			if (this.claim != null && now - this.claimNanos >= ROOM_CLAIM_TTL_NANOS) { this.claim = null; }
		}
	}

	public HallPeerProbe(final String selfAddress) {
		this(selfAddress, true);
	}

	/** Package-private to exercise the wire protocol with an in-memory socket in tests. */
	HallPeerProbe(final String selfAddress, final boolean startThread) {
		final String normalized = numericAddress(selfAddress);
		if (normalized == null) { throw new IllegalArgumentException("Not a hall address"); }
		this.selfAddress = normalized;
		this.thread = new Thread(this::run, "hall-peer-probe");
		this.thread.setDaemon(true);
		if (startThread) { this.thread.start(); }
	}

	public String selfAddress() { return this.selfAddress; }

	private static String numericAddress(final String input) {
		final String address = HallAddress.normalized(input);
		if (address == null) { return null; }
		// Canonical ASCII before lookup, deduplication or bind: alternate spellings must not bypass the self check.
		final int host = address.lastIndexOf('.') + 1;
		return address.substring(0, host) + Integer.parseInt(address.substring(host));
	}

	/** Replace the allowlist on each native report; departures discard both probe samples and room claims. */
	public synchronized void updateMembers(final List<HallMember> members) {
		if (this.closed) { return; }
		final Set<String> allowed = new HashSet<>();
		for (final HallMember member : members) {
			final String address = numericAddress(member.address());
			if (member.self() || address == null || address.equals(this.selfAddress) || allowed.size() >= MAX_PEERS) {
				continue;
			}
			allowed.add(address);
			if (!this.peers.containsKey(address)) {
				try { this.peers.put(address, new Peer(address)); }
				catch (final IOException ignored) { /* Numeric hall addresses do not need DNS. */ }
			}
		}
		this.peers.keySet().retainAll(allowed);
	}

	public synchronized List<HallMember> measuredMembers(final List<HallMember> members) {
		final long now = System.nanoTime();
		final List<HallMember> result = new ArrayList<>(members.size());
		for (final HallMember member : members) {
			final Peer peer = this.peers.get(numericAddress(member.address()));
			result.add(peer == null || member.self() ? member : peer.window.apply(member, now));
		}
		return result;
	}

	/** Advertise only a locally confirmed room. Null/null (or an invalid pair) disables announcements, not reception. */
	public synchronized void advertiseRoom(final String hallId, final String name) {
		if (this.closed || (this.advertisedRoom != null && this.advertisedRoom.matches(hallId, name))) { return; }
		this.advertisedRoom = HallRoomPresence.encode(hallId, name);
	}

	/** A snapshot of fresh claims from the latest native allowlist; the caller decides what they mean. */
	public synchronized List<HallRoomPresence.Claim> roomClaims() {
		return roomClaims(System.nanoTime());
	}

	synchronized List<HallRoomPresence.Claim> roomClaims(final long now) {
		final List<HallRoomPresence.Claim> result = new ArrayList<>();
		for (final Peer peer : this.peers.values()) {
			peer.expireClaim(now);
			if (peer.claim != null) { result.add(peer.claim); }
		}
		return result;
	}

	static byte[] packet(final int kind, final long nonce, final long sequence) {
		return ByteBuffer.allocate(PACKET_BYTES).putInt(MAGIC).putInt(kind).putLong(nonce).putLong(sequence).array();
	}

	static boolean validPacket(final byte[] data, final int length) {
		return length == PACKET_BYTES && data.length >= length && validPacket(ByteBuffer.wrap(data, 0, length));
	}

	private static boolean validPacket(final ByteBuffer buffer) {
		final int start = buffer.position();
		if (buffer.remaining() != PACKET_BYTES || buffer.getInt(start) != MAGIC) { return false; }
		final int kind = buffer.getInt(start + 4);
		return kind == REQUEST || kind == RESPONSE;
	}

	private void run() {
		long nextSend = System.nanoTime();
		final byte[] data = new byte[RECEIVE_BYTES];
		final DatagramPacket incoming = new DatagramPacket(data, data.length);
		try {
			while (!this.closed) {
				DatagramSocket current = this.socket;
				if (current == null) {
					try {
						current = new DatagramSocket(null);
						current.bind(new InetSocketAddress(InetAddress.getByName(this.selfAddress), PORT));
						current.setSoTimeout(100);
						this.socket = current;
						if (this.closed) { current.close(); return; }
					}
					catch (final IOException e) {
						if (current != null) { current.close(); }
						Thread.sleep(1000); // TUN may not have been established yet.
						continue;
					}
				}
				final long now = System.nanoTime();
				final boolean send = now - nextSend >= 0;
				if (send) { nextSend = now + CADENCE_NANOS; }
				tick(current, now, send);
				incoming.setLength(data.length); // The last receive may have been a shorter packet.
				try {
					current.receive(incoming);
					receive(current, incoming, System.nanoTime());
				}
				catch (final SocketTimeoutException ignored) { }
				catch (final IOException e) {
					current.close();
					this.socket = null;
				}
			}
		}
		catch (final InterruptedException e) { Thread.currentThread().interrupt(); }
		finally {
			final DatagramSocket current = this.socket;
			if (current != null) { current.close(); }
		}
	}

	synchronized void tick(final DatagramSocket current, final long now, final boolean send) {
		if (this.closed) { return; }
		// One decision for all peers, independent of pending echoes. Reconfiguring the room cannot reset the clock.
		final boolean sendRoom = send && this.advertisedRoom != null && !this.peers.isEmpty()
				&& (!this.hasSentRoom || now - this.lastRoomSendNanos >= CADENCE_NANOS);
		if (sendRoom) {
			this.hasSentRoom = true;
			this.lastRoomSendNanos = now;
		}
		for (final Peer peer : this.peers.values()) {
			peer.expireClaim(now);
			if (peer.pendingSequence != 0 && now - peer.sentNanos >= TIMEOUT_NANOS) {
				peer.window.add(-1, now, System.currentTimeMillis());
				peer.pendingSequence = 0;
			}
			if (send && peer.pendingSequence == 0) {
				peer.pendingSequence = ++this.sequence;
				peer.sentNanos = now;
				final byte[] bytes = packet(REQUEST, this.nonce, peer.pendingSequence);
				try { current.send(new DatagramPacket(bytes, bytes.length, peer.address, PORT)); }
				catch (final IOException ignored) {
					// Keep it pending so local send failures are counted as timeouts too.
				}
			}
			if (sendRoom) {
				final byte[] bytes = this.advertisedRoom.packet;
				try { current.send(new DatagramPacket(bytes, bytes.length, peer.address, PORT)); }
				catch (final IOException ignored) { /* Best effort; do not retry before the next cadence. */ }
			}
		}
	}

	synchronized void receive(final DatagramSocket current, final DatagramPacket incoming, final long now) {
		if (this.closed || incoming.getPort() != PORT || incoming.getAddress() == null) { return; }
		final String address = incoming.getAddress().getHostAddress();
		final Peer peer = this.peers.get(address);
		if (peer == null) { return; }
		final ByteBuffer buffer = ByteBuffer.wrap(incoming.getData(), incoming.getOffset(), incoming.getLength());
		if (!validPacket(buffer)) {
			final HallRoomPresence.Claim claim = HallRoomPresence.decode(address, buffer);
			if (claim != null) {
				peer.claim = claim;
				peer.claimNanos = now;
			}
			return; // Announcements have no response and never affect the echo window.
		}
		buffer.getInt();
		final int kind = buffer.getInt();
		final long incomingNonce = buffer.getLong();
		final long incomingSequence = buffer.getLong();
		if (kind == REQUEST) {
			if (now - peer.replyWindowNanos >= CADENCE_NANOS) {
				peer.replyWindowNanos = now;
				peer.replies = 0;
			}
			if (peer.replies >= 2) { return; }
			peer.replies++;
			final byte[] reply = packet(RESPONSE, incomingNonce, incomingSequence);
			try { current.send(new DatagramPacket(reply, reply.length, peer.address, PORT)); }
			catch (final IOException ignored) { }
		}
		else if (incomingNonce == this.nonce && incomingSequence == peer.pendingSequence
				&& peer.pendingSequence != 0 && now - peer.sentNanos < TIMEOUT_NANOS) {
			final int rtt = (int) Math.max(1, (now - peer.sentNanos + 500_000) / 1_000_000);
			peer.window.add(rtt, now, System.currentTimeMillis());
			peer.pendingSequence = 0;
		}
	}

	@Override
	public synchronized void close() {
		this.closed = true;
		final DatagramSocket current = this.socket;
		if (current != null) { current.close(); }
		this.thread.interrupt();
		this.advertisedRoom = null;
		this.peers.clear();
	}
}
