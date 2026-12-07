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
 * Small, versioned virtual-IP UDP echoes. One pending request per known peer, once per second.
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
	private static final int MAX_PEERS = 63;
	private final String selfAddress;
	private final long nonce = new SecureRandom().nextLong();
	private final Map<String, Peer> peers = new HashMap<>();
	private final Thread thread;
	private volatile DatagramSocket socket;
	private volatile boolean closed;
	private long sequence;

	private static final class Peer {
		final HallProbeWindow window = new HallProbeWindow();
		final InetAddress address;
		long pendingSequence;
		long sentNanos;
		long replyWindowNanos;
		int replies;
		Peer(final String address) throws IOException { this.address = InetAddress.getByName(address); }
	}

	public HallPeerProbe(final String selfAddress) {
		this(selfAddress, true);
	}

	/** Package-private to exercise the wire protocol with an in-memory socket in tests. */
	HallPeerProbe(final String selfAddress, final boolean startThread) {
		final String normalized = HallAddress.normalized(selfAddress);
		if (normalized == null) { throw new IllegalArgumentException("Not a hall address"); }
		this.selfAddress = normalized;
		this.thread = new Thread(this::run, "hall-peer-probe");
		this.thread.setDaemon(true);
		if (startThread) { this.thread.start(); }
	}

	public String selfAddress() { return this.selfAddress; }

	/** Replace the allowlist on each native network report; departed peers and their samples are discarded. */
	public synchronized void updateMembers(final List<HallMember> members) {
		if (this.closed) { return; }
		final Set<String> allowed = new HashSet<>();
		for (final HallMember member : members) {
			final String address = HallAddress.normalized(member.address());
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
			final Peer peer = this.peers.get(member.address());
			result.add(peer == null || member.self() ? member : peer.window.apply(member, now));
		}
		return result;
	}

	static byte[] packet(final int kind, final long nonce, final long sequence) {
		return ByteBuffer.allocate(PACKET_BYTES).putInt(MAGIC).putInt(kind).putLong(nonce).putLong(sequence).array();
	}

	static boolean validPacket(final byte[] data, final int length) {
		if (length != PACKET_BYTES || data.length < length) { return false; }
		final ByteBuffer buffer = ByteBuffer.wrap(data);
		if (buffer.getInt() != MAGIC) { return false; }
		final int kind = buffer.getInt();
		return kind == REQUEST || kind == RESPONSE;
	}

	private void run() {
		long nextSend = System.nanoTime();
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
				// One extra byte distinguishes an oversized datagram from an exact-size request.
				final byte[] data = new byte[PACKET_BYTES + 1];
				final DatagramPacket incoming = new DatagramPacket(data, data.length);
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
		for (final Peer peer : this.peers.values()) {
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
		}
	}

	synchronized void receive(final DatagramSocket current, final DatagramPacket incoming, final long now) {
		if (this.closed || incoming.getPort() != PORT || !validPacket(incoming.getData(), incoming.getLength())) { return; }
		final Peer peer = this.peers.get(incoming.getAddress().getHostAddress());
		if (peer == null) { return; }
		final ByteBuffer buffer = ByteBuffer.wrap(incoming.getData());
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
		this.peers.clear();
	}
}
