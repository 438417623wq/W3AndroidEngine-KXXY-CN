package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.*;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class HallPeerProbeTest {
	private static final HallMember ALICE = new HallMember("Alice", "10.126.126.1", false, true, 12);
	private static final HallMember BOB = new HallMember("Bob", "10.126.126.2", false, true, 17);
	private static final HallMember CAROL = new HallMember("Carol", "10.126.126.3", false, false, 23);
	private static final String ID = "012ABCXYZ9";

	private static final class RecordingSocket extends DatagramSocket {
		final List<byte[]> sent = new ArrayList<>();
		final List<String> roomTargets = new ArrayList<>();
		final List<String> allowed;
		byte[] lastRoomPacket;
		RecordingSocket() throws SocketException { this(BOB.address()); }
		RecordingSocket(final String... allowed) throws SocketException {
			super((SocketAddress) null);
			this.allowed = Arrays.asList(allowed);
		}
		@Override public void send(final DatagramPacket packet) {
			assertEquals(HallPeerProbe.PORT, packet.getPort());
			final String target = packet.getAddress().getHostAddress();
			assertTrue(this.allowed.contains(target), "Unexpected destination: " + target);
			final byte[] copy = Arrays.copyOfRange(packet.getData(), packet.getOffset(), packet.getOffset() + packet.getLength());
			this.sent.add(copy);
			if (!HallPeerProbe.validPacket(copy, copy.length)) {
				this.roomTargets.add(target);
				this.lastRoomPacket = packet.getData();
			}
		}
	}

	private static DatagramPacket incoming(final byte[] bytes, final String address, final int port) throws Exception {
		return new DatagramPacket(bytes, bytes.length, InetAddress.getByName(address), port);
	}

	private static byte[] roomWire(final String id, final byte[] name) {
		return ByteBuffer.allocate(16 + name.length).putInt(0x57335250).put((byte) 1).put((byte) name.length)
				.put(id.getBytes(StandardCharsets.US_ASCII)).put(name).array();
	}

	private static String repeated(final char c, final int count) {
		final char[] chars = new char[count];
		Arrays.fill(chars, c);
		return new String(chars);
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
			assertArrayEquals(ByteBuffer.allocate(24).putInt(0x57334831).putInt(1).putLong(71).putLong(93).array(), request);
			final byte[] sameSizeRoom = roomWire(ID, "12345678".getBytes(StandardCharsets.UTF_8));
			assertEquals(request.length, sameSizeRoom.length);
			assertFalse(HallPeerProbe.validPacket(sameSizeRoom, sameSizeRoom.length));
			probe.receive(socket, incoming(sameSizeRoom, BOB.address(), HallPeerProbe.PORT), now);
			assertEquals(ID, probe.roomClaims(now).get(0).hallId);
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

	@Test void onlyConfirmedPeersAnnounceAndAConfirmedRecipientCanPassTheRoomOn() throws Exception {
		final String name = "周五 大厅 \uD83C\uDF19";
		final long now = 0;
		try (HallPeerProbe a = new HallPeerProbe(ALICE.address(), false);
				HallPeerProbe b = new HallPeerProbe(BOB.address(), false);
				HallPeerProbe c = new HallPeerProbe(CAROL.address(), false);
				RecordingSocket fromA = new RecordingSocket(BOB.address());
				RecordingSocket fromB = new RecordingSocket(ALICE.address(), CAROL.address());
				RecordingSocket fromC = new RecordingSocket(BOB.address())) {
			// Self, duplicates and routes outside the virtual network are not additional destinations.
			a.updateMembers(Arrays.asList(ALICE, BOB, BOB, new HallMember("also self", "10.126.126.01", false, true, 0),
					new HallMember("also Bob", "10.126.126.02", false, true, 17),
					new HallMember("self marker", CAROL.address(), true, true, 0),
					new HallMember("outside", "192.0.2.1", false, false, -1)));
			b.updateMembers(Arrays.asList(ALICE, CAROL));
			c.updateMembers(Collections.singletonList(BOB));
			a.advertiseRoom(ID, name);
			a.tick(fromA, now, true);
			assertEquals(Collections.singletonList(BOB.address()), fromA.roomTargets);
			assertEquals(2, fromA.sent.size(), "One legacy probe and one announcement");
			assertArrayEquals(roomWire(ID, name.getBytes(StandardCharsets.UTF_8)), fromA.lastRoomPacket);
			b.receive(fromB, incoming(fromA.lastRoomPacket, ALICE.address(), HallPeerProbe.PORT), now);
			assertTrue(fromB.sent.isEmpty(), "Receiving a claim never sends a reply");
			final HallRoomPresence.Claim seen = b.roomClaims(now).get(0);
			assertEquals(ALICE.address(), seen.address);
			assertEquals(ID, seen.hallId);
			assertEquals(name, seen.name);
			b.tick(fromB, now, true);
			assertTrue(fromB.roomTargets.isEmpty(), "Learning an identity is not confirmation");

			// The manager confirms B. C need not know A or get a forwarded packet with A's address.
			b.advertiseRoom(seen.hallId, seen.name);
			final long next = now + HallPeerProbe.CADENCE_NANOS;
			b.tick(fromB, next, true);
			assertEquals(2, fromB.roomTargets.size());
			assertTrue(fromB.roomTargets.containsAll(Arrays.asList(ALICE.address(), CAROL.address())));
			c.receive(fromC, incoming(fromB.lastRoomPacket, BOB.address(), HallPeerProbe.PORT), next);
			final HallRoomPresence.Claim passed = c.roomClaims(next).get(0);
			assertEquals(BOB.address(), passed.address);
			assertEquals(ID, passed.hallId);
			assertEquals(name, passed.name);
			assertTrue(fromC.sent.isEmpty());
		}
	}

	@Test void roomCadenceSurvivesRepeatedTicksAndChangedOrClearedIdentity() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe(ALICE.address(), false); RecordingSocket socket = new RecordingSocket()) {
			final long second = HallPeerProbe.CADENCE_NANOS;
			probe.updateMembers(Collections.singletonList(BOB));
			probe.advertiseRoom(ID, "Room");
			probe.tick(socket, 0, false);
			assertTrue(socket.sent.isEmpty());
			probe.tick(socket, 0, true);
			final byte[] first = socket.lastRoomPacket;
			probe.advertiseRoom(new String(ID), new String("Room"));
			probe.tick(socket, 1, true);
			probe.tick(socket, second - 1, true);
			assertEquals(1, socket.roomTargets.size());
			probe.tick(socket, second, true);
			assertEquals(2, socket.roomTargets.size());
			assertSame(first, socket.lastRoomPacket, "Unchanged values reuse the encoded packet");
			probe.advertiseRoom(null, null);
			probe.advertiseRoom(ID, "Renamed");
			probe.tick(socket, second + 1, true);
			assertEquals(2, socket.roomTargets.size(), "Reconfiguration must not bypass the rate limit");
			probe.tick(socket, 10 * second, true);
			assertEquals(3, socket.roomTargets.size(), "No catch-up burst after a pause");
			assertArrayEquals(roomWire(ID, "Renamed".getBytes(StandardCharsets.UTF_8)), socket.lastRoomPacket);
			probe.advertiseRoom(null, null);
			probe.tick(socket, 11 * second, true);
			assertEquals(3, socket.roomTargets.size());
		}
	}

	@Test void claimsExpirePerSourceWithoutATickAndNeverSurviveDeparture() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe(ALICE.address(), false); RecordingSocket socket = new RecordingSocket()) {
			final long ttl = HallPeerProbe.ROOM_CLAIM_TTL_NANOS;
			final byte[] first = roomWire(ID, new byte[] { 'A' });
			final byte[] second = roomWire(ID, new byte[] { 'B' });
			probe.updateMembers(Arrays.asList(BOB, CAROL));
			probe.receive(socket, incoming(first, BOB.address(), HallPeerProbe.PORT), 0);
			probe.receive(socket, incoming(first, CAROL.address(), HallPeerProbe.PORT), 0);
			probe.receive(socket, incoming(second, BOB.address(), HallPeerProbe.PORT), ttl - 1);
			probe.receive(socket, incoming(Arrays.copyOf(first, first.length + 1), CAROL.address(), HallPeerProbe.PORT), ttl - 1);
			assertEquals(2, probe.roomClaims(ttl - 1).size());
			final List<HallRoomPresence.Claim> fresh = probe.roomClaims(ttl);
			assertEquals(1, fresh.size());
			assertEquals(BOB.address(), fresh.get(0).address);
			assertEquals("B", fresh.get(0).name);
			probe.updateMembers(Collections.singletonList(CAROL));
			assertTrue(probe.roomClaims(ttl).isEmpty());
			probe.receive(socket, incoming(first, BOB.address(), HallPeerProbe.PORT), ttl);
			probe.updateMembers(Arrays.asList(BOB, CAROL));
			assertTrue(probe.roomClaims(ttl).isEmpty(), "Rejoining at the same address needs a new announcement");
			probe.receive(socket, incoming(first, BOB.address(), HallPeerProbe.PORT), ttl);
			assertEquals(1, probe.roomClaims(ttl).size());
			probe.close();
			assertTrue(probe.roomClaims().isEmpty());
		}
	}

	@Test void rejectsUnknownSourcesWrongPortsAndMalformedOrTruncatedAnnouncements() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe(ALICE.address(), false); RecordingSocket socket = new RecordingSocket()) {
			probe.updateMembers(Collections.singletonList(BOB));
			final String maxName = repeated('界', HallInvite.MAX_NAME);
			final byte[] max = roomWire(ID, maxName.getBytes(StandardCharsets.UTF_8));
			assertEquals(HallRoomPresence.MAX_PACKET_BYTES, max.length);
			probe.receive(socket, incoming(max, ALICE.address(), HallPeerProbe.PORT), 0);
			probe.receive(socket, incoming(max, CAROL.address(), HallPeerProbe.PORT), 0);
			probe.receive(socket, incoming(max, "192.0.2.1", HallPeerProbe.PORT), 0);
			probe.receive(socket, incoming(max, BOB.address(), 1234), 0);
			final byte[] valid = roomWire(ID, new byte[] { 'x' });
			final byte[] badMagic = valid.clone(); badMagic[0] ^= 1;
			final byte[] badVersion = valid.clone(); badVersion[4]++;
			final byte[] tooLong = repeated('a', HallInvite.MAX_NAME + 1).getBytes(StandardCharsets.UTF_8);
			// Model what receive would return for a much larger datagram starting with a valid maximum-size packet.
			assertTrue(HallPeerProbe.RECEIVE_BYTES > max.length);
			final byte[] oversized = Arrays.copyOf(max, HallPeerProbe.RECEIVE_BYTES);
			for (final byte[] invalid : Arrays.asList(badMagic, badVersion, Arrays.copyOf(valid, valid.length + 1),
					Arrays.copyOf(valid, valid.length - 1), oversized, roomWire("012ABCXYZO", new byte[] { 'x' }),
					roomWire("012abcxyz9", new byte[] { 'x' }), roomWire(ID, new byte[] { (byte) 0xc3, 0x28 }),
					roomWire(ID, new byte[] { 'x', 0 }), roomWire(ID, new byte[0]), roomWire(ID, tooLong),
					roomWire(ID, "\u3000\u00a0".getBytes(StandardCharsets.UTF_8)), roomWire(ID, " padded ".getBytes(StandardCharsets.UTF_8)),
					roomWire(ID, "one\u2028two".getBytes(StandardCharsets.UTF_8)),
					roomWire(ID, "one\u2029two".getBytes(StandardCharsets.UTF_8)))) {
				probe.receive(socket, incoming(invalid, BOB.address(), HallPeerProbe.PORT), 0);
				assertTrue(probe.roomClaims(0).isEmpty());
			}
			assertTrue(socket.sent.isEmpty());

			// Honor DatagramPacket's actual slice, not any prefix/suffix of its larger backing array.
			final byte[] padded = new byte[max.length + 2];
			System.arraycopy(max, 0, padded, 1, max.length);
			probe.receive(socket, new DatagramPacket(padded, 1, max.length, InetAddress.getByName(BOB.address()),
					HallPeerProbe.PORT), 1);
			assertEquals(maxName, probe.roomClaims(1).get(0).name);
		}
	}

	@Test void invalidLocalRoomDisablesThePreviousAnnouncement() throws Exception {
		try (HallPeerProbe probe = new HallPeerProbe(ALICE.address(), false); RecordingSocket socket = new RecordingSocket()) {
			probe.updateMembers(Collections.singletonList(BOB));
			long now = 0;
			for (final String[] invalid : new String[][] { { null, "room" }, { ID, null }, { "012ABCXYZU", "room" },
					{ "01234", "room" }, { ID, "bad\nname" }, { ID, "\uD800" }, { ID, "\u3000\u00a0" }, { ID, " padded " },
					{ ID, "one\u2028two" }, { ID, "one\u2029two" }, { ID, repeated('a', HallInvite.MAX_NAME + 1) } }) {
				probe.advertiseRoom(ID, "Previous");
				probe.advertiseRoom(invalid[0], invalid[1]);
				probe.tick(socket, now, true);
				now += HallPeerProbe.CADENCE_NANOS;
			}
			assertTrue(socket.roomTargets.isEmpty());
		}
	}

	@Test void refusesAddressesOutsideHall() {
		assertThrows(IllegalArgumentException.class, () -> new HallPeerProbe("127.0.0.1", false));
	}
}
