package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.*;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class HallPeerProbeTest {
	private static final HallMember BOB = new HallMember("Bob", "10.126.126.2", false, true, 17);

	private static final class RecordingSocket extends DatagramSocket {
		final List<byte[]> sent = new ArrayList<>();
		RecordingSocket() throws SocketException { super((SocketAddress) null); }
		@Override public void send(final DatagramPacket packet) {
			assertEquals(HallPeerProbe.PORT, packet.getPort());
			assertEquals(BOB.address(), packet.getAddress().getHostAddress());
			this.sent.add(Arrays.copyOfRange(packet.getData(), packet.getOffset(), packet.getOffset() + packet.getLength()));
		}
	}

	private static DatagramPacket incoming(final byte[] bytes, final String address, final int port) throws Exception {
		return new DatagramPacket(bytes, bytes.length, InetAddress.getByName(address), port);
	}

	@Test void recordsOnlyMatchingResponsesAndCountsTimeouts() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe("10.126.126.1", false);
				RecordingSocket socket = new RecordingSocket()) {
			probe.updateMembers(Collections.singletonList(BOB));
			final long now = System.nanoTime();
			probe.tick(socket, now, true);
			probe.tick(socket, now + 1, true);
			assertEquals(1, socket.sent.size(), "Only one request may be pending per peer");
			final byte[] response = socket.sent.get(0).clone();
			ByteBuffer.wrap(response).putInt(4, HallPeerProbe.RESPONSE);
			final byte[] wrongNonce = response.clone();
			wrongNonce[8] ^= 1;
			probe.receive(socket, incoming(wrongNonce, BOB.address(), HallPeerProbe.PORT), now + 10_000_000);
			assertEquals(-1, probe.measuredMembers(Collections.singletonList(BOB)).get(0).measuredRttMs());
			probe.receive(socket, incoming(response, BOB.address(), HallPeerProbe.PORT), now + 50_000_000);
			HallMember measured = probe.measuredMembers(Collections.singletonList(BOB)).get(0);
			assertEquals(50, measured.measuredRttMs());
			assertEquals(0, measured.measuredLossPercent());
			assertEquals(17, measured.latencyMs(), "Native estimate stays separate");
			probe.tick(socket, now + HallPeerProbe.CADENCE_NANOS, true);
			probe.tick(socket, now + HallPeerProbe.CADENCE_NANOS + HallPeerProbe.TIMEOUT_NANOS, false);
			probe.receive(socket, incoming(response, BOB.address(), HallPeerProbe.PORT), now + 2_000_000_000L);
			measured = probe.measuredMembers(Collections.singletonList(BOB)).get(0);
			assertEquals(50, measured.measuredLossPercent());
			probe.updateMembers(Collections.emptyList());
			probe.updateMembers(Collections.singletonList(BOB));
			assertEquals(-1, probe.measuredMembers(Collections.singletonList(BOB)).get(0).measuredLossPercent());
		}
	}

	@Test void echoRequiresKnownPeerExactPacketAndFixedPortAndIsRateLimited() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe("10.126.126.1", false);
				RecordingSocket socket = new RecordingSocket()) {
			probe.updateMembers(Collections.singletonList(BOB));
			final long now = System.nanoTime();
			final byte[] request = HallPeerProbe.packet(HallPeerProbe.REQUEST, 71, 93);
			probe.receive(socket, incoming(request, "10.126.126.3", HallPeerProbe.PORT), now);
			probe.receive(socket, incoming(request, BOB.address(), 1234), now);
			probe.receive(socket, incoming(Arrays.copyOf(request, request.length + 1), BOB.address(), HallPeerProbe.PORT), now);
			probe.receive(socket, incoming(Arrays.copyOf(request, request.length - 1), BOB.address(), HallPeerProbe.PORT), now);
			final byte[] invalid = request.clone(); invalid[0] ^= 1;
			probe.receive(socket, incoming(invalid, BOB.address(), HallPeerProbe.PORT), now);
			assertTrue(socket.sent.isEmpty());
			for (int i = 0; i < 30; i++) {
				probe.receive(socket, incoming(request, BOB.address(), HallPeerProbe.PORT), now + i);
			}
			assertEquals(2, socket.sent.size());
			assertArrayEquals(HallPeerProbe.packet(HallPeerProbe.RESPONSE, 71, 93), socket.sent.get(0));
			probe.receive(socket, incoming(request, BOB.address(), HallPeerProbe.PORT), now + HallPeerProbe.CADENCE_NANOS);
			assertEquals(3, socket.sent.size());
			probe.close();
			probe.receive(socket, incoming(request, BOB.address(), HallPeerProbe.PORT), now + 2 * HallPeerProbe.CADENCE_NANOS);
			assertEquals(3, socket.sent.size());
		}
	}

	@Test void refusesAddressesOutsideHall() {
		assertThrows(IllegalArgumentException.class, () -> new HallPeerProbe("127.0.0.1", false));
	}
}
